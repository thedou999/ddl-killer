package com.example.doutodo.ui.calendar

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.doutodo.data.TaskItem
import java.time.LocalDate
import kotlin.math.roundToInt

const val WINDOW_START = 7 * 60 + 30   // 07:30
const val WINDOW_END = 21 * 60 + 30    // 21:30（14小时）
val HOUR_H = 592.dp / 14f
/** 时间轴缩放范围：1x = 14 小时窗口，2.8x = 5 小时窗口（42.2857dp × 2.8 = 118.4dp） */
const val MIN_ZOOM = 1f
const val MAX_ZOOM = 2.8f
private const val BASE_HOUR_DP = 592f / 14f
private const val BLOCK_TIME_INSET_DP = 4f
private const val BUCKET_EPS = 0.02f
internal val HALF_LINE = Color(0xFFF5F5F5)

/** 时间块渲染桶（按实际渲染高度升桶，而非固定按 minutes） */
enum class BlockBucket { M15, M30, M45, H60 }

fun clampZoom(zoom: Float): Float = zoom.coerceIn(MIN_ZOOM, MAX_ZOOM)

private val bucketHeight30 = 30f / 60f * BASE_HOUR_DP - BLOCK_TIME_INSET_DP   // 17.14dp
private val bucketHeight45 = 45f / 60f * BASE_HOUR_DP - BLOCK_TIME_INSET_DP   // 27.71dp
private val bucketHeight60 = 60f / 60f * BASE_HOUR_DP - BLOCK_TIME_INSET_DP   // 38.29dp

/**
 * 升桶规则：把块在当前缩放下的渲染高度与 14h 基准下的 30m/45m/1h 块高比较。
 * 例：放大后 15m 块高达到 17.14dp 就用 30m 桶；30m 达到 27.71dp 就用 45m 桶……
 */
fun blockBucket(minutes: Int, zoom: Float): BlockBucket {
    val h = minutes / 60f * BASE_HOUR_DP * clampZoom(zoom) - BLOCK_TIME_INSET_DP
    return when {
        h >= bucketHeight60 - BUCKET_EPS -> BlockBucket.H60
        h >= bucketHeight45 - BUCKET_EPS -> BlockBucket.M45
        h >= bucketHeight30 - BUCKET_EPS -> BlockBucket.M30
        else -> BlockBucket.M15
    }
}

/** 捏合中图层纵向缩放后的平移量：让内容点 focusContentPx 保持在视口内 centroidY 下方 */
fun pinchPreviewTranslateY(centroidY: Float, scrollPx: Float, focusContentPx: Float, scale: Float): Float =
    centroidY + scrollPx - focusContentPx * scale

/** 捏合结束后提交新缩放时，保持视觉位置不变所需的滚动偏移（px） */
fun scrollAfterZoomCommit(scrollPx: Float, translateY: Float): Float = scrollPx - translateY

fun sundayOf(date: LocalDate): LocalDate = date.minusDays((date.dayOfWeek.value % 7).toLong())


data class ResizeSel(val blockId: String, val newStart: Int, val newEnd: Int)

class CalendarIx {
    // 几何统一使用「日历页内坐标」（不随双页 graphicsLayer 平移变化）
    var viewport by mutableStateOf(Rect.Zero)

    // 从暂存长按拖出放置
    var dragTask by mutableStateOf<TaskItem?>(null)
    var dragStartRoot by mutableStateOf(Offset.Zero)
    var dragTotal by mutableStateOf(Offset.Zero)
    var dragPointer by mutableStateOf(Offset.Zero)
    /** 长按点在源卡片内的偏移与源卡片尺寸（px），用于拖影保持手指锚点不瞬移 */
    var dragGrab by mutableStateOf(Offset.Zero)
    var dragSourceSize by mutableStateOf(androidx.compose.ui.geometry.Size.Zero)
    var previewStart by mutableStateOf<Int?>(null)
    var dropEdgeDir by mutableIntStateOf(0)
    val nodeRoots = mutableMapOf<String, Offset>()
    val nodeSizes = mutableMapOf<String, androidx.compose.ui.geometry.Size>()

    // 已有块：选中 / 拖动 / 预选拉伸
    val blockRoots = mutableMapOf<String, Offset>()
    var selectedBlockId by mutableStateOf<String?>(null)
    var moveBlockId by mutableStateOf<String?>(null)
    var moveActive by mutableStateOf(false)
    var moveStartLocal by mutableStateOf(Offset.Zero)
    var moveTotal by mutableStateOf(Offset.Zero)
    var moveGrabMin by mutableStateOf(0f)
    var moveTargetStart by mutableStateOf<Int?>(null)
    var resize by mutableStateOf<ResizeSel?>(null)

    // 时间轴缩放：zoom 为已提交缩放（驱动布局，1x=14h / 2.8x=5h）；
    // 捏合过程中只更新 pinchScale/pinchTranslateY（图层阶段读取），松手后一次提交 zoom 并重排
    var zoom by mutableStateOf(MIN_ZOOM)
    var pinchScale by mutableFloatStateOf(1f)
    var pinchTranslateY by mutableFloatStateOf(0f)
    /** 双指捏合进行中（手势互斥标记，非 Snapshot 状态） */
    var pinching: Boolean = false
    /** 缩放提交后等待内容重新布局完成，再应用的滚动位置（px） */
    var pendingZoomScrollPx: Float? = null
}

internal fun snapNearest15(min: Float): Int = Math.round(min / 15f) * 15

/** 放置吸附：先 15 分钟吸附；若重叠，向下（再向上）让到最近空位 */
internal fun findPlacementStart(rawMin: Int, dur: Int, others: List<Pair<Int, Int>>): Int? {
    var s = rawMin.coerceIn(WINDOW_START, WINDOW_END - dur)
    repeat(24) {
        val hit = others.firstOrNull { s < it.second && s + dur > it.first } ?: return s
        val below = hit.second
        if (below + dur <= WINDOW_END) {
            s = below
            return@repeat
        }
        val above = hit.first - dur
        if (above >= WINDOW_START) {
            s = above
            return@repeat
        }
        return null
    }
    return null
}

/** 统一放置求解：先按 15 分钟吸附，再找不与已有块重叠的合法起点（不合法返回 null）。所有放置入口都应走这里。 */
internal fun resolvePlacementStart(rawMin: Float, dur: Int, others: List<Pair<Int, Int>>): Int? =
    findPlacementStart(snapNearest15(rawMin), dur, others)

/** 移动吸附：按候选块中心与碰撞块中心上下半区，紧贴吸附到对方下/上（边接边无间隔） */
internal fun resolveMoveStart(rawMin: Int, dur: Int, others: List<Pair<Int, Int>>): Int {
    var s = rawMin.coerceIn(WINDOW_START, WINDOW_END - dur)
    repeat(24) {
        val hit = others.firstOrNull { s < it.second && s + dur > it.first } ?: return s
        val below = hit.second
        val above = hit.first - dur
        val preferBelow = (s + dur / 2f) >= ((hit.first + hit.second) / 2f)
        val cand = if (preferBelow) listOf(below, above) else listOf(above, below)
        val next = cand.firstOrNull { it >= WINDOW_START && it + dur <= WINDOW_END } ?: return s
        if (next == s) return s
        s = next
    }
    return s
}


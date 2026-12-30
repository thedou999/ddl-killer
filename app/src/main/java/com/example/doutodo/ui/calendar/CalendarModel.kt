package com.example.doutodo.ui.calendar

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.doutodo.data.TaskItem
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt

/** 时间轴完整跨度 00:00–24:00（1440 分钟） */
const val WINDOW_START = 0
const val WINDOW_END = 24 * 60
/** 14 小时基准下每小时设计高度（用于 592dp 定稿参考/测试；实际渲染由视口高度决定） */
val HOUR_H = 592.dp / 14f
/** 视口从顶到底显示的小时数：最小缩放 14h，最大缩放 5h（缩放倍率 1x–2.8x） */
const val MAX_VISIBLE_HOURS = 14f
const val MIN_VISIBLE_HOURS = 5f
const val MIN_ZOOM = 1f
const val MAX_ZOOM = MAX_VISIBLE_HOURS / MIN_VISIBLE_HOURS // 2.8
private const val BUCKET_EPS = 0.02f
internal val HALF_LINE = Color(0xFFF5F5F5)

/** 时间块渲染桶（按有效时长 = minutes × zoom 升桶，等价于按渲染高度） */
enum class BlockBucket { M15, M30, M45, H60 }

fun clampZoom(zoom: Float): Float = zoom.coerceIn(MIN_ZOOM, MAX_ZOOM)

/**
 * 升桶规则：块渲染高度 = minutes/60 × hourHeight(zoom) - 4dp，与 14h 基准下 30m/45m/1h 块高比较；
 * 同一 4dp 内缩抵消后等价于按 minutes × zoom 判定 30/45/60 阈值。
 * 例：2.8x 下 15m→42 有效分钟→30m 桶；30m→84→1h 桶；1.5x 下 30m→45→45m 桶。
 */
fun blockBucket(minutes: Int, zoom: Float): BlockBucket {
    val effective = minutes * clampZoom(zoom)
    return when {
        effective >= 60f - BUCKET_EPS -> BlockBucket.H60
        effective >= 45f - BUCKET_EPS -> BlockBucket.M45
        effective >= 30f - BUCKET_EPS -> BlockBucket.M30
        else -> BlockBucket.M15
    }
}

/** 当前视口高度与缩放下的每小时像素高度：zoom=1 时 14h 正好铺满视口高度 */
fun hourHeightPx(viewportHeightPx: Float, zoom: Float): Float =
    viewportHeightPx * clampZoom(zoom) / MAX_VISIBLE_HOURS

/** 完整 24 小时内容高度（px） */
fun timelineContentHeightPx(viewportHeightPx: Float, zoom: Float): Float =
    hourHeightPx(viewportHeightPx, zoom) * 24f

/**
 * 捏合连续缩放时保持焦点内容点位于当前双指中点下方所需的滚动偏移（px）。
 * startFocusY/centroidY 均为视口内 y；startScrollPx 为捏合开始时的 scroll.value。
 */
fun pinchScrollTargetPx(
    startScrollPx: Float,
    startFocusY: Float,
    startZoom: Float,
    currentZoom: Float,
    currentCentroidY: Float,
): Float {
    val scale = clampZoom(currentZoom) / clampZoom(startZoom)
    val focusContentPx = startScrollPx + startFocusY
    return focusContentPx * scale - currentCentroidY
}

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
    /** 拖块：长按点在块内的偏移（px）与长按点页面坐标（px，相对 CalendarScreen 根） */
    var moveGrabOffset: Offset = Offset.Zero
    var moveStartPage: Offset = Offset.Zero
    /** 拖块靠近时间轴上下边缘的自动滚动方向：-1 上 / 0 无 / 1 下 */
    var moveEdgeDir by mutableIntStateOf(0)
    /** 拖块经过番茄球（拖到番茄删除） */
    var moveOverBall by mutableStateOf(false)
    /** 日历页根尺寸（px，页内坐标），番茄球圆心在右下角 (width, height) */
    var pageSizePx: Size = Size.Zero
    var resize by mutableStateOf<ResizeSel?>(null)

    // 时间轴缩放：zoom 为已提交布局缩放；捏合期间只更新 previewZoom/previewScrollPx 供预览 Canvas 绘制（不触发布局/重组）；
    // bucketZoom 仅在松手时更新，驱动一次文字桶样式重组。
    var zoom by mutableFloatStateOf(MIN_ZOOM)
    var bucketZoom by mutableFloatStateOf(MIN_ZOOM)
    var previewZoom by mutableFloatStateOf(MIN_ZOOM)
    var previewScrollPx by mutableFloatStateOf(0f)
    /** 捏合预览覆盖层是否显示（仅在捏合开始/结束切换，驱动一次重组） */
    var pinchPreviewActive by mutableStateOf(false)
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

/**
 * 移动落点求解：若 raw 不重叠直接使用；重叠时在「各已有块的上方紧贴 / 下方紧贴」候选中
 * 选与 raw 最近且不与任何块重叠的位置（等距优先下方）。不再反复跳位，允许贴到任意块上方或下方。
 */
internal fun resolveMoveStart(rawMin: Int, dur: Int, others: List<Pair<Int, Int>>): Int {
    val maxStart = WINDOW_END - dur
    if (maxStart < WINDOW_START) return WINDOW_START
    val base = rawMin.coerceIn(WINDOW_START, maxStart)
    fun overlaps(s: Int) = others.any { s < it.second && s + dur > it.first }
    if (!overlaps(base)) return base
    val candidates = LinkedHashSet<Int>()
    for ((a, b) in others) {
        val above = a - dur
        val below = b
        if (above in WINDOW_START..maxStart) candidates.add(above)
        if (below in WINDOW_START..maxStart) candidates.add(below)
    }
    val valid = candidates.filter { !overlaps(it) }
    if (valid.isEmpty()) return base
    return valid.minWithOrNull(
        compareBy<Int> { abs(it - base) }
            .thenBy { if (it >= base) 0 else 1 }
            .thenBy { it }
    ) ?: base
}


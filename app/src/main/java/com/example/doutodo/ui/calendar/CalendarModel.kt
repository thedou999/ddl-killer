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
internal val HALF_LINE = Color(0xFFF5F5F5)

fun sundayOf(date: LocalDate): LocalDate = date.minusDays((date.dayOfWeek.value % 7).toLong())


data class ResizeSel(val blockId: String, val newStart: Int, val newEnd: Int)

class CalendarIx {
    var calendarOrigin by mutableStateOf(Offset.Zero)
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


package com.example.doutodo.ui.calendar

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.doutodo.data.TaskItem
import com.example.doutodo.ui.AppState
import com.example.doutodo.ui.ball.StagingContent
import com.example.doutodo.ui.components.CalBlockView
import com.example.doutodo.ui.theme.BallRed
import com.example.doutodo.ui.theme.BorderDefault
import com.example.doutodo.ui.theme.GreyFaint
import com.example.doutodo.ui.theme.GreyMid
import com.example.doutodo.ui.theme.Ink
import com.example.doutodo.ui.theme.Motion
import com.example.doutodo.ui.theme.InkSoft
import com.example.doutodo.ui.theme.InkTime
import com.example.doutodo.ui.theme.StagingDeep
import com.example.doutodo.ui.theme.StagingTint
import com.example.doutodo.ui.theme.SurfaceSelected
import com.example.doutodo.ui.theme.SurfaceSoft
import com.example.doutodo.ui.theme.SurfaceSubtle
import com.example.doutodo.ui.theme.Tx
import com.example.doutodo.ui.theme.White
import com.example.doutodo.ui.theme.taskColor
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlinx.coroutines.withTimeoutOrNull

const val WINDOW_START = 7 * 60 + 30   // 07:30
const val WINDOW_END = 21 * 60 + 30    // 21:30（14小时）
val HOUR_H = 592.dp / 14f
private val HALF_LINE = Color(0xFFF5F5F5)

fun sundayOf(date: LocalDate): LocalDate = date.minusDays((date.dayOfWeek.value % 7).toLong())

private val WEEK_CHARS = listOf("日", "一", "二", "三", "四", "五", "六")

private data class ResizeSel(val blockId: String, val newStart: Int, val newEnd: Int)

private class CalendarIx {
    var calendarOrigin by mutableStateOf(Offset.Zero)
    var viewport by mutableStateOf(Rect.Zero)

    // 从暂存长按拖出放置
    var dragTask by mutableStateOf<TaskItem?>(null)
    var dragStartRoot by mutableStateOf(Offset.Zero)
    var dragTotal by mutableStateOf(Offset.Zero)
    var dragPointer by mutableStateOf(Offset.Zero)
    var previewStart by mutableStateOf<Int?>(null)
    var dropEdgeDir by mutableIntStateOf(0)
    val nodeRoots = mutableMapOf<String, Offset>()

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

private fun snapNearest15(min: Float): Int = Math.round(min / 15f) * 15

/** 放置吸附：先 15 分钟吸附；若重叠，向下（再向上）让到最近空位 */
private fun findPlacementStart(rawMin: Int, dur: Int, others: List<Pair<Int, Int>>): Int? {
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

/** 移动吸附：按候选块中心与碰撞块中心上下半区，紧贴吸附到对方下/上（边接边无间隔） */
private fun resolveMoveStart(rawMin: Int, dur: Int, others: List<Pair<Int, Int>>): Int {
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

@Composable
fun CalendarScreen(state: AppState) {
    val today = LocalDate.now()
    val sel = state.selectedDate
    val density = LocalDensity.current
    val hourPx = with(density) { HOUR_H.toPx() }
    val ix = remember { CalendarIx() }
    val scroll = rememberScrollState()

    fun yDp(min: Float): Float = (min - WINDOW_START) / 60f * HOUR_H.value

    fun minutesAtRoot(rootY: Float): Float {
        val contentTop = ix.viewport.top - scroll.value
        return WINDOW_START + (rootY - contentTop) / hourPx * 60f
    }

    fun computePlacement(pointer: Offset): Int? {
        val t = ix.dragTask ?: return null
        val vp = ix.viewport
        if (vp.width <= 0f || pointer.x < vp.left || pointer.x > vp.right || pointer.y < vp.top || pointer.y > vp.bottom) return null
        val dur = t.minutes.coerceAtLeast(15)
        val raw = snapNearest15(minutesAtRoot(pointer.y))
        val others = state.blocksOn(sel).map { it.startMin to (it.startMin + it.minutes) }
        return findPlacementStart(raw, dur, others)
    }

    fun stagingDragModifier(t: TaskItem): Modifier {
        val key = "stage:${t.id}"
        return Modifier
            .onGloballyPositioned { ix.nodeRoots[key] = it.positionInRoot() }
            .pointerInput(t.id, sel) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { local ->
                        val root = ix.nodeRoots[key] ?: Offset.Zero
                        ix.dragTask = t
                        ix.dragStartRoot = root + local
                        ix.dragTotal = Offset.Zero
                        ix.dragPointer = ix.dragStartRoot
                        ix.previewStart = computePlacement(ix.dragPointer)
                        ix.dropEdgeDir = 0
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        ix.dragTotal += amount
                        ix.dragPointer = ix.dragStartRoot + ix.dragTotal
                        ix.previewStart = computePlacement(ix.dragPointer)
                        val vp = ix.viewport
                        val p = ix.dragPointer
                        val edgePx = with(density) { 44.dp.toPx() }
                        ix.dropEdgeDir = if (vp.width > 0f && p.x in vp.left..vp.right) {
                            when {
                                p.y < vp.top + edgePx -> -1
                                p.y > vp.bottom - edgePx -> 1
                                else -> 0
                            }
                        } else 0
                    },
                    onDragEnd = {
                        val tsk = ix.dragTask
                        val ps = ix.previewStart
                        if (tsk != null && ps != null) state.placeBlock(tsk.id, state.selectedDate, ps)
                        ix.dragTask = null
                        ix.previewStart = null
                        ix.dropEdgeDir = 0
                    },
                    onDragCancel = {
                        ix.dragTask = null
                        ix.previewStart = null
                        ix.dropEdgeDir = 0
                    }
                )
            }
    }

    // 拖到时间轴上下边缘自动滚
    LaunchedEffect(ix.dropEdgeDir, ix.dragTask != null) {
        while (ix.dragTask != null && ix.dropEdgeDir != 0) {
            scroll.scrollBy(ix.dropEdgeDir * 10f)
            ix.previewStart = computePlacement(ix.dragPointer)
            delay(16)
        }
    }

    val expand = remember { Animatable(if (state.ballExpanded) 1f else 0f) }
    LaunchedEffect(state.ballExpanded) {
        expand.animateTo(
            targetValue = if (state.ballExpanded) 1f else 0f,
            animationSpec = tween(Motion.Emphasized, easing = Motion.EaseOutStandard)
        )
    }
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(White)
            .onGloballyPositioned { ix.calendarOrigin = it.positionInRoot() }
    ) {
        val fullWidth = maxWidth
        Column(Modifier.fillMaxSize()) {
            // 顶栏：年月(19 Bold) + 相对日期胶囊(52x28, 顶 9)
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 9.dp).height(28.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("%d年%d月".format(sel.year, sel.monthValue), style = Tx.Month, color = Ink, modifier = Modifier.padding(top = 5.dp))
                Spacer(Modifier.weight(1f))
                val diff = ChronoUnit.DAYS.between(today, sel)
                val label = when {
                    diff == 0L -> "今天"
                    diff > 0 -> "${diff}天后"
                    else -> "${-diff}天前"
                }
                Box(
                    Modifier
                        .size(width = 52.dp, height = 28.dp)
                        .background(SurfaceSubtle, RoundedCornerShape(14.dp))
                        .clickable { state.selectedDate = today },
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, style = Tx.Meta, color = Ink, maxLines = 1)
                }
            }
            Spacer(Modifier.height(17.dp))
            DateStrip(state)
            val placing = state.placingTaskId?.let { state.taskById(it) }
            if (placing != null) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("点时间轴落位：${placing.title}", style = Tx.BodyMedium, color = Ink, modifier = Modifier.weight(1f))
                    Text(
                        "取消", style = Tx.Meta, color = GreyFaint,
                        modifier = Modifier.clickable { state.placingTaskId = null }.padding(8.dp)
                    )
                }
            }
            CalendarExpandLayout(
                progress = { expand.value },
                modifier = Modifier.weight(1f).fillMaxWidth(),
                timeline = {
                    Timeline(state, ix, scroll, placingId = state.placingTaskId, hourPx = hourPx, fullWidth = fullWidth, progress = { expand.value })
                },
                panel = {
                    AnimatedPanelBox(
                        progress = { expand.value },
                        background = if (ix.dragTask != null) StagingDeep else StagingTint
                    ) {
                        StagingContent(
                            state, padH = 7.dp,
                            onPickTask = { state.placingTaskId = it },
                            taskDragModifier = { t -> stagingDragModifier(t) },
                            longPressUnstage = false
                        )
                    }
                }
            )
        }

        // 拖入放置浮层：预览双弧线 + 分钟提示 + 拖影
        val dragTask = ix.dragTask
        if (dragTask != null) {
            val origin = ix.calendarOrigin
            val vp = ix.viewport
            val d = density.density
            val vpLeftDp = (vp.left - origin.x) / d
            val vpTopDp = (vp.top - origin.y - scroll.value) / d
            val blockXdp = 44f
            val timelineWDp = vp.width / d
            val blockWdp = timelineWDp - blockXdp - 8f
            val ps = ix.previewStart
            val dur = dragTask.minutes.coerceAtLeast(15)
            if (ps != null) {
                val topDp = vpTopDp + yDp(ps.toFloat()) + 2f
                val hDp = (dur / 60f * HOUR_H.value - 4f).coerceAtLeast(2f)
                Canvas(Modifier.fillMaxSize()) {
                    val k = density.density
                    val x = (vpLeftDp + blockXdp) * k
                    val y = topDp * k
                    val w = blockWdp * k
                    val h = hDp * k
                    val r = 12.dp.toPx()
                    val col = taskColor(dragTask.colorIdx)
                    val stroke = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
                    // 左上 / 右下圆角弧（半径 12，断开、无填充无直边）
                    drawArc(col, 180f, 90f, false, topLeft = Offset(x, y), size = Size(2 * r, 2 * r), style = stroke)
                    drawArc(col, 0f, 90f, false, topLeft = Offset(x + w - 2 * r, y + h - 2 * r), size = Size(2 * r, 2 * r), style = stroke)
                }
            }
            Box(
                Modifier
                    .offset {
                        val dd = density.density
                        val psNow = ix.previewStart
                        val xDp: Float
                        val yDpVal: Float
                        if (psNow != null) {
                            val vpl = (ix.viewport.left - ix.calendarOrigin.x) / dd
                            val tw = ix.viewport.width / dd
                            xDp = vpl + blockXdp + (tw - blockXdp - 8f - 101f) / 2f
                            val vpt = (ix.viewport.top - ix.calendarOrigin.y - scroll.value) / dd
                            yDpVal = vpt + yDp(psNow.toFloat()) + 2f
                        } else {
                            xDp = (ix.dragPointer.x - ix.calendarOrigin.x) / dd - 50.5f
                            yDpVal = (ix.dragPointer.y - ix.calendarOrigin.y) / dd - 19f
                        }
                        IntOffset((xDp * dd).roundToInt(), (yDpVal * dd).roundToInt())
                    }
                    .width(101.dp)
                    .height(38.dp)
                    .graphicsLayer(scaleX = 1.05f, scaleY = 1.05f)
                    .background(taskColor(dragTask.colorIdx), RoundedCornerShape(12.dp))
            ) {
                Column(Modifier.padding(start = 12.dp, top = 5.dp)) {
                    Text(
                        dragTask.title, style = Tx.TaskTitle, color = InkSoft,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Text("${dragTask.minutes}", style = Tx.TaskDuration, color = InkTime, maxLines = 1)
                }
            }
            if (ps != null && ps % 60 != 0) {
                Text(
                    "%02d".format(ps % 60),
                    style = TextStyle(fontFamily = FontFamily.Default, fontSize = 9.sp, lineHeight = 11.sp),
                    color = GreyMid, textAlign = TextAlign.End,
                    modifier = Modifier
                        .offset(y = (vpTopDp + yDp(ps.toFloat()) + 2f - 5.5f).dp)
                        .width(37.dp)
                )
            }
        }
    }
}

@Composable
private fun DateStrip(state: AppState) {
    val sel = state.selectedDate
    val sunday = sundayOf(sel)
    var swipeTotal by remember { mutableFloatStateOf(0f) }
    Row(
        Modifier
            .fillMaxWidth()
            .pointerInput(sel) {
                detectHorizontalDragGestures(
                    onDragStart = { swipeTotal = 0f },
                    onDragEnd = {
                        when {
                            swipeTotal < -120f -> state.selectedDate = sel.plusWeeks(1)
                            swipeTotal > 120f -> state.selectedDate = sel.minusWeeks(1)
                        }
                        swipeTotal = 0f
                    },
                    onDragCancel = { swipeTotal = 0f },
                    onHorizontalDrag = { change, amount ->
                        swipeTotal += amount
                        change.consume()
                    }
                )
            }
            .height(74.dp)
    ) {
        for (i in 0..6) {
            val date = sunday.plusDays(i.toLong())
            val selected = date == sel
            val hasBlock = state.blocksOn(date).isNotEmpty()
            Column(
                Modifier.weight(1f).clickable { state.selectedDate = date },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .padding(horizontal = 4.dp)
                        .background(
                            if (selected) SurfaceSelected else Color.Transparent,
                            RoundedCornerShape(14.dp)
                        )
                        .padding(top = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(WEEK_CHARS[i], style = Tx.Weekday, color = GreyFaint)
                    Spacer(Modifier.height(3.dp))
                    Box(
                        Modifier.size(28.dp)
                            .background(if (selected) Ink else Color.Transparent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "${date.dayOfMonth}",
                            style = if (selected) Tx.DateNumSelected else Tx.DateNum,
                            color = if (selected) White else Ink
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Box(
                    Modifier.size(4.dp)
                        .background(if (hasBlock) Ink else GreyFaint, CircleShape)
                )
            }
        }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(BorderDefault))
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Timeline(
    state: AppState,
    ix: CalendarIx,
    scroll: ScrollState,
    placingId: String?,
    hourPx: Float,
    fullWidth: Dp,
    progress: () -> Float
) {
    val contentH = HOUR_H * 14
    val lineX = 44.dp
    // 时间块左缘常态与展开态都贴住时间轴（x=44dp），展开时只从右侧压缩
    val blockX = 44.dp
    val density = LocalDensity.current
    val densityScale = density.density

    fun yDp(min: Float): Float = (min - WINDOW_START) / 60f * HOUR_H.value

    Box(
        Modifier
            .fillMaxSize()
            .clipToBounds()
            .background(White)
            .onGloballyPositioned { coords ->
                ix.viewport = Rect(coords.positionInRoot(), Size(coords.size.width.toFloat(), coords.size.height.toFloat()))
            }
    ) {
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            Box(
                Modifier
                    .wrapContentWidth(Alignment.Start, unbounded = true)
                    .requiredWidth(fullWidth)
                    .height(contentH)
                    .then(
                        if (placingId != null) Modifier.pointerInput(placingId, state.selectedDate) {
                            detectTapGestures { offset ->
                                val rawMin = WINDOW_START + (offset.y / hourPx * 60).toInt()
                                val snapped = (rawMin / 15) * 15
                                val t = state.taskById(placingId)
                                val dur = t?.minutes ?: 30
                                val start = snapped.coerceIn(WINDOW_START, WINDOW_END - dur)
                                state.placeBlock(placingId, state.selectedDate, start)
                                state.placingTaskId = null
                            }
                        } else Modifier
                    )
            ) {
                // x=44 右侧 #FAFAFA 底
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(start = lineX)
                        .background(SurfaceSoft)
                )
                // 网格 / 轴线 / 现在线
                Canvas(Modifier.fillMaxSize()) {
                    val x0 = lineX.toPx()
                    drawLine(BorderDefault, Offset(x0, 0f), Offset(x0, size.height), strokeWidth = 1.dp.toPx())
                    for (h in 0..14) {
                        val y = h * hourPx
                        drawLine(BorderDefault, Offset(x0, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                        if (h < 14) {
                            drawLine(
                                HALF_LINE, Offset(x0, y + hourPx / 2),
                                Offset(size.width, y + hourPx / 2), strokeWidth = 1.dp.toPx()
                            )
                        }
                    }
                    if (state.selectedDate == LocalDate.now()) {
                        val now = LocalTime.now()
                        val nowMin = now.hour * 60 + now.minute
                        if (nowMin in WINDOW_START..WINDOW_END) {
                            val y = (nowMin - WINDOW_START) / 60f * hourPx
                            drawLine(Ink, Offset(x0, y), Offset(size.width, y), strokeWidth = 2.dp.toPx())
                            drawCircle(Ink, radius = 4.dp.toPx(), center = Offset(x0, y))
                        }
                    }
                }
                // 整点标签 8:00–21:00
                for (min in 8 * 60..21 * 60 step 60) {
                    val yDpVal = yDp(min.toFloat())
                    Text(
                        "%d:%02d".format(min / 60, min % 60),
                        style = Tx.AxisLabel, color = GreyMid, textAlign = TextAlign.End,
                        modifier = Modifier.offset(y = (yDpVal - 6.75f).dp).width(37.dp)
                    )
                }
                // 时间块
                val blocks = state.blocksOn(state.selectedDate)
                blocks.forEach { block ->
                    val isMoving = ix.moveBlockId == block.id && ix.moveActive
                    CalBlockView(
                        block,
                        Modifier
                            .offset(y = (yDp(block.startMin.toFloat()) + 2f).dp)
                            .fillMaxWidth()
                            .then(Modifier.animatedBlockBounds(progress, blockX, 8.dp))
                            .height(((block.minutes / 60f * HOUR_H.value) - 4f).coerceAtLeast(2f).dp)
                            .then(if (isMoving) Modifier.graphicsLayer(alpha = 0.35f) else Modifier)
                            .onGloballyPositioned { ix.blockRoots[block.id] = it.positionInRoot() }
                            .pointerInput(block.id, state.selectedDate, placingId) {
                                if (placingId != null) return@pointerInput
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    var earlyRelease = false
                                    var movedBefore = false
                                    val phase = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val ch = event.changes.firstOrNull { it.id == down.id }
                                            if (ch == null || !ch.pressed) {
                                                earlyRelease = true
                                                return@withTimeoutOrNull true
                                            }
                                            if ((ch.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                                                movedBefore = true
                                                return@withTimeoutOrNull true
                                            }
                                        }
                                        @Suppress("UNREACHABLE_CODE") true
                                    }
                                    if (phase != null) {
                                        if (earlyRelease) {
                                            ix.selectedBlockId = null
                                            val idx = state.blocks.indexOfFirst { it.id == block.id }
                                            if (idx >= 0) state.blocks[idx] =
                                                state.blocks[idx].copy(done = !state.blocks[idx].done)
                                        }
                                        // movedBefore：让时间轴滚动接管
                                        return@awaitEachGesture
                                    }
                                    // 长按：静止松开 = 预选（出框与手柄）；移动 = 拖动换位
                                    ix.selectedBlockId = block.id
                                    ix.moveBlockId = block.id
                                    ix.moveActive = false
                                    ix.moveStartLocal = down.position
                                    ix.moveTotal = Offset.Zero
                                    ix.moveTargetStart = block.startMin
                                    val broot0 = ix.blockRoots[block.id] ?: Offset.Zero
                                    val contentTop0 = ix.viewport.top - scroll.value
                                    val fingerMin0 = WINDOW_START + (broot0.y + down.position.y - contentTop0) / hourPx * 60f
                                    ix.moveGrabMin = fingerMin0 - block.startMin
                                    var finished = false
                                    while (!finished) {
                                        val event = awaitPointerEvent()
                                        val ch = event.changes.firstOrNull { it.id == down.id }
                                        if (ch == null || !ch.pressed) {
                                            ch?.consume()
                                            if (ix.moveActive) {
                                                val tgt = ix.moveTargetStart
                                                if (tgt != null) {
                                                    val i = state.blocks.indexOfFirst { it.id == block.id }
                                                    if (i >= 0) state.blocks[i] = state.blocks[i].copy(startMin = tgt)
                                                }
                                                ix.selectedBlockId = null
                                            }
                                            ix.moveBlockId = null
                                            ix.moveActive = false
                                            ix.moveTargetStart = null
                                            finished = true
                                        } else {
                                            val dy = ch.position.y - ch.previousPosition.y
                                            val dx = ch.position.x - ch.previousPosition.x
                                            ix.moveTotal += Offset(dx, dy)
                                            ch.consume()
                                            if (ix.moveTotal.getDistance() > 3f) ix.moveActive = true
                                            if (ix.moveActive) {
                                                val broot = ix.blockRoots[block.id] ?: Offset.Zero
                                                val contentTop = ix.viewport.top - scroll.value
                                                val fingerY = broot.y + ix.moveStartLocal.y + ix.moveTotal.y
                                                val fingerMin = WINDOW_START + (fingerY - contentTop) / hourPx * 60f
                                                val dur = block.minutes.coerceAtLeast(15)
                                                val raw = Math.round((fingerMin - ix.moveGrabMin) / 15f) * 15
                                                val others = blocks.filter { it.id != block.id }
                                                    .map { it.startMin to (it.startMin + it.minutes) }
                                                ix.moveTargetStart = resolveMoveStart(raw, dur, others)
                                            }
                                        }
                                    }
                                }
                            }
                    )
                }
                // 移动中的目标位置预览
                val movingBlock = ix.moveBlockId?.let { id -> blocks.firstOrNull { it.id == id } }
                if (movingBlock != null && ix.moveActive) {
                    val tgt = ix.moveTargetStart ?: movingBlock.startMin
                    CalBlockView(
                        movingBlock.copy(startMin = tgt),
                        Modifier
                            .offset(y = (yDp(tgt.toFloat()) + 2f).dp)
                            .fillMaxWidth()
                            .then(Modifier.animatedBlockBounds(progress, blockX, 8.dp))
                            .height(((movingBlock.minutes / 60f * HOUR_H.value) - 4f).coerceAtLeast(2f).dp)
                            .graphicsLayer(alpha = 0.92f)
                    )
                }
                // 预选 / 拉伸预览：延伸区(35%) + 预选框 + 手柄 + 分钟提示
                val selBlock = ix.selectedBlockId?.let { id -> blocks.firstOrNull { it.id == id } }
                if (selBlock != null && !ix.moveActive) {
                    val rs = ix.resize?.takeIf { it.blockId == selBlock.id }
                    val dispStart = rs?.newStart ?: selBlock.startMin
                    val dispEnd = rs?.newEnd ?: (selBlock.startMin + selBlock.minutes)
                    val origStart = selBlock.startMin
                    val origEnd = selBlock.startMin + selBlock.minutes
                    val unionStart = minOf(dispStart, origStart)
                    val unionEnd = maxOf(dispEnd, origEnd)
                    val uTopDp = yDp(unionStart.toFloat()) + 2f
                    val uBottomDp = yDp(unionEnd.toFloat()) - 2f
                    val oTopDp = yDp(origStart.toFloat()) + 2f
                    val oBottomDp = yDp(origEnd.toFloat()) - 2f
                    Canvas(Modifier.matchParentSize()) {
                        val k = densityScale
                        val panelPx = 112.dp.toPx() * progress().coerceIn(0f, 1f)
                        val x = blockX.toPx()
                        val w = (size.width - panelPx - x - 8.dp.toPx()).coerceAtLeast(0f)
                        val uTop = uTopDp * k
                        val uBottom = uBottomDp * k
                        val oTop = oTopDp * k
                        val oBottom = oBottomDp * k
                        val col = taskColor(selBlock.colorIdx)
                        if (uTop < oTop) drawRect(col.copy(alpha = 0.35f), Offset(x, uTop), Size(w, oTop - uTop))
                        if (uBottom > oBottom) drawRect(col.copy(alpha = 0.35f), Offset(x, oBottom), Size(w, uBottom - oBottom))
                        val padH = 4.dp.toPx()
                        val padV = 3.5.dp.toPx()
                        drawRect(
                            Ink,
                            topLeft = Offset(x - padH, uTop - padV),
                            size = Size(w + 2 * padH, uBottom - uTop + 2 * padV),
                            style = Stroke(2.dp.toPx())
                        )
                    }

                    val othersRanges = blocks.filter { it.id != selBlock.id }.map { it.startMin to (it.startMin + it.minutes) }
                    val minStartBound = maxOf(
                        WINDOW_START,
                        othersRanges.filter { it.second <= origStart }.maxOfOrNull { it.second } ?: WINDOW_START
                    )
                    val maxEndBound = minOf(
                        WINDOW_END,
                        othersRanges.filter { it.first >= origEnd }.minOfOrNull { it.first } ?: WINDOW_END
                    )

                    fun commitResize() {
                        val rs0 = ix.resize
                        if (rs0 != null) {
                            val i = state.blocks.indexOfFirst { it.id == selBlock.id }
                            if (i >= 0) state.blocks[i] = state.blocks[i].copy(
                                startMin = rs0.newStart,
                                minutes = rs0.newEnd - rs0.newStart
                            )
                        }
                        ix.resize = null
                        ix.selectedBlockId = null
                    }

                    ResizeHandle(
                        modifier = Modifier.offset(x = blockX - 7.dp, y = (uTopDp - 7f).dp),
                        dark = true,
                        onDragStart = { ix.resize = ResizeSel(selBlock.id, origStart, origEnd) },
                        onDragBy = { accumY ->
                            val rs0 = ix.resize
                            if (rs0 != null) {
                                val raw = origStart + accumY / hourPx * 60f
                                val snapped = Math.round(raw / 15f) * 15
                                val ns = snapped.coerceIn(minStartBound, origEnd - 15)
                                ix.resize = rs0.copy(newStart = ns, newEnd = origEnd)
                            }
                        },
                        onDragEnd = { commitResize() },
                        onDragCancel = { ix.resize = null }
                    )
                    ResizeHandle(
                        modifier = Modifier.align(Alignment.TopEnd).offset {
                            val panelPx = 112.dp.toPx() * progress().coerceIn(0f, 1f)
                            IntOffset(-(1.dp.toPx() + panelPx).roundToInt(), (uBottomDp - 7f).dp.toPx().roundToInt())
                        },
                        dark = false,
                        onDragStart = { ix.resize = ResizeSel(selBlock.id, origStart, origEnd) },
                        onDragBy = { accumY ->
                            val rs0 = ix.resize
                            if (rs0 != null) {
                                val raw = origEnd + accumY / hourPx * 60f
                                val snapped = Math.round(raw / 15f) * 15
                                val ne = snapped.coerceIn(origStart + 15, maxEndBound)
                                ix.resize = rs0.copy(newStart = origStart, newEnd = ne)
                            }
                        },
                        onDragEnd = { commitResize() },
                        onDragCancel = { ix.resize = null }
                    )

                    val hintMin: Int? = when {
                        rs != null && rs.newStart != origStart -> rs.newStart % 60
                        rs != null && rs.newEnd != origEnd -> rs.newEnd % 60
                        else -> null
                    }
                    if (hintMin != null && hintMin != 0) {
                        val topEdge = rs != null && rs.newStart != origStart
                        val hintYDp = if (topEdge) uTopDp - 5.5f else uBottomDp - 5.5f
                        Text(
                            "%02d".format(hintMin),
                            style = TextStyle(fontFamily = FontFamily.Default, fontSize = 9.sp, lineHeight = 11.sp),
                            color = GreyMid, textAlign = TextAlign.End,
                            modifier = Modifier.offset(y = hintYDp.dp).width(37.dp)
                        )
                    }
                }
                // 现在时间标签：线上方 6
                if (state.selectedDate == LocalDate.now()) {
                    val now = LocalTime.now()
                    val nowMin = now.hour * 60 + now.minute
                    if (nowMin in WINDOW_START..WINDOW_END) {
                        val yDpVal = yDp(nowMin.toFloat())
                        Text(
                            "%02d:%02d".format(now.hour, now.minute),
                            style = Tx.NowLabel, color = Ink, textAlign = TextAlign.End,
                            modifier = Modifier.offset(y = (yDpVal - 6f).dp).width(37.dp)
                        )
                    }
                }
            }
        }
    }
}


/** 时间块宽度随展开进度从右侧收缩：父容器保持全屏宽布局，仅块自身重新测量 */
private fun Modifier.animatedBlockBounds(progress: () -> Float, startX: Dp, endGap: Dp): Modifier = this.layout { measurable, constraints ->
    val s = startX.roundToPx()
    val e = endGap.roundToPx()
    val panel = (112.dp.toPx() * progress().coerceIn(0f, 1f)).roundToInt()
    val innerMax = (constraints.maxWidth - s - e - panel).coerceAtLeast(0)
    val innerMin = (constraints.minWidth - s - e - panel).coerceAtLeast(0).coerceAtMost(innerMax)
    val placeable = measurable.measure(constraints.copy(minWidth = innerMin, maxWidth = innerMax))
    layout(constraints.maxWidth, placeable.height) {
        placeable.placeRelative(s, 0)
    }
}

@Composable
private fun ResizeHandle(
    modifier: Modifier,
    dark: Boolean,
    onDragStart: () -> Unit,
    onDragBy: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit
) {
    var accum by remember { mutableFloatStateOf(0f) }
    Box(
        modifier
            .size(14.dp)
            .background(if (dark) Ink else White, RoundedCornerShape(4.dp))
            .border(2.dp, Ink, RoundedCornerShape(4.dp))
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    accum = 0f
                    onDragStart()
                    var finished = false
                    while (!finished) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null) {
                            onDragCancel()
                            finished = true
                        } else if (!change.pressed) {
                            change.consume()
                            onDragEnd()
                            finished = true
                        } else {
                            val dy = change.position.y - change.previousPosition.y
                            accum += dy
                            change.consume()
                            onDragBy(accum)
                        }
                    }
                }
            }
    )
}

/** 暂存面板：宽度在测量阶段按进度插值，内容固定 112dp 裁切（不触发重组） */
@Composable
private fun AnimatedPanelBox(
    progress: () -> Float,
    background: Color,
    content: @Composable () -> Unit
) {
    // 固定 112dp 宽测量；可见宽度在绘制阶段按进度裁剪（不依赖测量失效，展开/收起都可靠）
    Box(
        Modifier
            .drawWithContent {
                val fullW = 112.dp.toPx()
                val wpx = (fullW * progress().coerceIn(0f, 1f)).coerceIn(0f, fullW)
                clipRect(left = 0f, top = 0f, right = wpx, bottom = size.height) {
                    this@drawWithContent.drawContent()
                }
            }
            .clip(RoundedCornerShape(20.dp))
            .background(background)
            .border(3.dp, BallRed, RoundedCornerShape(20.dp))
    ) {
        Box(
            Modifier
                .requiredWidth(112.dp)
                .fillMaxHeight()
                .padding(start = 8.dp, end = 8.dp, top = 16.dp)
        ) { content() }
    }
}

/** 日历页展开布局：progress 只在测量阶段读；时间轴宽 = W - 面板可见宽，面板贴右 */
@Composable
private fun CalendarExpandLayout(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    timeline: @Composable () -> Unit,
    panel: @Composable () -> Unit
) {
    Layout(
        modifier = modifier,
        content = {
            timeline()
            panel()
        }
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val panelFullW = 112.dp.toPx().roundToInt()
        val t = progress().coerceIn(0f, 1f)
        val panelW = (panelFullW * t).roundToInt().coerceIn(0, panelFullW)
        val tlW = (width - panelW).coerceAtLeast(0)
        val tlP = measurables[0].measure(Constraints.fixed(tlW, height))
        val panelP = measurables[1].measure(Constraints.fixed(panelFullW, height))
        layout(width, height) {
            tlP.placeRelative(0, 0)
            if (panelW > 0) panelP.placeRelative(width - panelW, 0)
        }
    }
}

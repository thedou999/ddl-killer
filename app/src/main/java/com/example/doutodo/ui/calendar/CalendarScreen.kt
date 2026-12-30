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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.unit.sp
import com.example.doutodo.data.CalBlock
import com.example.doutodo.data.TaskItem
import com.example.doutodo.ui.AppState
import com.example.doutodo.ui.ball.StagingContent
import com.example.doutodo.ui.components.CalBlockView
import com.example.doutodo.ui.components.formatRange
import com.example.doutodo.ui.motion.AnimatedPanelBox
import com.example.doutodo.ui.motion.FlowMotion
import com.example.doutodo.ui.motion.PageGeometry
import com.example.doutodo.ui.motion.PanelAnchor
import com.example.doutodo.ui.motion.PanelSpec
import com.example.doutodo.ui.motion.animatedHorizontalPadding
import com.example.doutodo.ui.motion.rememberExpandProgress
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
import com.example.doutodo.ui.theme.SurfaceSubtle
import com.example.doutodo.ui.theme.Tx
import com.example.doutodo.ui.theme.White
import com.example.doutodo.ui.theme.taskColor
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlinx.coroutines.withTimeoutOrNull

private val WEEK_CHARS = listOf("日", "一", "二", "三", "四", "五", "六")

@Composable
fun CalendarScreen(state: AppState, ix: CalendarIx, scroll: ScrollState) {
    val today = LocalDate.now()
    val sel = state.selectedDate
    val density = LocalDensity.current
    val densityScale = density.density
    val pageGeometry = remember { PageGeometry() }

    // 缩放后每小时像素高度由「当前时间轴视口高度 / 可见小时数」决定；只在回调/布局阶段调用
    fun hourPxNow(): Float = hourHeightPx(ix.viewport.height, ix.zoom)
    fun yDp(min: Float): Float = (min - WINDOW_START) / 60f * hourPxNow() / densityScale

    fun minutesAtRoot(rootY: Float): Float {
        val contentTop = ix.viewport.top - scroll.value
        return WINDOW_START + (rootY - contentTop) / hourPxNow() * 60f
    }

    fun computePlacement(pointer: Offset): Int? {
        val t = ix.dragTask ?: return null
        val vp = ix.viewport
        if (vp.width <= 0f || pointer.x < vp.left || pointer.x > vp.right || pointer.y < vp.top || pointer.y > vp.bottom) return null
        val dur = t.minutes.coerceAtLeast(15)
        val others = state.blocksOn(sel).map { it.startMin to (it.startMin + it.minutes) }
        return resolvePlacementStart(minutesAtRoot(pointer.y), dur, others)
    }

    fun stagingDragModifier(t: TaskItem): Modifier {
        val key = "stage:${t.id}"
        return Modifier
            .onGloballyPositioned {
                if (!FlowMotion.deferGeometryUpdates) {
                    ix.nodeRoots[key] = pageGeometry.local(it)
                    ix.nodeSizes[key] = it.size.toSize()
                }
            }
            .pointerInput(t.id, sel) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { local ->
                        val root = ix.nodeRoots[key] ?: Offset.Zero
                        val size = ix.nodeSizes[key] ?: androidx.compose.ui.geometry.Size.Zero
                        ix.dragTask = t
                        ix.dragStartRoot = root + local
                        ix.dragTotal = Offset.Zero
                        ix.dragPointer = ix.dragStartRoot
                        ix.dragGrab = local
                        ix.dragSourceSize = size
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
                        if (tsk != null && ps != null) {
                            state.placeBlock(tsk.id, state.selectedDate, ps)
                            state.commit()
                        }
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

    val expand = rememberExpandProgress(state.ballExpanded)
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(White)
            .onGloballyPositioned {
                pageGeometry.root = it
                ix.pageSizePx = Size(it.size.width.toFloat(), it.size.height.toFloat())
            }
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
                    Timeline(state, ix, scroll, pageGeometry, placingId = state.placingTaskId, fullWidth = fullWidth, progress = { expand.value })
                },
                panel = {
                    AnimatedPanelBox(
                        progress = { expand.value },
                        background = if (ix.dragTask != null) StagingDeep else StagingTint,
                        anchor = PanelAnchor.BottomEnd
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

        // 任务块长按拖动：整块跟手拖影（以长按点为轴），时间轴内用双弧线占位符提示落点
        val ghostBlock = ix.moveBlockId?.let { id -> state.blocksOn(state.selectedDate).firstOrNull { it.id == id } }
        if (ghostBlock != null) {
            BlockMoveGhost(state, ix, ghostBlock, fullWidth)
        }

        // 拖入放置浮层：预览双弧线 + 分钟提示 + 拖影
        val dragTask = ix.dragTask
        if (dragTask != null) {
            val vp = ix.viewport
            val d = density.density
            val vpLeftDp = vp.left / d
            val vpTopDp = (vp.top - scroll.value) / d
            val blockXdp = 44f
            val timelineWDp = vp.width / d
            val blockWdp = timelineWDp - blockXdp - 8f
            val ps = ix.previewStart
            val dur = dragTask.minutes.coerceAtLeast(15)
            if (ps != null) {
                val topDp = vpTopDp + yDp(ps.toFloat()) + 2f
                val hDp = (dur / 60f * (hourPxNow() / densityScale) - 4f).coerceAtLeast(2f)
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
                            val vpl = ix.viewport.left / dd
                            val tw = ix.viewport.width / dd
                            xDp = vpl + blockXdp + (tw - blockXdp - 8f - 101f) / 2f
                            val vpt = (ix.viewport.top - scroll.value) / dd
                            yDpVal = vpt + yDp(psNow.toFloat()) + 2f
                        } else {
                            val srcW = ix.dragSourceSize.width.coerceAtLeast(1f)
                            val srcH = ix.dragSourceSize.height.coerceAtLeast(1f)
                            val grabX = (ix.dragGrab.x / srcW).coerceIn(0f, 1f) * 101f
                            val grabY = (ix.dragGrab.y / srcH).coerceIn(0f, 1f) * 38f
                            xDp = ix.dragPointer.x / dd - grabX
                            yDpVal = ix.dragPointer.y / dd - grabY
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
            val dateDesc = buildString {
                append(date.monthValue).append("月").append(date.dayOfMonth).append("日 周").append(WEEK_CHARS[i])
                if (date == LocalDate.now()) append("，今天")
                if (hasBlock) append("，有任务")
                if (selected) append("，已选中")
            }
            Column(
                Modifier.weight(1f)
                    .clickable { state.selectedDate = date }
                    .semantics(mergeDescendants = true) {
                        contentDescription = dateDesc
                        this.selected = selected
                    },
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
    pageGeometry: PageGeometry,
    placingId: String?,
    fullWidth: Dp,
    progress: () -> Float
) {
    val lineX = 44.dp
    // 时间块左缘常态与展开态都贴住时间轴（x=44dp），展开时只从右侧压缩
    val blockX = 44.dp
    val density = LocalDensity.current
    val densityScale = density.density
    val scope = rememberCoroutineScope()

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .clipToBounds()
            .background(White)
            .onGloballyPositioned { coords ->
                if (FlowMotion.deferGeometryUpdates) return@onGloballyPositioned
                ix.viewport = Rect(pageGeometry.local(coords), Size(coords.size.width.toFloat(), coords.size.height.toFloat()))
            }
            .pointerInput(placingId) {
                if (placingId != null) return@pointerInput
                awaitEachGesture {
                    val first = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val firstId = first.id
                    var secondId: PointerId? = null
                    while (secondId == null) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val ch1 = event.changes.firstOrNull { it.id == firstId }
                        if (ch1 == null || !ch1.pressed) return@awaitEachGesture
                        val second = event.changes.firstOrNull { it.id != firstId && it.pressed }
                        if (second != null) {
                            secondId = second.id
                            if (ix.dragTask != null || ix.moveBlockId != null || ix.selectedBlockId != null) {
                                return@awaitEachGesture
                            }
                            ix.resize = null
                            ix.moveBlockId = null
                            ix.moveActive = false
                            ix.moveEdgeDir = 0
                            ix.moveOverBall = false
                            state.ballHover = false
                            val p1 = ch1.position
                            val p2 = second.position
                            val startZoom = ix.zoom
                            var currentZoom = startZoom
                            val startScroll = scroll.value.toFloat()
                            val startCentroidY = (p1.y + p2.y) / 2f
                            var prevDistance = (p2 - p1).getDistance().coerceAtLeast(1f)
                            ix.pinching = true
                            ix.previewZoom = startZoom
                            ix.previewScrollPx = startScroll
                            ix.pinchPreviewActive = true
                            event.changes.forEach { if (it.pressed) it.consume() }
                            var committed = false
                            try {
                                var ended = false
                                while (!ended) {
                                    val ev = awaitPointerEvent(PointerEventPass.Initial)
                                    val a = ev.changes.firstOrNull { it.id == firstId }
                                    val b = ev.changes.firstOrNull { it.id == secondId }
                                    if (a == null || b == null || !a.pressed || !b.pressed) {
                                        ended = true
                                    } else {
                                        val dist = (b.position - a.position).getDistance().coerceAtLeast(1f)
                                        val nextZoom = clampZoom(currentZoom * (dist / prevDistance))
                                        prevDistance = dist
                                        val centroidY = (a.position.y + b.position.y) / 2f
                                        if (nextZoom != currentZoom) {
                                            currentZoom = nextZoom
                                            val vh = ix.viewport.height
                                            val maxScroll = (timelineContentHeightPx(vh, currentZoom) - vh).coerceAtLeast(0f)
                                            ix.previewScrollPx = pinchScrollTargetPx(
                                                startScrollPx = startScroll,
                                                startFocusY = startCentroidY,
                                                startZoom = startZoom,
                                                currentZoom = currentZoom,
                                                currentCentroidY = centroidY,
                                            ).coerceIn(0f, maxScroll)
                                            ix.previewZoom = currentZoom
                                        }
                                        ev.changes.forEach { if (it.pressed) it.consume() }
                                    }
                                }
                                if (currentZoom != startZoom) {
                                    // 松手提交一次：布局切到新缩放，保留预览直到布局+滚动补偿完成，避免闪跳
                                    ix.pendingZoomScrollPx = ix.previewScrollPx
                                    ix.zoom = currentZoom
                                    ix.bucketZoom = currentZoom
                                    committed = true
                                } else {
                                    ix.pinchPreviewActive = false
                                    committed = true
                                }
                            } finally {
                                ix.pinching = false
                                if (!committed) {
                                    ix.pinchPreviewActive = false
                                    ix.pendingZoomScrollPx = null
                                }
                            }
                            break
                        }
                    }
                }
            }
    ) {
        val viewportHeightPx = constraints.maxHeight.toFloat()
        fun hourPxNow(): Float = hourHeightPx(viewportHeightPx, ix.zoom)
        fun yPxNow(min: Float): Float = (min - WINDOW_START) / 60f * hourPxNow()
        // 仅在组合阶段使用：手势/选中期间缩放不变，桶样式也只随松手提交更新
        val bucketZoom = ix.bucketZoom
        val pinchActive = ix.pinchPreviewActive
        val fourDpPx = with(density) { 4.dp.toPx() }
        val twoDpPx = with(density) { 2.dp.toPx() }
        // 根据当前长按锚点页面 Y / 当前滚动 / 当前缩放，重新求合法落点（拖块与自动滚动共用）
        fun recomputeBlockMoveTarget() {
            val id = ix.moveBlockId ?: return
            val moving = state.blocksOn(state.selectedDate).firstOrNull { it.id == id } ?: return
            val fingerPageY = ix.moveStartPage.y + ix.moveTotal.y
            val contentTop = ix.viewport.top - scroll.value
            val fingerMin = WINDOW_START + (fingerPageY - contentTop) / hourPxNow() * 60f
            val raw = Math.round((fingerMin - ix.moveGrabMin) / 15f) * 15
            val others = state.blocksOn(state.selectedDate)
                .filter { it.id != id }
                .map { it.startMin to (it.startMin + it.minutes) }
            ix.moveTargetStart = resolveMoveStart(raw, moving.minutes.coerceAtLeast(15), others)
        }
        // 拖块靠近时间轴上下边缘时自动滚动（指针不动也持续更新落点）
        LaunchedEffect(ix.moveEdgeDir, ix.moveBlockId, ix.moveActive) {
            val id = ix.moveBlockId
            if (id == null || !ix.moveActive || ix.moveEdgeDir == 0 || ix.moveOverBall) return@LaunchedEffect
            while (ix.moveEdgeDir != 0 && ix.moveBlockId == id && ix.moveActive && !ix.moveOverBall) {
                scroll.scrollBy(ix.moveEdgeDir * 10f)
                recomputeBlockMoveTarget()
                delay(16)
            }
        }
        val overlayHourDp = hourHeightPx(viewportHeightPx, bucketZoom) / densityScale
        fun yOverlayDp(min: Float): Float = (min - WINDOW_START) / 60f * overlayHourDp

        // 轴标签预测量（只在组合/密度变化时一次），捏合预览直接复用，字号固定不缩放
        val textMeasurer = rememberTextMeasurer()
        val labelWidthPx = with(density) { 37.dp.roundToPx() }
        val hourLabelLayouts = remember(textMeasurer, density, labelWidthPx) {
            (0..23).map { h ->
                textMeasurer.measure(
                    text = "$h:00",
                    style = Tx.AxisLabel.copy(color = GreyMid, textAlign = TextAlign.End),
                    maxLines = 1,
                    constraints = Constraints(minWidth = labelWidthPx, maxWidth = labelWidthPx),
                )
            }
        }

        Column(
            Modifier.fillMaxSize().verticalScroll(scroll)
                .graphicsLayer { alpha = if (ix.pinchPreviewActive) 0f else 1f }
        ) {
            Box(
                Modifier
                    .wrapContentWidth(Alignment.Start, unbounded = true)
                    .requiredWidth(fullWidth)
                    .dynamicHeightPx { timelineContentHeightPx(viewportHeightPx, ix.zoom).roundToInt() }
                    .onGloballyPositioned {
                        val pending = ix.pendingZoomScrollPx
                        if (pending != null) {
                            ix.pendingZoomScrollPx = null
                            scope.launch {
                                scroll.scrollTo(pending.roundToInt().coerceIn(0, scroll.maxValue))
                                // 新布局与滚动位置都就绪后再撤掉捏合预览，避免闪跳
                                if (!ix.pinching && ix.pinchPreviewActive) ix.pinchPreviewActive = false
                            }
                        }
                    }
                    .then(
                        if (placingId != null) Modifier.pointerInput(placingId, state.selectedDate) {
                            detectTapGestures { offset ->
                                val t = state.taskById(placingId) ?: return@detectTapGestures
                                val dur = t.minutes.coerceAtLeast(15)
                                val rawMin = WINDOW_START + offset.y / hourPxNow() * 60f
                                val others = state.blocksOn(state.selectedDate)
                                    .map { it.startMin to (it.startMin + it.minutes) }
                                val start = resolvePlacementStart(rawMin, dur, others) ?: return@detectTapGestures
                                state.placeBlock(placingId, state.selectedDate, start)
                                state.commit()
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
                        .background(White)
                )
                // 网格 / 轴线（完整 24 小时；只绘制，不承载文字缩放）
                Canvas(Modifier.fillMaxSize()) {
                    val hourPx = hourPxNow()
                    val x0 = lineX.toPx()
                    drawLine(BorderDefault, Offset(x0, 0f), Offset(x0, size.height), strokeWidth = 1.dp.toPx())
                    for (h in 0..24) {
                        val y = h * hourPx
                        drawLine(BorderDefault, Offset(x0, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                        if (h < 24) {
                            drawLine(
                                HALF_LINE, Offset(x0, y + hourPx / 2),
                                Offset(size.width, y + hourPx / 2), strokeWidth = 1.dp.toPx()
                            )
                        }
                    }
                }
                // 整点标签 0:00–23:00：位置随缩放走布局阶段，文字字号不缩放
                for (h in 0..23) {
                    Text(
                        "%d:00".format(h),
                        style = Tx.AxisLabel, color = GreyMid, textAlign = TextAlign.End,
                        modifier = Modifier
                            .offset {
                                val y = if (h == 0) 2.dp.toPx() else h * hourPxNow() - 6.75f * densityScale
                                IntOffset(0, y.roundToInt())
                            }
                            .width(37.dp)
                    )
                }
                // 时间块：位置/高度只通过布局阶段读取 zoom（文字不缩放）；桶样式在松手时提交
                val blocks = state.blocksOn(state.selectedDate)
                blocks.forEach { block ->
                    val isMoving = ix.moveBlockId == block.id && ix.moveActive
                    CalBlockView(
                        block,
                        bucket = blockBucket(block.minutes, bucketZoom),
                        modifier = Modifier
                            .offset {
                                IntOffset(0, (yPxNow(block.startMin.toFloat()) + twoDpPx).roundToInt())
                            }
                            .fillMaxWidth()
                            .then(Modifier.animatedHorizontalPadding(start = { blockX }, end = { 8.dp + PanelSpec.Width * progress().coerceIn(0f, 1f) }))
                            .dynamicHeightPx {
                                ((block.minutes / 60f * hourPxNow()) - fourDpPx).roundToInt()
                                    .coerceAtLeast(twoDpPx.roundToInt())
                            }
                            .then(if (isMoving) Modifier.graphicsLayer(alpha = 0.35f) else Modifier)
                            .onGloballyPositioned { if (!FlowMotion.deferGeometryUpdates) ix.blockRoots[block.id] = pageGeometry.local(it) }
                            .pointerInput(block.id, state.selectedDate, placingId) {
                                if (placingId != null) return@pointerInput
                                val edgePx = 48.dp.toPx()
                                val ballHitRadiusPx = 96.dp.toPx()
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val phase = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val ch = event.changes.firstOrNull { it.id == down.id }
                                            if (ch == null || !ch.pressed) return@withTimeoutOrNull true
                                            if ((ch.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                                                return@withTimeoutOrNull true
                                            }
                                        }
                                        @Suppress("UNREACHABLE_CODE") true
                                    }
                                    // 暂不设计块完成态/点按编辑：短按无反应；位移超过 slop 交给时间轴滚动；双指捏合中不进入长按
                                    if (phase != null || ix.pinching) return@awaitEachGesture
                                    // 长按：静止松开 = 预选（出框与手柄）；移动 = 拖动换位
                                    ix.selectedBlockId = block.id
                                    ix.moveActive = false
                                    ix.moveTotal = Offset.Zero
                                    ix.moveTargetStart = block.startMin
                                    ix.moveEdgeDir = 0
                                    ix.moveOverBall = false
                                    val broot0 = ix.blockRoots[block.id] ?: Offset.Zero
                                    val fingerPage0 = broot0 + down.position
                                    ix.moveGrabOffset = down.position
                                    ix.moveStartPage = fingerPage0
                                    val contentTop0 = ix.viewport.top - scroll.value
                                    val fingerMin0 = WINDOW_START + (fingerPage0.y - contentTop0) / hourPxNow() * 60f
                                    ix.moveGrabMin = fingerMin0 - block.startMin
                                    ix.moveBlockId = block.id
                                    var finished = false
                                    while (!finished) {
                                        val event = awaitPointerEvent()
                                        val ch = event.changes.firstOrNull { it.id == down.id }
                                        if (ch == null || !ch.pressed) {
                                            ch?.consume()
                                            if (ix.moveActive) {
                                                if (ix.moveOverBall) {
                                                    // 拖到番茄球松手：删除该块
                                                    state.blocks.removeAll { it.id == block.id }
                                                    state.commit()
                                                } else {
                                                    val tgt = ix.moveTargetStart
                                                    if (tgt != null) {
                                                        val i = state.blocks.indexOfFirst { it.id == block.id }
                                                        if (i >= 0) {
                                                            state.blocks[i] = state.blocks[i].copy(startMin = tgt)
                                                            state.commit()
                                                        }
                                                    }
                                                }
                                                ix.selectedBlockId = null
                                            }
                                            ix.moveEdgeDir = 0
                                            ix.moveOverBall = false
                                            state.ballHover = false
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
                                                val fingerPage = ix.moveStartPage + ix.moveTotal
                                                val page = ix.pageSizePx
                                                val overBall = page.width > 0f && page.height > 0f &&
                                                    (fingerPage - Offset(page.width, page.height)).getDistance() <= ballHitRadiusPx
                                                if (overBall != ix.moveOverBall) {
                                                    ix.moveOverBall = overBall
                                                    state.ballHover = overBall
                                                }
                                                if (overBall) {
                                                    ix.moveEdgeDir = 0
                                                } else {
                                                    recomputeBlockMoveTarget()
                                                    val vp = ix.viewport
                                                    ix.moveEdgeDir = when {
                                                        fingerPage.y < vp.top + edgePx -> -1
                                                        fingerPage.y > vp.bottom - edgePx -> 1
                                                        else -> 0
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                    )
                }
                // 任务块拖动落点占位符：只画左上/右下两段圆角弧线（无填充无直边），实时随 moveTargetStart 更新
                val movingBlock = ix.moveBlockId?.let { id -> blocks.firstOrNull { it.id == id } }
                val movingActive = ix.moveActive
                if (movingBlock != null && movingActive) {
                    Canvas(Modifier.matchParentSize()) {
                        if (ix.moveOverBall) return@Canvas
                        val tgt = ix.moveTargetStart ?: return@Canvas
                        val hourPx = hourPxNow()
                        val top = (tgt - WINDOW_START) / 60f * hourPx + twoDpPx
                        val h = (movingBlock.minutes / 60f * hourPx - fourDpPx).coerceAtLeast(twoDpPx)
                        val x = blockX.toPx()
                        val endPad = 8.dp.toPx() + PanelSpec.Width.toPx() * progress().coerceIn(0f, 1f)
                        val contentW = fullWidth.toPx()
                        val w = (contentW - x - endPad).coerceAtLeast(0f)
                        val r = 12.dp.toPx()
                        val col = taskColor(movingBlock.colorIdx)
                        val stroke = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
                        drawArc(col, 180f, 90f, false, topLeft = Offset(x, top), size = Size(2 * r, 2 * r), style = stroke)
                        drawArc(col, 0f, 90f, false, topLeft = Offset(x + w - 2 * r, top + h - 2 * r), size = Size(2 * r, 2 * r), style = stroke)
                    }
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
                    val uTopDp = yOverlayDp(unionStart.toFloat()) + 2f
                    val uBottomDp = yOverlayDp(unionEnd.toFloat()) - 2f
                    val oTopDp = yOverlayDp(origStart.toFloat()) + 2f
                    val oBottomDp = yOverlayDp(origEnd.toFloat()) - 2f
                    Canvas(Modifier.matchParentSize()) {
                        val k = densityScale
                        val panelPx = PanelSpec.Width.toPx() * progress().coerceIn(0f, 1f)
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
                            if (i >= 0) {
                                state.blocks[i] = state.blocks[i].copy(
                                    startMin = rs0.newStart,
                                    minutes = rs0.newEnd - rs0.newStart
                                )
                                state.commit()
                            }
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
                                val raw = origStart + accumY / hourPxNow() * 60f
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
                            val panelPx = PanelSpec.Width.toPx() * progress().coerceIn(0f, 1f)
                            IntOffset(-(1.dp.toPx() + panelPx).roundToInt(), (uBottomDp - 7f).dp.toPx().roundToInt())
                        },
                        dark = false,
                        onDragStart = { ix.resize = ResizeSel(selBlock.id, origStart, origEnd) },
                        onDragBy = { accumY ->
                            val rs0 = ix.resize
                            if (rs0 != null) {
                                val raw = origEnd + accumY / hourPxNow() * 60f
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
                // 现在线画在所有任务块/预览之上，避免被任务块遮盖
                if (state.selectedDate == LocalDate.now()) {
                    val now = LocalTime.now()
                    val nowMin = now.hour * 60 + now.minute
                    if (nowMin in WINDOW_START..WINDOW_END) {
                        Canvas(Modifier.matchParentSize()) {
                            val hourPx = hourPxNow()
                            val nowY = (nowMin - WINDOW_START) / 60f * hourPx
                            val x0 = lineX.toPx()
                            drawLine(Ink, Offset(x0, nowY), Offset(size.width, nowY), strokeWidth = 2.dp.toPx())
                            drawCircle(Ink, radius = 4.dp.toPx(), center = Offset(x0, nowY))
                        }
                    }
                }
                // 现在时间标签：线上方 6（字号固定，仅位置随缩放走 placement）
                if (state.selectedDate == LocalDate.now()) {
                    val now = LocalTime.now()
                    val nowMin = now.hour * 60 + now.minute
                    if (nowMin in WINDOW_START..WINDOW_END) {
                        Text(
                            "%02d:%02d".format(now.hour, now.minute),
                            style = Tx.NowLabel, color = Ink, textAlign = TextAlign.End,
                            modifier = Modifier
                                .offset {
                                    val hourPx = hourPxNow()
                                    val y = (nowMin - WINDOW_START) / 60f * hourPx - 6.dp.toPx()
                                    IntOffset(0, y.roundToInt())
                                }
                                .width(37.dp)
                        )
                    }
                }
            }
        }
        if (pinchActive) {
            TimelinePinchPreview(
                state = state,
                ix = ix,
                viewportHeightPx = viewportHeightPx,
                contentWidthPx = with(density) { fullWidth.toPx() },
                blockLeftPx = with(density) { blockX.toPx() },
                labelWidthPx = labelWidthPx,
                hourLabelLayouts = hourLabelLayouts,
                progress = progress,
            )
        }
    }
}


/**
 * 任务块拖动跟手拖影：整块随手指自由移动，保持长按点相对块内的锚点不瞬移；
 * 时间轴上的实际落点由 Timeline 内的双圆角弧占位符实时表示。
 */
@Composable
private fun BlockMoveGhost(
    state: AppState,
    ix: CalendarIx,
    block: CalBlock,
    pageWidth: Dp,
) {
    val density = LocalDensity.current
    val hourPx = if (ix.viewport.height > 0f) {
        hourHeightPx(ix.viewport.height, ix.zoom)
    } else {
        with(density) { HOUR_H.toPx() } * ix.zoom
    }
    val hourDp = hourPx / density.density
    val ghostH = ((block.minutes / 60f * hourDp) - 4f).coerceAtLeast(2f).dp
    val panelInset = if (state.ballExpanded) PanelSpec.Width else 0.dp
    val ghostW = (pageWidth - 44.dp - 8.dp - panelInset).coerceAtLeast(0.dp)
    val wPx = with(density) { ghostW.toPx() }
    val hPx = with(density) { ghostH.toPx() }
    val originX = if (wPx > 0f) (ix.moveGrabOffset.x / wPx).coerceIn(0f, 1f) else 0f
    val originY = if (hPx > 0f) (ix.moveGrabOffset.y / hPx).coerceIn(0f, 1f) else 0f
    CalBlockView(
        block,
        bucket = blockBucket(block.minutes, ix.zoom),
        modifier = Modifier
            .offset {
                IntOffset(
                    (ix.moveStartPage.x + ix.moveTotal.x - ix.moveGrabOffset.x).roundToInt(),
                    (ix.moveStartPage.y + ix.moveTotal.y - ix.moveGrabOffset.y).roundToInt(),
                )
            }
            .width(ghostW)
            .height(ghostH)
            .graphicsLayer {
                alpha = if (ix.moveActive) 1f else 0f
                scaleX = 1.05f
                scaleY = 1.05f
                transformOrigin = TransformOrigin(originX, originY)
            }
    )
}

private data class PinchBlockTexts(
    val block: CalBlock,
    val bucket: BlockBucket,
    val title: TextLayoutResult,
    val time: TextLayoutResult?,
)

/**
 * 捏合过程中的纯绘制预览：内容树在捏合期间完全冻结（不重组/不重新布局/不改 ScrollState），
 * 只按 previewZoom/previewScrollPx 在 Canvas 上重绘网格、轴标签、任务块与现在线；
 * 文字均使用预测量好的布局结果、字号不变，只有块位置/高度与刻度间距随缩放变化。
 */
@Composable
private fun TimelinePinchPreview(
    state: AppState,
    ix: CalendarIx,
    viewportHeightPx: Float,
    contentWidthPx: Float,
    blockLeftPx: Float,
    labelWidthPx: Int,
    hourLabelLayouts: List<TextLayoutResult>,
    progress: () -> Float,
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val blocks = state.blocksOn(state.selectedDate)
    val bucketZoom = ix.bucketZoom
    val maxTextWidthPx = (contentWidthPx - blockLeftPx - with(density) { 20.dp.toPx() }).roundToInt().coerceAtLeast(1)
    val blockTexts = remember(blocks, bucketZoom, textMeasurer, density, maxTextWidthPx) {
        blocks.map { b ->
            val bucket = blockBucket(b.minutes, bucketZoom)
            val range = formatRange(b.startMin, b.minutes)
            val constraints = Constraints(maxWidth = maxTextWidthPx)
            val title: TextLayoutResult
            val time: TextLayoutResult?
            when (bucket) {
                BlockBucket.M15 -> {
                    title = textMeasurer.measure(
                        b.title, Tx.Block15Title.copy(color = InkSoft),
                        softWrap = false, maxLines = 1, constraints = constraints,
                    )
                    time = null
                }
                BlockBucket.M30 -> {
                    title = textMeasurer.measure(
                        b.title, Tx.Block30.copy(color = InkSoft),
                        softWrap = false, maxLines = 1, constraints = constraints,
                    )
                    time = textMeasurer.measure(
                        range, Tx.Block30Time.copy(color = InkTime),
                        softWrap = false, maxLines = 1, constraints = constraints,
                    )
                }
                BlockBucket.M45 -> {
                    title = textMeasurer.measure(
                        b.title, Tx.Block45Title.copy(color = InkSoft),
                        softWrap = false, maxLines = 1, constraints = constraints,
                    )
                    time = textMeasurer.measure(
                        range, Tx.Block45Time.copy(color = InkTime),
                        softWrap = false, maxLines = 1, constraints = constraints,
                    )
                }
                BlockBucket.H60 -> {
                    title = textMeasurer.measure(
                        b.title, Tx.BlockTitle.copy(color = InkSoft),
                        maxLines = 1, overflow = TextOverflow.Ellipsis, constraints = constraints,
                    )
                    time = textMeasurer.measure(
                        range, Tx.BlockTime.copy(color = InkTime),
                        maxLines = 1, constraints = constraints,
                    )
                }
            }
            PinchBlockTexts(b, bucket, title, time)
        }
    }
    val now = if (state.selectedDate == LocalDate.now()) LocalTime.now() else null
    val nowMin = now?.let { it.hour * 60 + it.minute }
    val nowLabel = remember(textMeasurer, nowMin) {
        if (now != null && nowMin != null) {
            textMeasurer.measure(
                "%02d:%02d".format(now.hour, now.minute),
                Tx.NowLabel.copy(color = Ink, textAlign = TextAlign.End),
                maxLines = 1,
                constraints = Constraints(minWidth = labelWidthPx, maxWidth = labelWidthPx),
            )
        } else null
    }

    Canvas(Modifier.fillMaxSize()) {
        val zoom = ix.previewZoom
        val hourPx = hourHeightPx(viewportHeightPx, zoom)
        val contentH = timelineContentHeightPx(viewportHeightPx, zoom)
        val scrollPx = ix.previewScrollPx.coerceIn(0f, (contentH - size.height).coerceAtLeast(0f))
        val lineX = 44.dp.toPx()
        val padH = 12.dp.toPx()
        val padEnd = 8.dp.toPx()

        // 背景（轴线右侧浅灰）
        drawRect(
            White,
            topLeft = Offset(lineX, 0f),
            size = Size((size.width - lineX).coerceAtLeast(0f), size.height),
        )
        // 网格与半格线
        val stroke1 = 1.dp.toPx()
        drawLine(BorderDefault, Offset(lineX, 0f), Offset(lineX, size.height), strokeWidth = stroke1)
        for (h in 0..24) {
            val y = h * hourPx - scrollPx
            drawLine(BorderDefault, Offset(lineX, y), Offset(size.width, y), strokeWidth = stroke1)
            if (h < 24) {
                val hy = y + hourPx / 2f
                drawLine(HALF_LINE, Offset(lineX, hy), Offset(size.width, hy), strokeWidth = stroke1)
            }
        }
        // 刻度标签（固定布局结果，只改位置）
        for (h in 0..23) {
            val rawY = if (h == 0) 2.dp.toPx() else h * hourPx - 6.75f * density.density
            val y = rawY - scrollPx
            if (y > -100f && y < size.height + 100f) {
                drawText(hourLabelLayouts[h], color = GreyMid, topLeft = Offset(0f, y))
            }
        }
        // 任务块：几何按当前预览缩放，文字用固定字号布局结果
        val blockRight = contentWidthPx - padEnd - PanelSpec.Width.toPx() * progress().coerceIn(0f, 1f)
        val blockW = (blockRight - blockLeftPx).coerceAtLeast(0f)
        val radius = 12.dp.toPx()
        for (row in blockTexts) {
            val b = row.block
            val top = b.startMin / 60f * hourPx - scrollPx + 2.dp.toPx()
            val h = (b.minutes / 60f * hourPx - 4.dp.toPx()).coerceAtLeast(2.dp.toPx())
            if (top > size.height || top + h < 0f) continue
            drawRoundRect(
                color = taskColor(b.colorIdx),
                topLeft = Offset(blockLeftPx, top),
                size = Size(blockW, h),
                cornerRadius = CornerRadius(radius, radius),
            )
            val textX = blockLeftPx + padH
            when (row.bucket) {
                BlockBucket.M15 -> drawText(row.title, color = InkSoft, topLeft = Offset(textX, top))
                BlockBucket.M30 -> {
                    drawText(row.title, color = InkSoft, topLeft = Offset(textX, top + 2.dp.toPx()))
                    row.time?.let {
                        drawText(
                            it, color = InkTime,
                            topLeft = Offset(textX + row.title.size.width + 12.dp.toPx(), top + 2.dp.toPx()),
                        )
                    }
                }
                BlockBucket.M45 -> {
                    val time = row.time
                    val rowTop = top + 5.dp.toPx()
                    if (time != null) {
                        val rowH = maxOf(row.title.size.height, time.size.height).toFloat()
                        drawText(
                            row.title, color = InkSoft,
                            topLeft = Offset(textX, rowTop + (rowH - row.title.size.height) / 2f),
                        )
                        drawText(
                            time, color = InkTime,
                            topLeft = Offset(
                                textX + row.title.size.width + 10.dp.toPx(),
                                rowTop + (rowH - time.size.height) / 2f,
                            ),
                        )
                    } else {
                        drawText(row.title, color = InkSoft, topLeft = Offset(textX, rowTop))
                    }
                }
                BlockBucket.H60 -> {
                    val titleTop = top + 5.dp.toPx()
                    drawText(row.title, color = InkSoft, topLeft = Offset(textX, titleTop))
                    row.time?.let {
                        drawText(
                            it, color = InkTime,
                            topLeft = Offset(textX, titleTop + row.title.size.height),
                        )
                    }
                }
            }
        }
        // 现在线/标签
        if (nowMin != null && nowMin in WINDOW_START..WINDOW_END) {
            val nowY = nowMin / 60f * hourPx - scrollPx
            drawLine(Ink, Offset(lineX, nowY), Offset(size.width, nowY), strokeWidth = 2.dp.toPx())
            drawCircle(Ink, radius = 4.dp.toPx(), center = Offset(lineX, nowY))
            nowLabel?.let { drawText(it, color = Ink, topLeft = Offset(0f, nowY - 6.dp.toPx())) }
        }
    }
}

/** 高度由 lambda 在布局阶段读取（用于捏合缩放时时间轴内容高度变化，不触发组合/重组） */
private fun Modifier.dynamicHeightPx(heightPx: () -> Int): Modifier = layout { measurable, constraints ->
    val h = heightPx().coerceAtLeast(0)
    val placeable = measurable.measure(constraints.copy(minHeight = h, maxHeight = h))
    layout(placeable.width, h) { placeable.placeRelative(0, 0) }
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

/** 日历页展开布局：时间轴宽度按进度让位，面板贴右并从右下角缩放展开 */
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
            // 面板始终贴右摆放；缩放原点为右下角（PanelAnchor.BottomEnd），视觉宽度随 t 从右边向左长出来
            if (t > 0f) panelP.placeRelative(width - panelFullW, 0)
        }
    }
}

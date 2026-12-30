package com.example.doutodo.ui.projects

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.animateBounds
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.doutodo.data.Criterion
import com.example.doutodo.data.Project
import com.example.doutodo.data.StagedRef
import com.example.doutodo.data.TaskItem
import com.example.doutodo.ui.AppState
import com.example.doutodo.ui.ball.StagingContent
import com.example.doutodo.ui.components.ColorDots
import com.example.doutodo.ui.components.ProjectBoxView
import com.example.doutodo.ui.components.ProjectChips
import com.example.doutodo.ui.components.TaskCardView
import com.example.doutodo.ui.motion.AnimatedPanelBox
import com.example.doutodo.ui.motion.FlowMotion
import com.example.doutodo.ui.motion.PageGeometry
import com.example.doutodo.ui.motion.PanelAnchor
import com.example.doutodo.ui.motion.PanelSpec
import com.example.doutodo.ui.motion.rememberExpandProgress
import com.example.doutodo.ui.theme.BallRed
import com.example.doutodo.ui.theme.BorderDefault
import com.example.doutodo.ui.theme.DangerRed
import com.example.doutodo.ui.theme.GreyFaint
import com.example.doutodo.ui.theme.GreyMid
import com.example.doutodo.ui.theme.GreyStrong
import com.example.doutodo.ui.theme.Ink
import com.example.doutodo.ui.theme.Motion
import com.example.doutodo.ui.theme.StagingTint
import com.example.doutodo.ui.theme.SurfaceSelected
import com.example.doutodo.ui.theme.SurfaceSubtle
import com.example.doutodo.ui.theme.Tx
import com.example.doutodo.ui.theme.White
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt

private sealed interface Sheet {
    data object None : Sheet
    data object NewTask : Sheet
    data object NewProject : Sheet
    data class EditTask(val id: String) : Sheet
    data class EditProject(val id: String) : Sheet
}

private sealed interface Entry {
    data class Proj(val p: Project) : Entry
    data class Task(val t: TaskItem) : Entry
}

private fun entryKey(e: Entry): String = when (e) {
    is Entry.Proj -> "proj:${e.p.id}"
    is Entry.Task -> "task:${e.t.id}"
}

@Composable
fun ProjectsScreen(state: AppState, scrollState: ScrollState = rememberScrollState()) {
    var sheet by remember { mutableStateOf<Sheet>(Sheet.None) }
    LaunchedEffect(sheet) { state.hideBall = sheet != Sheet.None }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            state.hideBall = false
            state.ballHover = false
        }
    }

    // 普通 HashMap：bounds 只在手势回调里读取，不参与组合；避免展开/收起逐帧布局变化时写 SnapshotStateMap 触发快照通知
    val bounds = remember { mutableMapOf<String, Rect>() }
    // 页面坐标原点引用：不进入 Snapshot 状态，避免 FLOW 平移时每帧写 state 触发重组
    val pageGeometry = remember { PageGeometry() }
    var dragEntry by remember { mutableStateOf<Entry?>(null) }
    var dragTotal by remember { mutableStateOf(Offset.Zero) }
    var dragRootStart by remember { mutableStateOf(Offset.Zero) }
    var dragGhostW by remember { mutableStateOf(0f) }
    var dragGhostH by remember { mutableStateOf(0f) }
    // 长按点相对被拖项左上角的偏移：拖动全程保持在指尖下，避免拖影跳到右下
    var dragGrab by remember { mutableStateOf(Offset.Zero) }
    var near by remember { mutableStateOf<String?>(null) }
    var edgeDir by remember { mutableIntStateOf(0) }

    // 拖动前快照（编辑/取消时恢复；删除/落位则保留实时结果）
    var snapLeft by remember { mutableStateOf<List<String>?>(null) }
    var snapRight by remember { mutableStateOf<List<String>?>(null) }
    var snapTasks by remember { mutableStateOf<List<TaskItem>?>(null) }
    var snapTaskOrder by remember { mutableStateOf<List<String>?>(null) }
    var snapStaged by remember { mutableStateOf<List<StagedRef>?>(null) }

    fun takeSnapshot() {
        snapLeft = state.leftKeys.toList()
        snapRight = state.rightKeys.toList()
        snapTasks = state.tasks.toList()
        snapTaskOrder = state.taskOrder.toList()
        snapStaged = state.staged.toList()
    }

    fun restoreSnapshot() {
        snapLeft?.let { state.leftKeys.clear(); state.leftKeys.addAll(it) }
        snapRight?.let { state.rightKeys.clear(); state.rightKeys.addAll(it) }
        snapTasks?.let { state.tasks.clear(); state.tasks.addAll(it) }
        snapTaskOrder?.let { state.taskOrder.clear(); state.taskOrder.addAll(it) }
        snapStaged?.let { state.staged.clear(); state.staged.addAll(it) }
    }

    fun clearDrag() {
        dragEntry = null
        dragTotal = Offset.Zero
        dragRootStart = Offset.Zero
        dragGhostW = 0f
        dragGhostH = 0f
        dragGrab = Offset.Zero
        near = null
        edgeDir = 0
        snapLeft = null
        snapRight = null
        snapTasks = null
        snapTaskOrder = null
        snapStaged = null
    }

    LaunchedEffect(near, state.ballExpanded) {
        // 仅收起态球吸附时放大；暂存框展开态拖入不放大
        state.ballHover = !state.ballExpanded && near == "ball"
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(White)
            .onGloballyPositioned { pageGeometry.root = it }
    ) {
        val density = LocalDensity.current
        val maxWPx = with(density) { maxWidth.toPx() }
        val maxHPx = with(density) { maxHeight.toPx() }
        fun dpPx(v: Float) = with(density) { v.dp.toPx() }

        fun commitOrder(left: List<String>, right: List<String>) {
            state.leftKeys.clear(); state.leftKeys.addAll(left)
            state.rightKeys.clear(); state.rightKeys.addAll(right)
        }

        /** 列中线（px）：普通 16/12/16、融合 128/8/16 */
        fun columnMidPx(): Float {
            val fused = state.ballExpanded
            val start = dpPx(if (fused) 128f else 16f)
            val gap = dpPx(if (fused) 8f else 12f)
            val end = dpPx(16f)
            val colW = (maxWPx - start - end - gap) / 2f
            return start + colW + gap / 2f
        }

        /** 命中当前 bounds 中的可拖项：优先任务行/卡片，其次项目盒 */
        fun hitTest(pos: Offset): Entry? {
            for ((k, r) in bounds) {
                if (!k.startsWith("task:") || !r.contains(pos)) continue
                val id = k.removePrefix("task:")
                val t = state.taskById(id) ?: continue
                val isStagedTaskRef = state.staged.any { it is StagedRef.TaskRef && it.taskId == id }
                if (isStagedTaskRef) {
                    if (!state.ballExpanded) continue
                    return Entry.Task(t)
                }
                val pid = t.projectId
                if (pid == null) {
                    val (l, rg) = effectiveColumns(state)
                    if (k in l || k in rg) return Entry.Task(t)
                } else {
                    val projStaged = state.isProjectStaged(pid)
                    val projVisible = projStaged || state.visibleProjects().any { it.id == pid }
                    val expanded = state.expandedProjects.contains(pid)
                    if (projVisible && expanded && (!projStaged || state.ballExpanded)) {
                        // 主列或暂存迷你盒中展开的任务行
                        return Entry.Task(t)
                    }
                }
            }
            for ((k, r) in bounds) {
                if (!k.startsWith("proj:") || !r.contains(pos)) continue
                val id = k.removePrefix("proj:")
                val pr = state.projectById(id) ?: continue
                val staged = state.isProjectStaged(id)
                if (staged && !state.ballExpanded) continue
                if (!staged && state.visibleProjects().none { it.id == id }) continue
                return Entry.Proj(pr)
            }
            return null
        }

        fun computeNear(finger: Offset, e: Entry): String? {
            if (finger.x < dpPx(88f) && finger.y > maxHPx - dpPx(88f)) return "ball"
            val delC = Offset(maxWPx - dpPx(42f), dpPx(48f))
            if ((finger - delC).getDistance() < dpPx(56f)) return "delete"
            val editC = Offset(maxWPx - dpPx(44f), maxHPx - dpPx(44f))
            if ((finger - editC).getDistance() < dpPx(56f)) return "edit"
            if (state.ballExpanded && finger.x < dpPx(120f)) return "panel"
            if (e is Entry.Task) {
                for ((k, r) in bounds) {
                    if (!k.startsWith("proj:") || !r.contains(finger)) continue
                    val pid = k.removePrefix("proj:")
                    if (state.isProjectStaged(pid)) continue
                    if (state.visibleProjects().none { it.id == pid }) continue
                    return k
                }
            }
            return null
        }

        /** 顶层项在列内/跨列实时让位（数据实时改，松手即结果） */
        fun placeTopLevel(e: Entry, finger: Offset) {
            val key = entryKey(e)
            val (left, right) = effectiveColumns(state)
            val inLeft = key in left
            val inRight = key in right
            if (!inLeft && !inRight) return
            val toLeft = finger.x < columnMidPx()
            val curTarget = if (toLeft) left else right
            val others = curTarget.filter { it != key }
            var idx = others.size
            for (i in others.indices) {
                val r = bounds[others[i]] ?: continue
                if (finger.y < r.center.y) { idx = i; break }
            }
            val newTarget = others.toMutableList().apply { add(idx, key) }
            val newLeft = if (toLeft) newTarget else left.filter { it != key }.toMutableList()
            val newRight = if (toLeft) right.filter { it != key }.toMutableList() else newTarget
            if (newLeft != state.leftKeys.toList() || newRight != state.rightKeys.toList()) {
                commitOrder(newLeft, newRight)
            }
        }

        fun livePlaceInColumns(e: Entry, finger: Offset) {
            when (e) {
                is Entry.Task -> {
                    val cur = state.taskById(e.t.id) ?: return
                    state.staged.removeAll { it is StagedRef.TaskRef && it.taskId == cur.id }
                    if (cur.projectId != null) {
                        state.updateTask(cur.id, cur.title, cur.minutes, cur.colorIdx, null)
                    }
                }
                is Entry.Proj -> {
                    state.staged.removeAll { it is StagedRef.ProjectRef && it.projectId == e.p.id }
                }
            }
            placeTopLevel(e, finger)
        }

        fun reorderInProject(projectId: String, draggedId: String, beforeId: String?) {
            val currentIds = state.visibleTasksOfProject(projectId).map { it.id }
            if (draggedId !in currentIds) return
            val desired = currentIds.filter { it != draggedId }.toMutableList()
            if (beforeId != null && desired.contains(beforeId)) {
                desired.add(desired.indexOf(beforeId), draggedId)
            } else {
                desired.add(draggedId)
            }
            if (desired == currentIds) return
            val order = state.taskOrder
            if (!order.contains(draggedId)) order.add(draggedId)
            order.remove(draggedId)
            if (beforeId != null && order.contains(beforeId)) {
                order.add(order.indexOf(beforeId), draggedId)
            } else {
                val lastId = desired.lastOrNull { it != draggedId }
                if (lastId != null && order.contains(lastId)) {
                    order.add(order.indexOf(lastId) + 1, draggedId)
                } else {
                    order.add(draggedId)
                }
            }
        }

        /** 任务进入项目盒：改变归属并实时插到指尖对应位置（收起盒追加到叠条末尾） */
        fun livePlaceInProject(e: Entry.Task, targetPid: String, finger: Offset) {
            val cur = state.taskById(e.t.id) ?: return
            state.staged.removeAll { it is StagedRef.TaskRef && it.taskId == cur.id }
            if (cur.projectId != targetPid) {
                state.updateTask(cur.id, cur.title, cur.minutes, cur.colorIdx, targetPid)
            }
            val others = state.visibleTasksOfProject(targetPid).filter { it.id != cur.id }
            val beforeId: String? = if (state.expandedProjects.contains(targetPid)) {
                val orderedByY = others.sortedBy { bounds["task:${it.id}"]?.top ?: Float.MAX_VALUE }
                orderedByY.firstOrNull { t ->
                    val r = bounds["task:${t.id}"] ?: return@firstOrNull false
                    finger.y < r.center.y
                }?.id
            } else null
            reorderInProject(targetPid, cur.id, beforeId)
        }

        /** 移入/重排暂存区：与列同一套实时让位逻辑（展开态按指尖 y 在暂存项间插入） */
        fun livePlaceInStaging(e: Entry, finger: Offset) {
            val targetRef: StagedRef = when (e) {
                is Entry.Task -> StagedRef.TaskRef(e.t.id)
                is Entry.Proj -> StagedRef.ProjectRef(e.p.id)
            }
            if (state.staged.none { it == targetRef }) state.staged.add(targetRef)
            if (!state.ballExpanded) return
            val current = state.staged.toList()
            val others = current.filter { it != targetRef }
            var idx = others.size
            for (i in others.indices) {
                val ref = others[i]
                val key = when (ref) {
                    is StagedRef.TaskRef -> "task:${ref.taskId}"
                    is StagedRef.ProjectRef -> "proj:${ref.projectId}"
                }
                val r = bounds[key] ?: continue
                if (finger.y < r.center.y) { idx = i; break }
            }
            val desired = others.toMutableList().apply { add(idx, targetRef) }
            if (desired != current) {
                state.staged.clear()
                state.staged.addAll(desired)
            }
        }

        fun applyLiveTarget(e: Entry, finger: Offset) {
            val n = computeNear(finger, e)
            near = n
            edgeDir = if (n == null) {
                val top = dpPx(96f)
                when {
                    finger.y < top + dpPx(44f) -> -1
                    finger.y > maxHPx - dpPx(44f) -> 1
                    else -> 0
                }
            } else 0
            when {
                n == "delete" || n == "edit" -> {}
                n == "ball" || n == "panel" -> livePlaceInStaging(e, finger)
                n != null && n.startsWith("proj:") && e is Entry.Task -> {
                    livePlaceInProject(e, n.removePrefix("proj:"), finger)
                }
                n == null -> livePlaceInColumns(e, finger)
                else -> {}
            }
        }

        fun deleteDragged(e: Entry) {
            when (e) {
                is Entry.Task -> {
                    state.tasks.removeAll { it.id == e.t.id }
                    state.taskOrder.remove(e.t.id)
                    state.staged.removeAll { it is StagedRef.TaskRef && it.taskId == e.t.id }
                    state.leftKeys.remove(entryKey(e))
                    state.rightKeys.remove(entryKey(e))
                }
                is Entry.Proj -> {
                    val taskIds = state.tasks.filter { it.projectId == e.p.id }.map { it.id }
                    state.tasks.removeAll { it.projectId == e.p.id }
                    taskIds.forEach { state.taskOrder.remove(it) }
                    state.projects.removeAll { it.id == e.p.id }
                    state.staged.removeAll { it is StagedRef.ProjectRef && it.projectId == e.p.id }
                    state.expandedProjects.remove(e.p.id)
                    state.leftKeys.remove(entryKey(e))
                    state.rightKeys.remove(entryKey(e))
                }
            }
        }

        fun finishDrag() {
            val e = dragEntry ?: return
            val finger = dragRootStart + dragTotal
            when (computeNear(finger, e)) {
                "edit" -> {
                    restoreSnapshot()
                    sheet = when (e) {
                        is Entry.Task -> Sheet.EditTask(e.t.id)
                        is Entry.Proj -> Sheet.EditProject(e.p.id)
                    }
                }
                "delete" -> { deleteDragged(e); state.commit() }
                else -> state.commit() // 列/项目盒/暂存已实时落位，松手后一次落库
            }
            clearDrag()
        }

        // 靠近上下边缘自动滚（两列一起）
        LaunchedEffect(edgeDir, dragEntry != null) {
            while (dragEntry != null && edgeDir != 0) {
                scrollState.scrollBy(edgeDir * 10f)
                dragEntry?.let { applyLiveTarget(it, dragRootStart + dragTotal) }
                delay(16)
            }
        }

        // 容器级统一拖拽手势（数据实时移动 → 各容器自然让位/动画）
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(state.ballExpanded, sheet, maxWPx, maxHPx) {
                    if (sheet != Sheet.None) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val hit = hitTest(down.position) ?: return@awaitEachGesture
                        val phase = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                            while (true) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull { it.id == down.id }
                                if (ch == null || !ch.pressed) return@withTimeoutOrNull true
                                if ((ch.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                                    return@withTimeoutOrNull true
                                }
                            }
                            @Suppress("UNREACHABLE_CODE") true
                        }
                        if (phase != null) return@awaitEachGesture
                        val r = bounds[entryKey(hit)]
                        dragRootStart = down.position
                        dragTotal = Offset.Zero
                        dragGhostW = r?.width ?: dpPx(158f)
                        dragGhostH = r?.height ?: dpPx(56f)
                        dragGrab = if (r != null && r.width > 0f && r.height > 0f) {
                            Offset(
                                (down.position.x - r.left).coerceIn(0f, r.width),
                                (down.position.y - r.top).coerceIn(0f, r.height),
                            )
                        } else {
                            Offset(dragGhostW / 2f, dragGhostH / 2f)
                        }
                        dragEntry = hit
                        near = null
                        edgeDir = 0
                        takeSnapshot()
                        var finished = false
                        try {
                            while (!finished) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull { it.id == down.id }
                                if (ch == null || !ch.pressed) {
                                    ch?.consume()
                                    finishDrag()
                                    finished = true
                                } else {
                                    val d = ch.position - ch.previousPosition
                                    ch.consume()
                                    dragTotal += d
                                    applyLiveTarget(hit, dragRootStart + dragTotal)
                                }
                            }
                        } catch (t: Throwable) {
                            if (dragEntry != null) {
                                restoreSnapshot()
                                clearDrag()
                            }
                            throw t
                        }
                    }
                }
        ) {
            Column(Modifier.fillMaxSize()) {
                // 顶栏：设置胶囊（52×28、顶 9）；卡区从 y=120 起
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 9.dp).height(28.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(Modifier.weight(1f))
                    Box(
                        Modifier
                            .size(width = 52.dp, height = 28.dp)
                            .background(SurfaceSubtle, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("设置", style = Tx.Meta, color = Ink)
                    }
                }
                Spacer(Modifier.height(59.dp))
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    ProjectsContent(state, dragEntry, near, bounds, { pageGeometry.origin() }, scrollState)
                }
            }
            // 右下角加号（56，浅灰底，十字 20×20 线宽 3）
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 16.dp)
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(SurfaceSubtle)
                    .semantics {
                        contentDescription = "新建任务或项目"
                        role = Role.Button
                    }
                    .clickable { sheet = Sheet.NewTask },
                contentAlignment = Alignment.Center
            ) {
                PlusIcon()
            }
            // 拖拽中落点指示：右上红色删除键（吸附 1.2）/右下浅灰编辑键（吸附 1.2）
            if (dragEntry != null) {
                val sDel = if (near == "delete") 1.2f else 1f
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 20.dp, end = 14.dp)
                        .graphicsLayer(scaleX = sDel, scaleY = sDel)
                        .size(56.dp)
                        .background(DangerRed, CircleShape)
                        .semantics { contentDescription = "松开删除" },
                    contentAlignment = Alignment.Center
                ) { TrashIcon() }
                val sEdit = if (near == "edit") 1.2f else 1f
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = 16.dp)
                        .graphicsLayer(scaleX = sEdit, scaleY = sEdit)
                        .size(56.dp)
                        .background(SurfaceSubtle, CircleShape)
                        .semantics { contentDescription = "松开编辑" },
                    contentAlignment = Alignment.Center
                ) { PencilIcon() }
            }
            // 跟手拖影（1.05）：以长按点为锚点，放大也围绕该锚点 → 手指下的相对位置不瞬移
            val de = dragEntry
            if (de != null) {
                val wDp = with(density) { (dragGhostW / density.density).dp }
                val ghostPadH = if (wDp < 130.dp) 8.dp else 12.dp
                val originX = if (dragGhostW > 0f) (dragGrab.x / dragGhostW).coerceIn(0f, 1f) else 0.5f
                val originY = if (dragGhostH > 0f) (dragGrab.y / dragGhostH).coerceIn(0f, 1f) else 0.5f
                Box(
                    Modifier
                        .offset {
                            IntOffset(
                                (dragRootStart.x + dragTotal.x - dragGrab.x).roundToInt(),
                                (dragRootStart.y + dragTotal.y - dragGrab.y).roundToInt(),
                            )
                        }
                        .width(wDp)
                        .graphicsLayer(
                            scaleX = 1.05f,
                            scaleY = 1.05f,
                            transformOrigin = TransformOrigin(originX, originY),
                        )
                ) {
                    EntryView(
                        state, de, { }, isDragged = false, reportBounds = false,
                        padH = ghostPadH
                    )
                }
            }
            AnimatedContent(
                targetState = sheet,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    EnterTransition.None togetherWith ExitTransition.None
                },
                label = "sheetOverlay"
            ) { target ->
                Box(Modifier.fillMaxSize()) {
                    if (target != Sheet.None) {
                        Box(
                            Modifier.fillMaxSize()
                                .animateEnterExit(
                                    enter = fadeIn(Motion.motionTween(Motion.ScrimIn, Motion.EaseOutStandard)),
                                    exit = fadeOut(Motion.motionTween(Motion.ScrimOut, Motion.EaseInStandard)),
                                    label = "sheetScrim"
                                )
                                .background(Color(0xFF111111).copy(alpha = 0.4f))
                                .clickable(onClick = { sheet = Sheet.None })
                        )
                        Box(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .animateEnterExit(
                                    enter = slideInVertically(
                                        animationSpec = Motion.motionTween(Motion.SheetOpen, Motion.EaseOutStandard)
                                    ) { it },
                                    exit = slideOutVertically(
                                        animationSpec = Motion.motionTween(Motion.SheetClose, Motion.EaseInStandard)
                                    ) { it },
                                    label = "sheetPanel"
                                )
                        ) {
                            when (target) {
                                Sheet.NewTask, Sheet.NewProject -> CreateSheet(
                                    state,
                                    if (target == Sheet.NewProject) FormKind.Project else FormKind.Task,
                                    onClose = { sheet = Sheet.None }
                                )
                                is Sheet.EditTask -> EditSheet(state, target, onClose = { sheet = Sheet.None })
                                is Sheet.EditProject -> EditSheet(state, target, onClose = { sheet = Sheet.None })
                                Sheet.None -> {}
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlusIcon() {
    Canvas(Modifier.size(20.dp)) {
        val w = 3.dp.toPx()
        drawRect(Ink, topLeft = Offset(size.width / 2 - w / 2, 0f), size = Size(w, size.height))
        drawRect(Ink, topLeft = Offset(0f, size.height / 2 - w / 2), size = Size(size.width, w))
    }
}

@Composable
private fun TrashIcon() {
    Canvas(Modifier.size(26.dp)) {
        val w = size.width; val h = size.height
        drawRoundRect(
            White, topLeft = Offset(w * 0.34f, h * 0.04f), size = Size(w * 0.32f, h * 0.12f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        )
        drawRoundRect(
            White, topLeft = Offset(w * 0.08f, h * 0.20f), size = Size(w * 0.84f, h * 0.12f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        )
        drawRoundRect(
            White, topLeft = Offset(w * 0.20f, h * 0.36f), size = Size(w * 0.60f, h * 0.56f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()), style = Stroke(width = 2.dp.toPx())
        )
        listOf(0.38f, 0.50f, 0.62f).forEach { fx ->
            drawLine(
                White, Offset(w * fx, h * 0.46f), Offset(w * fx, h * 0.82f),
                strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun PencilIcon() {
    Canvas(Modifier.size(26.dp)) {
        withTransform({ rotate(-45f, center) }) {
            drawRoundRect(
                Ink, topLeft = Offset(center.x - 3.dp.toPx(), center.y - 10.dp.toPx()),
                size = Size(6.dp.toPx(), 20.dp.toPx()), cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
        }
    }
}

/** 顶层可见项（可见项目盒 + 未暂存散任务） */
private fun topLevelMap(state: AppState): Map<String, Entry> {
    val m = LinkedHashMap<String, Entry>()
    state.visibleProjects().forEach { m["proj:${it.id}"] = Entry.Proj(it) }
    state.standaloneTasks().forEach { m["task:${it.id}"] = Entry.Task(it) }
    return m
}

/** 有效双列顺序：保留 state 中已存在键的顺序，新出现项追加到左列末尾 */
private fun effectiveColumns(state: AppState): Pair<MutableList<String>, MutableList<String>> {
    val m = topLevelMap(state)
    val left = state.leftKeys.filter { it in m }.toMutableList()
    val right = state.rightKeys.filter { it in m }.toMutableList()
    val seen = (left + right).toSet()
    m.keys.filter { it !in seen }.forEach { left.add(it) }
    return left to right
}

@Composable
private fun EntryView(
    state: AppState, e: Entry,
    onTaskClick: (String) -> Unit,
    isDragged: Boolean = false,
    reportBounds: Boolean = true,
    onBounds: (String, Rect) -> Unit = { _, _ -> },
    pageOrigin: () -> Offset = { Offset.Zero },
    padH: Dp = 12.dp,
    padHProvider: (() -> Dp)? = null,
    taskRowModifierFor: (TaskItem) -> Modifier = { Modifier },
    dropTarget: Boolean = false,
    draggedTaskId: String? = null,
    layoutModifier: Modifier = Modifier,
    allowToggle: Boolean = true
) {
    Box(
        layoutModifier
            .then(if (isDragged && e is Entry.Proj) Modifier.graphicsLayer(alpha = 0.55f) else Modifier)
            .onGloballyPositioned { coords ->
                if (FlowMotion.deferGeometryUpdates) return@onGloballyPositioned
                if (reportBounds) {
                    val p = coords.positionInRoot() - pageOrigin()
                    onBounds(entryKey(e), Rect(p, p + Offset(coords.size.width.toFloat(), coords.size.height.toFloat())))
                }
            }
    ) {
        when (e) {
            is Entry.Proj -> {
                val expanded = state.expandedProjects.contains(e.p.id)
                ProjectBoxView(
                    state, e.p, Modifier.fillMaxWidth(), expanded,
                    onToggle = {
                        if (allowToggle) {
                            if (expanded) state.expandedProjects.remove(e.p.id) else state.expandedProjects.add(e.p.id)
                            state.commit()
                        }
                    },
                    onTaskClick = { onTaskClick(it.id) },
                    padH = padH,
                    padHProvider = padHProvider,
                    taskItemModifier = if (expanded) taskRowModifierFor else { { Modifier } },
                    dropTargetScale = dropTarget,
                    draggedTaskId = draggedTaskId
                )
            }
            is Entry.Task -> TaskCardView(
                e.t, Modifier.fillMaxWidth(),
                faded = isDragged,
                padH = padH,
                padHProvider = padHProvider,
                onClick = { onTaskClick(e.t.id) }
            )
        }
    }
}

@Composable
private fun TwoColumns(
    state: AppState, onTaskClick: (String) -> Unit,
    dragEntry: Entry?, near: String?,
    bounds: MutableMap<String, Rect>, pageOrigin: () -> Offset,
    scrollState: ScrollState,
    boundsModifier: () -> Modifier,
    modifier: Modifier = Modifier,
    startPadding: Dp = 16.dp,
    endPadding: Dp = 16.dp,
    gapProvider: () -> Dp = { 12.dp },
    padHProvider: (() -> Dp)? = null
) {
    val map = topLevelMap(state)
    val (leftKeys, rightKeys) = effectiveColumns(state)
    val leftEntries = leftKeys.mapNotNull { map[it] }
    val rightEntries = rightKeys.mapNotNull { map[it] }
    val highlightedProjId = if (dragEntry is Entry.Task && near != null && near.startsWith("proj:")) {
        near.removePrefix("proj:")
    } else null
    val draggedTaskId = (dragEntry as? Entry.Task)?.t?.id

    @Composable
    fun Item(e: Entry) {
        val expanded = e is Entry.Proj && state.expandedProjects.contains(e.p.id)
        val isSource = dragEntry == e
        val key = entryKey(e)
        key(key) {
            EntryView(
                state, e, onTaskClick,
                isDragged = isSource,
                onBounds = { k, r -> bounds[k] = r }, pageOrigin = pageOrigin,
                padH = 12.dp,
                padHProvider = padHProvider,
                taskRowModifierFor = { t ->
                    Modifier
                        .onGloballyPositioned { coords ->
                            if (FlowMotion.deferGeometryUpdates) return@onGloballyPositioned
                            val p = coords.positionInRoot() - pageOrigin()
                            bounds["task:${t.id}"] =
                                Rect(p, p + Offset(coords.size.width.toFloat(), coords.size.height.toFloat()))
                        }
                        .then(boundsModifier())
                },
                dropTarget = e is Entry.Proj && highlightedProjId == e.p.id,
                draggedTaskId = draggedTaskId,
                layoutModifier = boundsModifier(),
                allowToggle = dragEntry == null
            )
        }
    }

    Column(modifier.verticalScroll(scrollState).padding(start = startPadding, end = endPadding)) {
        Layout(
            modifier = Modifier.fillMaxWidth(),
            content = {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    leftEntries.forEach { Item(it) }
                    Spacer(Modifier.height(4.dp))
                }
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    rightEntries.forEach { Item(it) }
                    Spacer(Modifier.height(4.dp))
                }
            }
        ) { measurables, constraints ->
            val gapPx = gapProvider().toPx().roundToInt().coerceAtLeast(0)
            val colW = ((constraints.maxWidth - gapPx) / 2).coerceAtLeast(0)
            val l = measurables[0].measure(Constraints(minWidth = colW, maxWidth = colW))
            val r = measurables[1].measure(Constraints(minWidth = colW, maxWidth = colW))
            layout(constraints.maxWidth, maxOf(l.height, r.height)) {
                l.placeRelative(0, 0)
                r.placeRelative(colW + gapPx, 0)
            }
        }
    }
}

/** 项目页展开布局：progress 只在测量阶段读；面板宽 112*t、列左缘 16+112*t */
@Composable
private fun ProjectsExpandLayout(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    panel: @Composable () -> Unit,
    columns: @Composable () -> Unit
) {
    Layout(
        modifier = modifier,
        content = {
            panel()
            columns()
        }
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val t = progress().coerceIn(0f, 1f)
        val panelFullW = PanelSpec.Width.toPx().roundToInt()
        val visibleW = (panelFullW * t).roundToInt().coerceIn(0, panelFullW)
        val leftX = (16.dp.toPx() + panelFullW * t).roundToInt().coerceIn(0, width)
        // 面板固定按 112dp 宽测量，绘制阶段自行裁剪到 visibleW
        val panelP = measurables[0].measure(Constraints.fixed(panelFullW, height))
        val colsW = (width - leftX).coerceAtLeast(0)
        val colsP = measurables[1].measure(Constraints.fixed(colsW, height))
        layout(width, height) {
            if (visibleW > 0) panelP.placeRelative(0, 0)
            colsP.placeRelative(leftX, 0)
        }
    }
}

@Composable
private fun ProjectsContent(
    state: AppState, dragEntry: Entry?, near: String?,
    bounds: MutableMap<String, Rect>, pageOrigin: () -> Offset,
    scrollState: ScrollState
) {
    // 暂存区展开/收起：progress 只在测量阶段读取，组合阶段不订阅 → 动画期间零重组
    val expand = rememberExpandProgress(state.ballExpanded)
    val dragActive = dragEntry != null
    // 间距/内边距也在布局阶段读进度（12↔8dp 连续变化，点击瞬间不再跳变）
    val animGap: () -> Dp = { (12f - 4f * expand.value).dp }
    val animPad: () -> Dp = { (12f - 4f * expand.value).dp }

    LookaheadScope {
        val scope = this
        // animateBounds 仅在拖拽实时让位期间启用；展开/收起期间完全不用弹簧（避免逐帧重定向）
        val boundsFactory: () -> Modifier = remember(scope, dragActive) {
            if (dragActive) {
                {
                    Modifier.animateBounds(
                        lookaheadScope = scope,
                        boundsTransform = { _, _ ->
                            if (Motion.reduceMotion) androidx.compose.animation.core.snap()
                            else spring(
                                dampingRatio = Motion.SpringDamping,
                                stiffness = Motion.SpringStiffness,
                                visibilityThreshold = Rect.VisibilityThreshold
                            )
                        }
                    )
                }
            } else {
                { Modifier }
            }
        }
        val taskBoundsModifier: (TaskItem) -> Modifier = { tt ->
            Modifier
                .onGloballyPositioned { coords ->
                    if (FlowMotion.deferGeometryUpdates) return@onGloballyPositioned
                    val p0 = coords.positionInRoot() - pageOrigin()
                    bounds["task:${tt.id}"] =
                        Rect(p0, p0 + Offset(coords.size.width.toFloat(), coords.size.height.toFloat()))
                }
                .then(boundsFactory())
        }
        val projectBoundsModifier: (Project) -> Modifier = { pp ->
            Modifier
                .onGloballyPositioned { coords ->
                    if (FlowMotion.deferGeometryUpdates) return@onGloballyPositioned
                    val p0 = coords.positionInRoot() - pageOrigin()
                    bounds["proj:${pp.id}"] =
                        Rect(p0, p0 + Offset(coords.size.width.toFloat(), coords.size.height.toFloat()))
                }
                .then(boundsFactory())
        }
        ProjectsExpandLayout(
            progress = { expand.value },
            modifier = Modifier.fillMaxSize(),
            panel = {
                AnimatedPanelBox(progress = { expand.value }, background = StagingTint, anchor = PanelAnchor.BottomStart) {
                    StagingContent(
                        state, padH = 7.dp,
                        onPickTask = {},
                        taskDragModifier = taskBoundsModifier,
                        projectBoxModifier = projectBoundsModifier,
                        longPressUnstage = false,
                        draggedTaskId = (dragEntry as? Entry.Task)?.t?.id,
                        draggedProjectId = (dragEntry as? Entry.Proj)?.p?.id
                    )
                }
            },
            columns = {
                TwoColumns(
                    state, { }, dragEntry, near,
                    bounds, pageOrigin, scrollState, boundsFactory,
                    Modifier.fillMaxHeight().fillMaxWidth(),
                    startPadding = 0.dp, endPadding = 16.dp,
                    gapProvider = animGap, padHProvider = animPad
                )
            }
        )
    }
}

/** 底部表单面板：固定高 520 白面板 + 30×4 灰把手（遮罩与进出场动画由上层 AnimatedContent 负责） */
@Composable
private fun SheetScaffold(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .height(520.dp)
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .background(White)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier.align(Alignment.CenterHorizontally).size(width = 30.dp, height = 4.dp)
                .background(GreyFaint, RoundedCornerShape(2.dp))
        )
        content()
    }
}

private enum class FormKind { Task, Project }

/** 新建面板（PRJ-02/03）：页签 + 表单 */
@Composable
private fun CreateSheet(state: AppState, initial: FormKind, onClose: () -> Unit) {
    var kind by remember { mutableStateOf(initial) }
    SheetScaffold {
        Spacer(Modifier.height(12.dp))
        FormTabs(kind) { kind = it }
        Spacer(Modifier.height(16.dp))
        when (kind) {
            FormKind.Task -> TaskFields(state, null, onClose)
            FormKind.Project -> ProjectFields(state, null, onClose)
        }
    }
}

/** 编辑面板（PRJ-07/08）：无页签，16sp 标题 18px 下 / 27px 上距 */
@Composable
private fun EditSheet(state: AppState, s: Sheet, onClose: () -> Unit) {
    SheetScaffold {
        Spacer(Modifier.height(18.dp))
        when (s) {
            is Sheet.EditTask -> {
                Text("编辑任务", style = Tx.SheetHeading, color = Ink)
                Spacer(Modifier.height(27.dp))
                TaskFields(state, state.taskById(s.id), onClose)
            }
            is Sheet.EditProject -> {
                Text("编辑项目", style = Tx.SheetHeading, color = Ink)
                Spacer(Modifier.height(27.dp))
                ProjectFields(state, state.projectById(s.id), onClose)
            }
            else -> {}
        }
    }
}

@Composable
private fun FormTabs(selected: FormKind, onSelect: (FormKind) -> Unit) {
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(36.dp)
            .background(SurfaceSubtle, RoundedCornerShape(18.dp))
            .padding(4.dp)
    ) {
        val half = maxWidth / 2
        val pillX by animateDpAsState(
            targetValue = if (selected == FormKind.Task) 0.dp else half,
            animationSpec = Motion.motionTween(Motion.Standard, Motion.EaseOutStandard),
            label = "tabPillX"
        )
        Box(
            Modifier
                .offset(x = pillX)
                .width(half)
                .fillMaxHeight()
                .background(White, RoundedCornerShape(14.dp))
        )
        Row(Modifier.fillMaxSize()) {
            FormTab("任务", selected == FormKind.Task, Modifier.weight(1f)) { onSelect(FormKind.Task) }
            FormTab("项目", selected == FormKind.Project, Modifier.weight(1f)) { onSelect(FormKind.Project) }
        }
    }
}

@Composable
private fun FormTab(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val color by animateColorAsState(
        targetValue = if (selected) Ink else GreyMid,
        animationSpec = Motion.motionTween(Motion.Quick, Motion.EaseOutStandard),
        label = "tabColor"
    )
    Box(
        modifier
            .fillMaxHeight()
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = if (selected) Tx.TabLabelSelected else Tx.TabLabel, color = color)
    }
}

@Composable
private fun FormLabel(text: String) {
    Text(text, style = Tx.FormLabel, color = GreyMid)
}

/** 输入框：48 高、#F5F5F5 底、圆角 12、文字距左 12、占位 #9A9A9A */
@Composable
private fun FormInput(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier.fillMaxWidth().height(48.dp).background(SurfaceSubtle, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.CenterStart
    ) {
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = Tx.FormField.copy(color = Ink),
            cursorBrush = SolidColor(Ink),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Text(placeholder, style = Tx.FormField, color = GreyFaint)
                    inner()
                }
            }
        )
    }
}

/**
 * 时长滚轮（PRJ-02）：容器 112 高、中央 32 高 #F1F1F1 带；
 * 时列 x=72、冒号 x=156、分列 x=200（相对面板左 16）；邻值 13/17.5 #9A9A9A，选中 16 SemiBold。
 * 点邻值切换；小时 0 不显示上邻值。
 */
@Composable
private fun DurationWheel(minutes: Int, onChange: (Int) -> Unit) {
    val h = minutes / 60
    val m = minutes % 60
    Box(Modifier.fillMaxWidth().height(112.dp).background(SurfaceSubtle, RoundedCornerShape(12.dp))) {
        Box(
            Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(32.dp)
                .background(SurfaceSelected, RoundedCornerShape(8.dp))
        )
        WheelColumn(
            modifier = Modifier.offset(x = 72.dp),
            value = h, unit = "小时",
            above = if (h > 0) "${h - 1}" else null,
            below = "${h + 1}",
            onAbove = { if (h > 0) onChange((h - 1) * 60 + m) },
            onBelow = { onChange((h + 1) * 60 + m) }
        )
        Text(":", style = Tx.Colon, color = Ink, modifier = Modifier.offset(x = 156.dp, y = 44.dp))
        WheelColumn(
            modifier = Modifier.offset(x = 200.dp),
            value = m, unit = "分",
            above = "${(m + 55) % 60}",
            below = "${(m + 5) % 60}",
            onAbove = { onChange(h * 60 + (m + 55) % 60) },
            onBelow = { onChange(h * 60 + (m + 5) % 60) }
        )
    }
}

@Composable
private fun WheelColumn(
    modifier: Modifier,
    value: Int,
    unit: String,
    above: String?,
    below: String,
    onAbove: () -> Unit,
    onBelow: () -> Unit
) {
    Box(modifier.width(60.dp).height(112.dp)) {
        if (above != null) {
            Text(
                above, style = Tx.WheelAdjacent, color = GreyFaint,
                modifier = Modifier.offset(y = 22.dp).clickable(onClick = onAbove).padding(vertical = 2.dp)
            )
        }
        Row(
            Modifier.offset(y = 44.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("$value", style = Tx.WheelSelected, color = Ink, maxLines = 1)
            Spacer(Modifier.width(4.dp))
            Text(unit, style = Tx.WheelUnit, color = Ink, maxLines = 1)
        }
        Text(
            below, style = Tx.WheelAdjacent, color = GreyFaint,
            modifier = Modifier.offset(y = 78.dp).clickable(onClick = onBelow).padding(vertical = 2.dp)
        )
    }
}

@Composable
private fun FormButtons(onClose: () -> Unit, onSave: () -> Unit) {
    val saveInteraction = remember { MutableInteractionSource() }
    val savePressed by saveInteraction.collectIsPressedAsState()
    val saveBg by animateColorAsState(
        targetValue = if (savePressed) Color(0xFF333333) else Ink,
        animationSpec = Motion.motionTween(Motion.Press),
        label = "saveBg"
    )
    Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            "取消", style = Tx.CancelLabel, color = GreyMid,
            modifier = Modifier.clickable(onClick = onClose).padding(top = 14.dp, bottom = 14.dp, end = 12.dp)
        )
        Spacer(Modifier.weight(1f))
        Box(
            Modifier
                .width(128.dp).height(48.dp)
                .background(saveBg, RoundedCornerShape(24.dp))
                .clickable(interactionSource = saveInteraction, indication = null, onClick = onSave),
            contentAlignment = Alignment.Center
        ) { Text("保存", style = Tx.ButtonLabel, color = White) }
    }
}

@Composable
private fun ColumnScope.TaskFields(state: AppState, initial: TaskItem?, onClose: () -> Unit) {
    var title by remember(initial?.id) { mutableStateOf(initial?.title ?: "") }
    var minutes by remember(initial?.id) { mutableStateOf(initial?.minutes ?: 30) }
    var colorIdx by remember(initial?.id) { mutableStateOf(initial?.colorIdx ?: 3) }
    var projectId by remember(initial?.id) { mutableStateOf(initial?.projectId) }

    FormLabel("标题")
    Spacer(Modifier.height(1.dp))
    FormInput(title, { title = it }, "任务名称")
    Spacer(Modifier.height(16.dp))
    FormLabel("预估时长")
    Spacer(Modifier.height(1.dp))
    DurationWheel(minutes) { minutes = it }
    Spacer(Modifier.height(16.dp))
    FormLabel("归属项目")
    Spacer(Modifier.height(1.dp))
    ProjectChips(state, projectId, { projectId = it })
    Spacer(Modifier.height(16.dp))
    FormLabel("颜色")
    Spacer(Modifier.height(7.dp))
    ColorDots(colorIdx, { colorIdx = it })
    Spacer(Modifier.weight(1f))
    FormButtons(onClose) {
        if (title.isNotBlank()) {
            val mins = minutes.coerceAtLeast(15)
            if (initial == null) state.addTask(title.trim(), mins, colorIdx, projectId)
            else state.updateTask(initial.id, title.trim(), mins, colorIdx, projectId)
            state.commit()
            onClose()
        }
    }
    Spacer(Modifier.height(8.dp))
}

private class CriterionRowState(id: String, text: String, done: Boolean) {
    val id: String = id
    var text by mutableStateOf(text)
    var done by mutableStateOf(done)
}

@Composable
private fun ColumnScope.ProjectFields(state: AppState, initial: Project?, onClose: () -> Unit) {
    var title by remember(initial?.id) { mutableStateOf(initial?.title ?: "") }
    var colorIdx by remember(initial?.id) { mutableStateOf(initial?.colorIdx ?: 4) }
    val editingCriteria = initial != null
    val rows = remember(initial?.id) {
        mutableStateListOf<CriterionRowState>().apply {
            if (initial != null && initial.criteria.isNotEmpty()) {
                initial.criteria.forEach { add(CriterionRowState(it.id, it.text, it.done)) }
            } else {
                add(CriterionRowState(UUID.randomUUID().toString(), "", false))
                add(CriterionRowState(UUID.randomUUID().toString(), "", false))
            }
        }
    }

    FormLabel("项目标题")
    Spacer(Modifier.height(1.dp))
    FormInput(title, { title = it }, "项目名称")
    Spacer(Modifier.height(16.dp))
    FormLabel("验收标准")
    Spacer(Modifier.height(1.dp))
    val rowsScroll = rememberScrollState()
    LaunchedEffect(rows.size) {
        if (rows.size > 2) rowsScroll.animateScrollTo(rowsScroll.maxValue)
    }
    Column(
        Modifier
            .heightIn(max = 124.dp)
            .verticalScroll(rowsScroll)
    ) {
        rows.forEachIndexed { idx, row ->
            val rowBg = when {
                !editingCriteria -> SurfaceSubtle
                row.done -> SurfaceSubtle
                else -> White
            }
            val bgColor by animateColorAsState(
                targetValue = rowBg,
                animationSpec = Motion.motionTween(Motion.Quick, Motion.EaseOutStandard),
                label = "critBg"
            )
            val circleColor by animateColorAsState(
                targetValue = if (row.done) Ink else SurfaceSubtle,
                animationSpec = Motion.motionTween(Motion.Quick, Motion.EaseOutStandard),
                label = "critCircle"
            )
            val textColor by animateColorAsState(
                targetValue = if (row.done) GreyMid else Ink,
                animationSpec = Motion.motionTween(Motion.Quick, Motion.EaseOutStandard),
                label = "critText"
            )
            Row(
                Modifier.fillMaxWidth().height(48.dp).background(bgColor, RoundedCornerShape(12.dp)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (editingCriteria) {
                    Box(
                        Modifier
                            .padding(start = 12.dp)
                            .size(20.dp)
                            .background(circleColor, CircleShape)
                            .clickable { row.done = !row.done }
                    )
                    Spacer(Modifier.width(12.dp))
                }
                BasicTextField(
                    value = row.text,
                    onValueChange = { row.text = it },
                    singleLine = true,
                    textStyle = Tx.FormField.copy(
                        color = textColor,
                        textDecoration = if (row.done) TextDecoration.LineThrough else null
                    ),
                    cursorBrush = SolidColor(Ink),
                    modifier = Modifier
                        .weight(1f)
                        .then(if (editingCriteria) Modifier else Modifier.padding(start = 12.dp)),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (row.text.isEmpty()) Text("验收标准", style = Tx.FormField, color = GreyFaint)
                            inner()
                        }
                    }
                )
                Box(
                    Modifier
                        .padding(end = 8.dp)
                        .size(24.dp)
                        .clickable { rows.removeAt(idx) },
                    contentAlignment = Alignment.Center
                ) { Text("×", style = Tx.DeleteX, color = GreyFaint) }
            }
            Spacer(Modifier.height(12.dp))
        }
        // 每行后带 12；最后一行到添加按钮需 16 → 再补 4
        Spacer(Modifier.height(4.dp))
    }
    Box(
        Modifier
            .width(120.dp).height(36.dp)
            .background(SurfaceSubtle, RoundedCornerShape(18.dp))
            .clickable { rows.add(CriterionRowState(UUID.randomUUID().toString(), "", false)) },
        contentAlignment = Alignment.Center
    ) { Text("+ 添加", style = Tx.AddCriterion, color = Ink) }
    Spacer(Modifier.height(20.dp))
    FormLabel("颜色")
    Spacer(Modifier.height(15.dp))
    ColorDots(colorIdx, { colorIdx = it })
    Spacer(Modifier.weight(1f))
    FormButtons(onClose) {
        if (title.isNotBlank()) {
            val criteria = rows.filter { it.text.isNotBlank() }
                .map { Criterion(it.id, it.text.trim(), it.done) }
            if (initial == null) state.addProject(title.trim(), colorIdx, criteria)
            else state.updateProject(initial.id, title.trim(), colorIdx, criteria)
            state.commit()
            onClose()
        }
    }
    Spacer(Modifier.height(8.dp))
}

package com.example.doutodo.ui.ball

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.doutodo.data.Project
import com.example.doutodo.data.StagedRef
import com.example.doutodo.data.TaskItem
import com.example.doutodo.ui.AppState
import com.example.doutodo.ui.components.ProjectBoxView
import com.example.doutodo.ui.components.TaskCardView
import com.example.doutodo.ui.theme.BallRed
import com.example.doutodo.ui.theme.GreyFaint
import com.example.doutodo.ui.theme.Ink
import com.example.doutodo.ui.theme.Tx
import androidx.compose.foundation.shape.CircleShape

/**
 * 暂存红球（静态脸），直径 144。
 * 圆心放在屏幕边缘与底栏上沿交点，露出四分之一圆（72×72）。
 * 脸相对球心：水平 ±36（日历页看左、项目页看右），眼中心 y=-44，眼 7×12 间距 12，嘴 16×4.5 浅弧。
 */
@Composable
fun TomatoBall(gazeLeft: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Canvas(Modifier.matchParentSize()) {
            val r = size.minDimension / 2f
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(BallRed, radius = r, center = c)
            val gazeX = if (gazeLeft) -36.dp.toPx() else 36.dp.toPx()
            val face = Offset(c.x + gazeX, c.y - 44.dp.toPx())
            val eyeW = 7.dp.toPx(); val eyeH = 12.dp.toPx()
            val gap = 12.dp.toPx()
            val eyeR = eyeW / 2f
            drawRoundRect(
                Ink,
                topLeft = Offset(face.x - gap - eyeW / 2, face.y - eyeH / 2),
                size = Size(eyeW, eyeH),
                cornerRadius = CornerRadius(eyeR, eyeR)
            )
            drawRoundRect(
                Ink,
                topLeft = Offset(face.x + gap - eyeW / 2, face.y - eyeH / 2),
                size = Size(eyeW, eyeH),
                cornerRadius = CornerRadius(eyeR, eyeR)
            )
            // 嘴：宽 16、浅弧（路径高约 4.5），3dp 圆头描边
            val mouthW = 16.dp.toPx()
            val top = face.y + 15.5.dp.toPx()
            val path = Path().apply {
                moveTo(face.x - mouthW / 2, top)
                quadraticBezierTo(face.x, top + 5.5.dp.toPx(), face.x + mouthW / 2, top)
            }
            drawPath(path, Ink, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}

/**
 * 暂存面板内容：项目迷你盒 + 任务卡（宽 96/压缩列宽，padH 按比例）。
 * taskDragModifier：日历页用于长按拖出放置（项目页不传则仅点选/长按移回）。
 */
@Composable
fun StagingContent(
    state: AppState,
    padH: Dp = 7.dp,
    onPickTask: (String) -> Unit,
    taskDragModifier: (TaskItem) -> Modifier = { Modifier },
    /** 项目页暂存面板：项目迷你盒（收起时）整体拖动 */
    projectBoxModifier: (Project) -> Modifier = { Modifier },
    /** 日历页长按是拖出放置，不再同时触发长按移回 */
    longPressUnstage: Boolean = true,
    /** 项目页拖动中：被拖任务/项目卡片以淡态占位 */
    draggedTaskId: String? = null,
    draggedProjectId: String? = null
) {
    Column(Modifier.verticalScroll(rememberScrollState())) {
        if (state.staged.isEmpty()) {
            Text(
                "暂存区空\n长按拖入",
                style = Tx.Caption, color = GreyFaint,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
            )
            return@Column
        }
        state.staged.forEach { ref ->
            key(ref) {
            when (ref) {
                is StagedRef.TaskRef -> {
                    val t = state.taskById(ref.taskId)
                    if (t != null) {
                        TaskCardView(
                            t, Modifier.fillMaxWidth().then(taskDragModifier(t)), padH = padH,
                            faded = t.id == draggedTaskId,
                            onClick = { onPickTask(t.id) },
                            onLongClick = if (longPressUnstage) ({ state.unstage(ref) }) else null
                        )
                    }
                }
                is StagedRef.ProjectRef -> {
                    val p = state.projectById(ref.projectId)
                    if (p != null) {
                        val expanded = state.expandedProjects.contains(p.id)
                        ProjectBoxView(
                            state, p,
                            Modifier.fillMaxWidth()
                                .then(projectBoxModifier(p))
                                .then(if (p.id == draggedProjectId) Modifier.graphicsLayer(alpha = 0.55f) else Modifier),
                            expanded,
                            onToggle = {
                                if (expanded) state.expandedProjects.remove(p.id) else state.expandedProjects.add(p.id)
                            },
                            onTaskClick = { onPickTask(it.id) },
                            onLongClick = if (longPressUnstage) ({ state.unstage(ref) }) else null,
                            taskListOverride = state.tasks.filter { t0 ->
                                t0.projectId == p.id &&
                                    state.staged.none { it is StagedRef.TaskRef && it.taskId == t0.id }
                            }.sortedBy { t0 ->
                                val i = state.taskOrder.indexOf(t0.id)
                                if (i < 0) Int.MAX_VALUE else i
                            },
                            padH = padH,
                            taskItemModifier = taskDragModifier,
                            draggedTaskId = draggedTaskId
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            }
        }
    }
}

private fun Modifier.unstageHint(): Modifier = this

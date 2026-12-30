package com.example.doutodo.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.doutodo.data.CalBlock
import com.example.doutodo.data.Project
import com.example.doutodo.data.TaskItem
import com.example.doutodo.ui.AppState
import com.example.doutodo.ui.calendar.BlockBucket
import com.example.doutodo.ui.calendar.blockBucket
import com.example.doutodo.ui.theme.BorderDefault
import com.example.doutodo.ui.theme.GreyFaint
import com.example.doutodo.ui.theme.GreyStrong
import com.example.doutodo.ui.theme.Ink
import com.example.doutodo.ui.theme.InkSoft
import com.example.doutodo.ui.theme.InkTime
import com.example.doutodo.ui.theme.Motion
import com.example.doutodo.ui.motion.animatedHorizontalPadding
import com.example.doutodo.ui.theme.ProgressTrack
import com.example.doutodo.ui.theme.SurfaceSubtle
import com.example.doutodo.ui.theme.TaskPalette
import com.example.doutodo.ui.theme.Tx
import com.example.doutodo.ui.theme.White
import com.example.doutodo.ui.theme.projectBorderColor
import com.example.doutodo.ui.theme.taskColor


fun formatRange(startMin: Int, durationMin: Int): String {
    fun f(m: Int) = "%02d:%02d".format(m / 60, m % 60)
    return "${f(startMin)} – ${f(startMin + durationMin)}"
}

/**
 * 项目页任务卡：高 56，圆角 12，标题 10/19 SemiBold #1F1F1F 顶 5，时长 8/15 #222222 贴标题下沿。
 * padH：主列 12 / 压缩列 8 / 暂存迷你 7（按定稿横向压缩比例）。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TaskCardView(
    task: TaskItem,
    modifier: Modifier = Modifier,
    faded: Boolean = false,
    amplified: Boolean = false,
    padH: Dp = 12.dp,
    padHProvider: (() -> Dp)? = null,
    onClick: () -> Unit = {},
    onLongClick: (() -> Unit)? = null
) {
    val bg = if (faded) lerp(taskColor(task.colorIdx), White, 0.65f) else taskColor(task.colorIdx)
    var m = modifier.clip(RoundedCornerShape(12.dp)).background(bg)
    if (amplified) m = m.graphicsLayer(scaleX = 1.05f, scaleY = 1.05f)
    m = if (onLongClick != null) {
        m.combinedClickable(onClick = onClick, onLongClick = onLongClick)
    } else {
        m.clickable(onClick = onClick)
    }
    Column(
        m.height(56.dp)
            .padding(top = 5.dp)
            .then(if (padHProvider != null) Modifier.animatedHorizontalPadding(padHProvider) else Modifier.padding(horizontal = padH))
    ) {
        Text(
            task.title, style = Tx.TaskTitle,
            color = if (faded) GreyStrong else InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        Text("${task.minutes}", style = Tx.TaskDuration, color = if (faded) GreyFaint else InkTime)
    }
}

/** 收起态任务条：高 12、步距 6（后条盖前条下半），圆角 8，盒高公式 96 + (n-1)*6 */
@Composable
fun TaskStack(taskList: List<TaskItem>, modifier: Modifier = Modifier) {
    if (taskList.isEmpty()) return
    val stackH = (12 + (taskList.size - 1) * 6).dp
    Box(modifier.fillMaxWidth().height(stackH)) {
        taskList.forEachIndexed { i, t ->
            Box(
                Modifier
                    .offset(y = (i * 6).dp)
                    .fillMaxWidth()
                    .height(12.dp)
                    .background(taskColor(t.colorIdx), RoundedCornerShape(8.dp))
            )
        }
    }
}

/** 进度条：高 6、圆角 3、轨道 #EDEDED，填充为项目边框色 */
@Composable
private fun ProgressLine(project: Project, modifier: Modifier = Modifier) {
    val total = project.criteria.size
    val done = project.criteria.count { it.done }
    val frac = if (total == 0) 0f else done.toFloat() / total
    Box(modifier.fillMaxWidth().height(6.dp).background(ProgressTrack, RoundedCornerShape(3.dp))) {
        if (frac > 0f) {
            Box(
                Modifier
                    .fillMaxWidth(frac)
                    .height(6.dp)
                    .background(projectBorderColor(project.colorIdx), RoundedCornerShape(3.dp))
            )
        }
    }
}

/**
 * 项目盒：白底、2dp 项目色边框、圆角 16。
 * 标题顶 12；标题下 16 进度条；再下 14 分割线；收起：下 7 叠条 + 底 8（h=96+(n-1)*6）；
 * 展开：分割线下 9 起任务行（高 48、行距 7、底 12）。
 * padH：主列 12 / 压缩列 8 / 暂存迷你 7。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ProjectBoxView(
    state: AppState,
    project: Project,
    modifier: Modifier = Modifier,
    expanded: Boolean,
    onToggle: () -> Unit,
    onTaskClick: (TaskItem) -> Unit = {},
    onProjectEdit: (String) -> Unit = {},
    onLongClick: (() -> Unit)? = null,
    /** 暂存面板迷你盒用：传入项目全部任务（可见性已由暂存决定） */
    taskListOverride: List<TaskItem>? = null,
    padH: Dp = 12.dp,
    padHProvider: (() -> Dp)? = null,
    /** 展开态单行拖拽：给每个任务行附加的 modifier（bounds 记录 + 手势） */
    taskItemModifier: (TaskItem) -> Modifier = { Modifier },
    /** 拖拽悬停时整盒放大 1.03 */
    dropTargetScale: Boolean = false,
    /** 正在被拖动的行（变淡） */
    draggedTaskId: String? = null,
    /** 项目盒头部（标题+进度+分割线）的拖拽 modifier（展开态整盒拖动用） */
    headerModifier: Modifier = Modifier
) {
    val border = projectBorderColor(project.colorIdx)
    val tasks = taskListOverride ?: state.visibleTasksOfProject(project.id)
    // 拖拽悬停整盒目标放大：弹簧缓动，仅在 layer 阶段读取，盒内任务随盒子一起平滑放大/恢复
    val dropScale = animateFloatAsState(
        targetValue = if (dropTargetScale) 1.03f else 1f,
        animationSpec = spring(dampingRatio = Motion.SpringDamping, stiffness = Motion.SpringStiffness),
        label = "projectDropScale"
    )
    val clickMod = if (onLongClick != null) {
        Modifier.combinedClickable(onClick = onToggle, onLongClick = onLongClick)
    } else {
        Modifier.clickable(onClick = onToggle)
    }
    Column(
        modifier
            .graphicsLayer {
                scaleX = dropScale.value
                scaleY = dropScale.value
            }
            .clip(RoundedCornerShape(16.dp))
            .background(White)
            .border(2.dp, border, RoundedCornerShape(16.dp))
            .then(clickMod)
            .padding(top = 12.dp, bottom = if (expanded) 12.dp else 8.dp)
            .then(if (padHProvider != null) Modifier.animatedHorizontalPadding(padHProvider) else Modifier.padding(horizontal = padH))
    ) {
        Column(Modifier.fillMaxWidth().then(headerModifier)) {
            Text(
                project.title, style = Tx.ProjectName, color = Ink, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            ProgressLine(project)
            Spacer(Modifier.height(14.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(BorderDefault))
        }
        if (expanded) {
            Spacer(Modifier.height(9.dp))
            Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(7.dp)) {
                tasks.forEach { t ->
                    key(t.id) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .then(if (t.id == draggedTaskId) Modifier.graphicsLayer(alpha = 0.55f) else Modifier)
                                .then(taskItemModifier(t))
                                .background(taskColor(t.colorIdx), RoundedCornerShape(12.dp))
                                .clickable { onTaskClick(t) }
                        ) {
                            Column(
                                Modifier
                                    .padding(top = 5.dp)
                                    .then(
                                        if (padHProvider != null) Modifier.animatedHorizontalPadding(padHProvider)
                                        else Modifier.padding(start = padH, end = padH)
                                    )
                            ) {
                                Text(
                                    t.title, style = Tx.TaskTitle, color = InkSoft,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis
                                )
                                Text("${t.minutes}", style = Tx.TaskDuration, color = InkTime)
                            }
                        }
                    }
                }
            }
        } else {
            Spacer(Modifier.height(7.dp))
            TaskStack(tasks)
        }
    }
}

/** 日历块四档渲染：桶由当前缩放下的渲染高度决定（blockBucket 升桶规则） */
@Composable
fun CalBlockView(
    block: CalBlock,
    modifier: Modifier = Modifier,
    bucket: BlockBucket = blockBucket(block.minutes, 1f),
) {
    val bg = taskColor(block.colorIdx)
    Box(
        modifier
            .background(bg, RoundedCornerShape(12.dp))
            .padding(start = 12.dp, end = 8.dp)
    ) {
        val range = formatRange(block.startMin, block.minutes)
        when (bucket) {
            BlockBucket.M15 -> Text(
                block.title, style = Tx.Block15Title, color = InkSoft, maxLines = 1, softWrap = false
            )
            BlockBucket.M30 -> Row(Modifier.padding(top = 2.dp)) {
                Text(block.title, style = Tx.Block30, color = InkSoft, maxLines = 1, softWrap = false)
                Spacer(Modifier.width(12.dp))
                Text(range, style = Tx.Block30Time, color = InkTime, maxLines = 1, softWrap = false)
            }
            BlockBucket.M45 -> Row(Modifier.padding(top = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(block.title, style = Tx.Block45Title, color = InkSoft, maxLines = 1, softWrap = false)
                Spacer(Modifier.width(10.dp))
                Text(range, style = Tx.Block45Time, color = InkTime, maxLines = 1, softWrap = false)
            }
            BlockBucket.H60 -> Column(Modifier.padding(top = 5.dp)) {
                Text(block.title, style = Tx.BlockTitle, color = InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(range, style = Tx.BlockTime, color = InkTime, maxLines = 1)
            }
        }
    }
}

/** 7 标准色点：28dp、间距 12；选中黑环 34dp 外扩 3 */
@Composable
fun ColorDots(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        TaskPalette.forEachIndexed { i, c ->
            val ring by animateFloatAsState(
                targetValue = if (i == selected) 1f else 0f,
                animationSpec = tween(Motion.Quick, easing = Motion.EaseOutStandard),
                label = "colorRing"
            )
            Box(
                Modifier
                    .size(28.dp)
                    .drawBehind {
                        if (ring > 0f) {
                            val r = 17.dp.toPx() * (0.85f + 0.15f * ring)
                            drawCircle(Ink.copy(alpha = ring), radius = r)
                        }
                    }
                    .background(c, CircleShape)
                    .clickable { onSelect(i) }
            )
            if (i < TaskPalette.lastIndex) Spacer(Modifier.width(12.dp))
        }
    }
}

/** 归属项目 chips：宽 104/104/88、高 36、圆角 18、间距 16、字 12sp */
@Composable
fun ProjectChips(state: AppState, selectedId: String?, onSelect: (String?) -> Unit, modifier: Modifier = Modifier) {
    val widths = listOf(104.dp, 104.dp, 88.dp)
    Row(modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
        state.visibleProjects().forEachIndexed { i, p ->
            val sel = p.id == selectedId
            Box(
                Modifier.width(widths.getOrElse(i) { 104.dp })
                    .height(36.dp)
                    .background(if (sel) Ink else SurfaceSubtle, RoundedCornerShape(18.dp))
                    .clickable { onSelect(if (sel) null else p.id) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    p.title,
                    style = if (sel) Tx.ChipLabelSelected else Tx.ChipLabel,
                    color = if (sel) White else Ink, maxLines = 1
                )
            }
            Spacer(Modifier.width(16.dp))
        }
    }
}

fun fadedColor(c: Color): Color = lerp(c, White, 0.65f)

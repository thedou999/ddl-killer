package com.example.doutodo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.doutodo.ui.AppState
import com.example.doutodo.ui.AppViewModel
import com.example.doutodo.ui.Tab
import com.example.doutodo.ui.ball.TomatoBall
import com.example.doutodo.ui.calendar.CalendarIx
import com.example.doutodo.ui.calendar.CalendarScreen
import com.example.doutodo.ui.projects.ProjectsScreen
import com.example.doutodo.ui.motion.FlowMotion
import com.example.doutodo.ui.theme.BorderDefault
import com.example.doutodo.ui.theme.DouTodoTheme
import com.example.doutodo.ui.theme.GreyFaint
import com.example.doutodo.ui.theme.Ink
import com.example.doutodo.ui.theme.Motion
import com.example.doutodo.ui.theme.Tx
import com.example.doutodo.ui.theme.White
import com.example.doutodo.ui.flow.FlowModel
import kotlinx.coroutines.flow.distinctUntilChanged

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DouTodoTheme {
                if (vm.ready) {
                    DouTodoShell(vm.state)
                } else {
                    Box(Modifier.fillMaxSize().background(White))
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // 进入后台时同步刷一次，降低刚操作完即被系统杀进程导致丢最后状态的概率
        vm.flushNow()
    }
}

@Composable
fun DouTodoShell(state: AppState) {
    val navInset = with(LocalDensity.current) { WindowInsets.navigationBars.getBottom(this).toDp() }
    // 页面级状态提升到 Shell：两页常驻并排，切换 tab / 球拖动切页都不丢滚动与手势态
    val calendarIx = remember { CalendarIx() }
    val calendarScroll = rememberScrollState()
    val projectsScroll = rememberScrollState()
    val scope = rememberCoroutineScope()

    // 页面流进度：0 = 项目页(右)，1 = 日历页(左)；只在布局/图层/绘制阶段读取
    val flow = remember { Animatable(if (state.tab == Tab.Calendar) 1f else 0f, Float.VectorConverter) }
    // >=0 表示球拖动中（直接跟手），-1 表示使用 flow 动画值；仅图层/placement/draw 读取
    var dragProgress by remember { mutableFloatStateOf(-1f) }
    // 底栏选中态：拖动/切页动画跨过 0.5 时随视觉页面切换，不必等松手再跳变
    var navTab by remember { mutableStateOf(state.tab) }
    LaunchedEffect(Unit) {
        snapshotFlow {
            val p = if (dragProgress >= 0f) dragProgress else flow.value
            FlowModel.tabForProgress(p)
        }.distinctUntilChanged().collect { navTab = it }
    }

    val density = LocalDensity.current
    val flingThresholdPxPerSec = with(density) { FlowModel.FlingThresholdDpPerSec.dp.toPx() }

    BoxWithConstraints(Modifier.fillMaxSize().background(White)) {
        val widthPx = with(LocalDensity.current) { maxWidth.toPx() }

        fun animateFlowTo(target: Tab) {
            FlowMotion.begin()
            scope.launch {
                try {
                    flow.animateTo(
                        targetValue = if (target == Tab.Calendar) 1f else 0f,
                        animationSpec = tween(Motion.Emphasized, easing = Motion.EaseOutStandard)
                    )
                } finally {
                    FlowMotion.end()
                }
            }
        }

        fun switchTo(target: Tab) {
            if (state.tab == target) return
            state.tab = target
            state.ballExpanded = false
            animateFlowTo(target)
        }

        Column(Modifier.fillMaxSize()) {
            // 双页常驻：项目页在左、日历页在右，以图层平移切换（不改布局/不重组页面）
            Box(Modifier.weight(1f).fillMaxWidth().statusBarsPadding().clipToBounds()) {
                // 页面顺序：日历在左、项目在右；球心 x=width*p 正好是两页接缝
                val showCalendar = state.tab == Tab.Calendar
                Box(
                    Modifier.fillMaxSize()
                        .then(if (!showCalendar) Modifier.clearAndSetSemantics {} else Modifier)
                        .graphicsLayer {
                            val p = if (dragProgress >= 0f) dragProgress else flow.value
                            translationX = -size.width * (1f - p)
                            alpha = if (p <= 0f) 0f else 1f
                        }
                ) { CalendarScreen(state, calendarIx, calendarScroll) }
                Box(
                    Modifier.fillMaxSize()
                        .then(if (showCalendar) Modifier.clearAndSetSemantics {} else Modifier)
                        .graphicsLayer {
                            val p = if (dragProgress >= 0f) dragProgress else flow.value
                            translationX = size.width * p
                            alpha = if (p >= 1f) 0f else 1f
                        }
                ) { ProjectsScreen(state, projectsScroll) }
            }
            Spacer(Modifier.height(57.dp + navInset))
        }

        // 唯一暂存红球：圆心在页面接缝底栏上沿，x 随 flow 进度在左角↔右角移动（中央态露完整上半球）
        // 拖拽悬停到球上与暂存区展开态共用同一放大态与弹簧动画
        val ballScale by animateFloatAsState(
            targetValue = if (state.ballHover || state.ballExpanded) 1.15f else 1f,
            animationSpec = spring(dampingRatio = Motion.SpringDamping, stiffness = Motion.SpringStiffness),
            label = "ballHoverScale"
        )
        if (!state.hideBall) {
            // 视觉球：位置/注视随 flow 进度移动、缩放；只读图层/placement/draw 阶段状态
            TomatoBall(
                gazeX = {
                    val p = if (dragProgress >= 0f) dragProgress else flow.value
                    36f - 72f * p // 项目页看右 +36 → 中央 0 → 日历页看左 -36
                },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset {
                        val p = if (dragProgress >= 0f) dragProgress else flow.value
                        IntOffset(
                            x = (widthPx * p - 80.dp.toPx()).roundToInt(),
                            y = (23.dp - navInset).toPx().roundToInt()
                        )
                    }
                    .size(160.dp)
                    .graphicsLayer {
                        scaleX = ballScale
                        scaleY = ballScale
                    }
            )
            // 静止的触摸锚点：停在球的静止角落，拖动时节点不移动 → 本地坐标 dx 稳定无反馈
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .offset {
                        val centerX = if (state.tab == Tab.Calendar) widthPx else 0f
                        IntOffset(
                            x = (centerX - 80.dp.toPx()).roundToInt(),
                            y = (23.dp - navInset).toPx().roundToInt()
                        )
                    }
                    .size(160.dp)
                    .clip(CircleShape)
                    // 以宽度为 key（不跟随 ballExpanded / tab 重启）；展开态横拖不会取消手势
                    .pointerInput(widthPx) {
                        var dragBegan = false
                        // 展开态开始横拖：暂存区先随收拢动画收回番茄，落页后再从新页番茄角落展开
                        var reopenAfterSettle = false
                        try {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val slop = viewConfiguration.touchSlop
                                val velocityTracker = VelocityTracker()
                                velocityTracker.addPosition(down.uptimeMillis, down.position)
                                var dragging = false
                                var moved = false
                                var startP = 0f
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                    velocityTracker.addPosition(ch.uptimeMillis, ch.position)
                                    if (!ch.pressed) {
                                        if (dragging) {
                                            val upDx = ch.position.x - down.position.x
                                            val finalP = FlowModel.progressForDrag(startP, upDx, widthPx)
                                            val target = FlowModel.resolveTarget(
                                                startProgress = startP,
                                                dxPx = upDx,
                                                widthPx = widthPx,
                                                velocityXpxPerSec = velocityTracker.calculateVelocity().x,
                                                flingThresholdPxPerSec = flingThresholdPxPerSec,
                                            )
                                            val reopen = reopenAfterSettle
                                            reopenAfterSettle = false
                                            dragBegan = false
                                            scope.launch {
                                                try {
                                                    flow.snapTo(finalP)
                                                    dragProgress = -1f
                                                    state.tab = target
                                                    flow.animateTo(
                                                        targetValue = if (target == Tab.Calendar) 1f else 0f,
                                                        animationSpec = tween(Motion.Emphasized, easing = Motion.EaseOutStandard)
                                                    )
                                                } finally {
                                                    FlowMotion.end()
                                                }
                                                // 落页后恢复展开态：面板从目标页番茄球角落重新长出来
                                                if (reopen) state.ballExpanded = true
                                            }
                                        } else if (!moved) {
                                            state.ballExpanded = !state.ballExpanded
                                        }
                                        ch.consume()
                                        break
                                    }
                                    val dx = ch.position.x - down.position.x
                                    if (!dragging) {
                                        if (abs(dx) > slop) {
                                            moved = true
                                            dragging = true
                                            startP = flow.value
                                            dragProgress = startP
                                            dragBegan = true
                                            FlowMotion.begin()
                                            if (state.ballExpanded) {
                                                reopenAfterSettle = true
                                                state.ballExpanded = false
                                            }
                                            scope.launch { flow.stop() }
                                        }
                                    } else {
                                        ch.consume()
                                        dragProgress = FlowModel.progressForDrag(startP, dx, widthPx)
                                    }
                                }
                            }
                        } finally {
                            if (dragBegan) {
                                FlowMotion.end()
                                if (reopenAfterSettle) {
                                    reopenAfterSettle = false
                                    state.ballExpanded = true
                                }
                            }
                        }
                    }
            )
        }
        // 底栏底板 + 文字（在球上层）
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(White)
                .navigationBarsPadding()
        ) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(BorderDefault))
            Row(Modifier.fillMaxWidth().height(56.dp)) {
                NavItem("日历", navTab == Tab.Calendar, Modifier.weight(1f)) { switchTo(Tab.Calendar) }
                NavItem("项目", navTab == Tab.Projects, Modifier.weight(1f)) { switchTo(Tab.Projects) }
            }
        }
    }
}

@Composable
private fun NavItem(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier.clickable(onClick = onClick).padding(top = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            label, style = Tx.NavLabel,
            color = if (selected) Ink else GreyFaint,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier
                .width(18.dp)
                .height(2.dp)
                .background(if (selected) Ink else Color.Transparent, RoundedCornerShape(1.dp))
        )
    }
}

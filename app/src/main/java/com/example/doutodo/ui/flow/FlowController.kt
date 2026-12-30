package com.example.doutodo.ui.flow

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import com.example.doutodo.ui.AppState
import com.example.doutodo.ui.Tab
import com.example.doutodo.ui.motion.FlowMotion
import com.example.doutodo.ui.theme.Motion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/** 球与页面流水的状态阶段（低风险收口：Shell/FLOW 会话单一状态源） */
sealed interface FlowPhase {
    data object Idle : FlowPhase
    data class Dragging(val startProgress: Float, val wasExpanded: Boolean) : FlowPhase
    data class Settling(val target: Tab, val reopenExpanded: Boolean) : FlowPhase
}

/**
 * FLOW/Shell 状态机：
 * - 统一 tab / flow / dragProgress / navTab / ballExpanded（展开态拖动收回重展）/ 动效会话
 * - FlowMotion.begin/end 只在控制器内部成对出现（拖动、落页动画、底栏切页）
 * - 页面平移/球位置仍在图层阶段读取 flowProgress()，不触发逐帧重组
 */
@Stable
class FlowController(
    private val scope: CoroutineScope,
    private val state: AppState,
) {
    private val flow = Animatable(if (state.tab == Tab.Calendar) 1f else 0f, Float.VectorConverter)

    var phase: FlowPhase by mutableStateOf(FlowPhase.Idle)
        private set

    /** >=0 表示球拖动中；-1 表示读取 flow 动画值 */
    var dragProgress by mutableFloatStateOf(-1f)
        private set

    /** 底栏选中态：随 flow/drag 进度跨过 0.5 切换（nav 状态也由同一状态机产出的视觉页决定） */
    var navTab: Tab by mutableStateOf(state.tab)
        private set

    private var session = 0L
    private var settleJob: Job? = null

    init {
        scope.launch {
            snapshotFlow { FlowModel.tabForProgress(progress()) }
                .distinctUntilChanged()
                .collect { navTab = it }
        }
    }

    /** 图层/placement/draw 阶段调用：读取当前页面流进度 [0..1] */
    fun progress(): Float = if (dragProgress >= 0f) dragProgress else flow.value

    fun onBallTap() {
        if (phase is FlowPhase.Dragging) return
        state.ballExpanded = !state.ballExpanded
    }

    fun onNavClick(target: Tab) {
        if (phase is FlowPhase.Dragging) return
        if (state.tab == target) return
        val token = ++session
        // 底栏切页与拖拽手势一致：原本展开则先随收拢动画收回，落页后再展开
        val pendingReopen = (phase as? FlowPhase.Settling)?.reopenExpanded == true
        val reopen = state.ballExpanded || pendingReopen
        state.tab = target
        state.ballExpanded = false
        dragProgress = -1f
        phase = FlowPhase.Settling(target, reopenExpanded = reopen)
        settleJob?.cancel()
        settleJob = scope.launch {
            FlowMotion.begin()
            try {
                flow.animateTo(
                    targetValue = if (target == Tab.Calendar) 1f else 0f,
                    animationSpec = tween(Motion.Emphasized, easing = Motion.EaseOutStandard),
                )
            } finally {
                FlowMotion.end()
            }
            if (session == token) {
                // 落页后恢复展开态：面板从新页番茄球角落重新长出来
                if (reopen) state.ballExpanded = true
                phase = FlowPhase.Idle
                settleJob = null
            }
        }
    }

    /** 球开始横拖：若暂存区展开则先收回，记录待落页后重新展开 */
    fun beginDrag(startProgress: Float) {
        val token = ++session
        // 延续上一段落页后待恢复的展开态（切页动画中直接拖球）
        val wasExpanded = state.ballExpanded || (phase as? FlowPhase.Settling)?.reopenExpanded == true
        val p = startProgress.coerceIn(0f, 1f)
        phase = FlowPhase.Dragging(p, wasExpanded)
        dragProgress = p
        if (wasExpanded) state.ballExpanded = false
        FlowMotion.begin()
        settleJob?.cancel()
        settleJob = null
        scope.launch { flow.stop() }
    }

    fun updateDrag(dxPx: Float, widthPx: Float) {
        val drag = phase as? FlowPhase.Dragging ?: return
        val p = FlowModel.progressForDrag(drag.startProgress, dxPx, widthPx)
        dragProgress = p
        navTab = FlowModel.tabForProgress(p)
    }

    fun endDrag(
        upDxPx: Float,
        widthPx: Float,
        velocityXpxPerSec: Float,
        flingThresholdPxPerSec: Float,
    ) {
        val drag = phase as? FlowPhase.Dragging ?: return
        val finalP = FlowModel.progressForDrag(drag.startProgress, upDxPx, widthPx)
        val target = FlowModel.resolveTarget(
            startProgress = drag.startProgress,
            dxPx = upDxPx,
            widthPx = widthPx,
            velocityXpxPerSec = velocityXpxPerSec,
            flingThresholdPxPerSec = flingThresholdPxPerSec,
        )
        val reopen = drag.wasExpanded
        val token = ++session
        // 拖动阶段的 FlowMotion 由 endDrag 结束；落页动画在协程内重新成对 begin/end
        FlowMotion.end()
        phase = FlowPhase.Settling(target, reopen)
        settleJob?.cancel()
        settleJob = scope.launch {
            FlowMotion.begin()
            try {
                flow.snapTo(finalP)
                dragProgress = -1f
                state.tab = target
                flow.animateTo(
                    targetValue = if (target == Tab.Calendar) 1f else 0f,
                    animationSpec = tween(Motion.Emphasized, easing = Motion.EaseOutStandard),
                )
            } finally {
                FlowMotion.end()
            }
            if (session == token) {
                // 落页后恢复展开态：面板从目标页番茄球角落重新长出来
                if (reopen) state.ballExpanded = true
                phase = FlowPhase.Idle
                settleJob = null
            }
        }
    }

    /** 手势被取消/协程中止：回滚拖动并结束 FlowMotion（落页阶段由 job finally 负责） */
    fun cancelDrag() {
        val drag = phase as? FlowPhase.Dragging ?: return
        dragProgress = -1f
        if (drag.wasExpanded) state.ballExpanded = true
        FlowMotion.end()
        phase = FlowPhase.Idle
    }
}

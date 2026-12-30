package com.example.doutodo

import com.example.doutodo.ui.AppState
import com.example.doutodo.ui.Tab
import com.example.doutodo.ui.flow.FlowController
import com.example.doutodo.ui.flow.FlowPhase
import com.example.doutodo.ui.motion.FlowMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FlowControllerTest {
    private fun withController(block: (FlowController, AppState, CoroutineScope) -> Unit) {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val state = AppState()
            val controller = FlowController(scope, state)
            block(controller, state, scope)
        } finally {
            scope.cancel()
            // 清理可能残留的 FlowMotion 计数（正常路径应为 0）
            while (FlowMotion.active) FlowMotion.end()
        }
    }

    @Test fun dragSession_recordsProgressAndExpandedRollback() = withController { ctrl, state, _ ->
        state.ballExpanded = true
        assertEquals(FlowPhase.Idle, ctrl.phase)

        ctrl.beginDrag(0f)
        assertTrue(ctrl.phase is FlowPhase.Dragging)
        assertFalse("展开态开始拖动先收回暂存区", state.ballExpanded)
        assertTrue(FlowMotion.active)

        ctrl.updateDrag(200f, 400f)
        assertEquals(0.5f, ctrl.dragProgress, 0.0001f)
        assertEquals(Tab.Calendar, ctrl.navTab)

        ctrl.cancelDrag()
        assertEquals(FlowPhase.Idle, ctrl.phase)
        assertTrue("手势取消恢复展开态", state.ballExpanded)
        assertEquals(-1f, ctrl.dragProgress, 0.0001f)
        assertFalse(FlowMotion.active)
    }

    @Test fun navClick_ignoredDuringDrag() = withController { ctrl, state, _ ->
        state.tab = Tab.Projects
        ctrl.beginDrag(0f)
        ctrl.onNavClick(Tab.Calendar)
        assertEquals(Tab.Projects, state.tab)
        assertTrue(ctrl.phase is FlowPhase.Dragging)
        ctrl.cancelDrag()
    }

    @Test fun ballTap_togglesStagingWhenIdle() = withController { ctrl, state, _ ->
        assertFalse(state.ballExpanded)
        ctrl.onBallTap()
        assertTrue(state.ballExpanded)
        ctrl.onBallTap()
        assertFalse(state.ballExpanded)
    }
}

package com.example.doutodo

import com.example.doutodo.ui.Tab
import com.example.doutodo.ui.flow.FlowModel
import org.junit.Assert.assertEquals
import org.junit.Test

class FlowModelTest {
    @Test fun progressForDrag_clampsToPageRange() {
        assertEquals(0.5f, FlowModel.progressForDrag(0f, 200f, 400f), 0.0001f)
        assertEquals(0f, FlowModel.progressForDrag(0f, -100f, 400f), 0.0001f)
        assertEquals(1f, FlowModel.progressForDrag(1f, 100f, 400f), 0.0001f)
    }

    @Test fun resolveTarget_usesHalfThresholdWithoutFling() {
        assertEquals(Tab.Projects, FlowModel.resolveTarget(0f, 150f, 400f, 0f, 1000f))
        assertEquals(Tab.Calendar, FlowModel.resolveTarget(0f, 250f, 400f, 0f, 1000f))
    }

    @Test fun resolveTarget_fastFlingWinsWhenDraggedEnough() {
        // short drag but fast right fling -> Calendar
        assertEquals(Tab.Calendar, FlowModel.resolveTarget(0f, 80f, 400f, 1500f, 1000f))
        // fast left fling -> Projects even if position past half
        assertEquals(Tab.Projects, FlowModel.resolveTarget(0f, 250f, 400f, -1500f, 1000f))
    }

    @Test fun resolveTarget_ignoresFlingBelowMinimumDistance() {
        // 20px < 8% of 400px; threshold decides
        assertEquals(Tab.Projects, FlowModel.resolveTarget(0f, 20f, 400f, 5000f, 1000f))
    }

    @Test fun resolveTarget_edgeClampsDecideByDirection() {
        assertEquals(Tab.Calendar, FlowModel.resolveTarget(1f, 10f, 400f, 0f, 1000f))
        assertEquals(Tab.Projects, FlowModel.resolveTarget(0f, -10f, 400f, 0f, 1000f))
    }

    @Test fun tabForProgress_midpointIsCalendar() {
        assertEquals(Tab.Projects, FlowModel.tabForProgress(0.49f))
        assertEquals(Tab.Calendar, FlowModel.tabForProgress(0.5f))
    }
}

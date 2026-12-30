package com.example.doutodo

import com.example.doutodo.ui.motion.FlowMotion
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FlowMotionTest {
    @Test fun geometryDeferredOnlyDuringPureFlowTranslation() {
        assertFalse(FlowMotion.deferGeometryUpdates)
        FlowMotion.begin()
        assertTrue(FlowMotion.deferGeometryUpdates)
        // 页内布局动画（如暂存面板展开/收起）与 FLOW 同时进行时不能跳过几何更新
        FlowMotion.beginLayout()
        assertFalse(FlowMotion.deferGeometryUpdates)
        FlowMotion.endLayout()
        assertTrue(FlowMotion.deferGeometryUpdates)
        FlowMotion.end()
        assertFalse(FlowMotion.deferGeometryUpdates)
        assertFalse(FlowMotion.active)
    }
}

package com.example.doutodo.ui.motion

/**
 * 双页流转（FLOW）与页面内部布局动画的协调。
 *
 * - FLOW 纯平移（flowDepth > 0）：页面只做图层平移，页内相对布局不变，跳过 onGloballyPositioned 集合更新
 *   （否则全树回调 + 每帧坐标计算/写入导致卡顿）。
 * - 若同时有页内布局动画（如暂存面板展开/收起，layoutDepth > 0），页内相对坐标会真实变化，
 *   此时不能跳过回调，否则动画结束后 bounds 仍是旧布局（拖拽命中失败）。
 */
object FlowMotion {
    private var flowDepth = 0
    private var layoutDepth = 0

    val active: Boolean get() = flowDepth > 0

    /** 仅当处于 FLOW 且没有页内布局动画时才允许跳过几何更新 */
    val deferGeometryUpdates: Boolean get() = flowDepth > 0 && layoutDepth == 0

    @Synchronized fun begin() { flowDepth++ }
    @Synchronized fun end() { flowDepth = (flowDepth - 1).coerceAtLeast(0) }

    @Synchronized fun beginLayout() { layoutDepth++ }
    @Synchronized fun endLayout() { layoutDepth = (layoutDepth - 1).coerceAtLeast(0) }
}

package com.example.doutodo.ui.motion

/**
 * 双页流转（FLOW）期间标记：页面整体只做图层平移，布局相对坐标不变。
 * 期间各页的 onGloballyPositioned 回调直接跳过（否则全树回调 + state 写入导致逐帧重组/卡顿）。
 */
object FlowMotion {
    private var depth = 0
    val active: Boolean get() = depth > 0

    @Synchronized fun begin() { depth++ }
    @Synchronized fun end() { depth = (depth - 1).coerceAtLeast(0) }
}

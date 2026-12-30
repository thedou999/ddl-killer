package com.example.doutodo.ui.flow

import com.example.doutodo.ui.Tab
import kotlin.math.abs

/** FLOW-01 球横拖的纯逻辑（可单测）：进度计算、落页目标判定（距离阈值 + 速度 fling）。 */
object FlowModel {
    /** 快速轻扫切页的速度阈值（dp/s） */
    const val FlingThresholdDpPerSec = 600f

    /** 快速轻扫至少需要拖过的屏宽比例，避免原地抖动误切页 */
    const val FlingMinDistanceFraction = 0.08f

    fun progressForDrag(startProgress: Float, dxPx: Float, widthPx: Float): Float {
        if (widthPx <= 0f) return startProgress.coerceIn(0f, 1f)
        return (startProgress + dxPx / widthPx).coerceIn(0f, 1f)
    }

    fun resolveTarget(
        startProgress: Float,
        dxPx: Float,
        widthPx: Float,
        velocityXpxPerSec: Float,
        flingThresholdPxPerSec: Float,
    ): Tab {
        val finalP = progressForDrag(startProgress, dxPx, widthPx)
        if (finalP <= 0f) return Tab.Projects
        if (finalP >= 1f) return Tab.Calendar
        val enoughDistance = widthPx > 0f && abs(dxPx) >= widthPx * FlingMinDistanceFraction
        if (enoughDistance && velocityXpxPerSec >= flingThresholdPxPerSec) return Tab.Calendar
        if (enoughDistance && velocityXpxPerSec <= -flingThresholdPxPerSec) return Tab.Projects
        return if (finalP >= 0.5f) Tab.Calendar else Tab.Projects
    }

    fun tabForProgress(progress: Float): Tab = if (progress >= 0.5f) Tab.Calendar else Tab.Projects
}

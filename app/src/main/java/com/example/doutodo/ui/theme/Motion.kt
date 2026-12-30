package com.example.doutodo.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

/**
 * 动效 token（对应 docs/motion-spec.md）。
 * 时长单位 ms；曲线为 CubicBezier；弹簧用于拖拽/落位等物理类动效。
 */
object Motion {
    // ---- 时长 ----
    const val Press = 80          // 按压反馈
    const val Quick = 140         // 小元素状态切换（圆点、选中色）
    const val Standard = 220      // 常规过渡（页签滑块、行增删高度）
    const val Emphasized = 280    // 较大容器（sheet 进入）
    const val SheetOpen = 280
    const val SheetClose = 200
    const val ScrimIn = 200
    const val ScrimOut = 160
    const val PlaceSettle = 220   // 拖拽落位回弹（后续）

    // ---- 曲线 ----
    /** 标准进入：快出慢停 */
    val EaseOutStandard: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    /** 标准退出：慢出快收 */
    val EaseInStandard: Easing = CubicBezierEasing(0.4f, 0f, 1f, 1f)
    /** 通用强调曲线（Material Emphasized 的简化） */
    val EaseStandard: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    // ---- 弹簧（拖拽/吸附/落位，后续实现使用） ----
    const val SpringDamping = 0.85f
    const val SpringStiffness = 500f

    /** 系统开启「移除动画 / 动画时长 0」时置 true（MainActivity onResume 读取），装饰性动画直接跳终态，跟手拖动不受影响 */
    @Volatile
    var reduceMotion: Boolean = false

    fun <T> motionTween(durationMillis: Int, easing: Easing = EaseOutStandard): FiniteAnimationSpec<T> =
        if (reduceMotion) snap() else tween(durationMillis, easing = easing)

    fun <T> motionSpring(
        dampingRatio: Float = SpringDamping,
        stiffness: Float = SpringStiffness,
    ): FiniteAnimationSpec<T> =
        if (reduceMotion) snap() else spring(dampingRatio = dampingRatio, stiffness = stiffness)
}

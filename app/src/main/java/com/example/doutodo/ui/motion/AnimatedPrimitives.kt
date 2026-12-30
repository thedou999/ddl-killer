package com.example.doutodo.ui.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.doutodo.ui.theme.Motion
import com.example.doutodo.ui.theme.White

/** 暂存面板尺寸契约（项目页/日历页/块收缩共用） */
object PanelSpec {
    val Width = 112.dp
    val Radius = 20.dp
    val BorderWidth = 3.dp
    val ContentTop = 16.dp
    val ContentH = 8.dp
}

/** 暂存区展开进度 0..1：进度只在测量/布局/绘制阶段通过 lambda 读取，组合阶段不订阅 */
@Composable
fun rememberExpandProgress(expanded: Boolean): Animatable<Float, AnimationVector1D> {
    val progress = remember { Animatable(if (expanded) 1f else 0f, Float.VectorConverter) }
    LaunchedEffect(expanded) {
        val target = if (expanded) 1f else 0f
        if (progress.value == target) return@LaunchedEffect
        FlowMotion.beginLayout()
        try {
            progress.animateTo(
                targetValue = target,
                animationSpec = tween(Motion.Emphasized, easing = Motion.EaseOutStandard)
            )
        } finally {
            FlowMotion.endLayout()
        }
    }
    return progress
}

/** 面板从哪个底角长出来（项目页左下角 / 日历页右下角，对应番茄球所在角落） */
enum class PanelAnchor { BottomStart, BottomEnd }

/**
 * 暂存面板容器：固定按 PanelSpec.Width 测量（内容不随缩放重排），
 * 以番茄球所在底角为原点做等比放大/收拢（矩形从角落长出来），图层阶段读取进度，不触发重组/重新布局。
 */
@Composable
fun AnimatedPanelBox(
    progress: () -> Float,
    background: Color,
    modifier: Modifier = Modifier,
    anchor: PanelAnchor = PanelAnchor.BottomStart,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier
            .graphicsLayer {
                val p = progress().coerceIn(0f, 1f)
                scaleX = p
                scaleY = p
                transformOrigin = if (anchor == PanelAnchor.BottomEnd) {
                    TransformOrigin(1f, 1f)
                } else {
                    TransformOrigin(0f, 1f)
                }
            }
            .background(White)
            .clip(RoundedCornerShape(PanelSpec.Radius))
            .background(background)
            .border(PanelSpec.BorderWidth, com.example.doutodo.ui.theme.BallRed, RoundedCornerShape(PanelSpec.Radius))
    ) {
        Box(
            Modifier
                .requiredWidth(PanelSpec.Width)
                .fillMaxHeight()
                .padding(start = PanelSpec.ContentH, end = PanelSpec.ContentH, top = PanelSpec.ContentTop)
        ) { content() }
    }
}

/**
 * 水平内边距在布局阶段按 lambda 读取（不触发重组）。
 * 与 Modifier.padding(start, end) 的测量语义一致：布局宽度保持父约束宽度，子内容按内边距收缩并放置。
 */
fun Modifier.animatedHorizontalPadding(start: () -> Dp, end: () -> Dp): Modifier = this.layout { measurable, constraints ->
    val s = start().roundToPx().coerceAtLeast(0)
    val e = end().roundToPx().coerceAtLeast(0)
    val maxW = constraints.maxWidth
    val total = (s + e).coerceAtMost(maxW)
    val innerMax = (maxW - total).coerceAtLeast(0)
    val innerMin = (constraints.minWidth - total).coerceAtLeast(0).coerceAtMost(innerMax)
    val placeable = measurable.measure(constraints.copy(minWidth = innerMin, maxWidth = innerMax))
    layout(maxW, placeable.height) {
        placeable.placeRelative(s.coerceAtMost((maxW - placeable.width).coerceAtLeast(0)), 0)
    }
}

/** 对称水平内边距动画版 */
fun Modifier.animatedHorizontalPadding(pad: () -> Dp): Modifier = animatedHorizontalPadding(start = pad, end = pad)

/** 水平内边距动画版（固定值 + 动态端） */
fun Modifier.animatedHorizontalPadding(start: Dp, end: () -> Dp): Modifier = animatedHorizontalPadding(start = { start }, end = end)

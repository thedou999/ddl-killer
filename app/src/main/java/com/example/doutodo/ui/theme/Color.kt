package com.example.doutodo.ui.theme

import androidx.compose.ui.graphics.Color

// Penpot token 落地（切片所需部分）：中性灰阶 / 任务7色 / 球·边框·危险色
val Ink = Color(0xFF111111)          // text.default
val InkSoft = Color(0xFF1F1F1F)
val GreyStrong = Color(0xFF555555)
val GreyMid = Color(0xFF8C8C8C)
val GreyFaint = Color(0xFF9A9A9A)    // text.faint
val GreyLine = Color(0xFFBDBDBD)
val BorderDefault = Color(0xFFECECEC)
val SurfaceSelected = Color(0xFFF1F1F1)   // 日期选中底/滚轮中央带
val SurfaceSubtle = Color(0xFFF5F5F5)
val SurfaceSoft = Color(0xFFFAFAFA)
val ProgressTrack = Color(0xFFEDEDED)
val InkTime = Color(0xFF222222)          // 时间文字
val White = Color(0xFFFFFFFF)

val BallRed = Color(0xFFFF6347)      // color.ball.bg
val StagingTint = Color(0xFFFFEDE8)  // 暂存框底(字面例外)
val StagingDeep = Color(0xFFFFE0DA)
val DangerRed = Color(0xFFE5484D)    // color.action.danger.bg

// 7 标准任务色：红/橙/黄/绿/蓝/紫/粉（colorIdx 0..6）
val TaskRed = Color(0xFFFF8A80)
val TaskOrange = Color(0xFFFFB74D)
val TaskYellow = Color(0xFFFFE082)
val TaskGreen = Color(0xFF81C784)
val TaskBlue = Color(0xFF64B5F6)
val TaskPurple = Color(0xFFBA68C8)
val TaskPink = Color(0xFFF48FB1)

val TaskPalette = listOf(TaskRed, TaskOrange, TaskYellow, TaskGreen, TaskBlue, TaskPurple, TaskPink)

// 项目边框色（每色深一档，红用 #E57373）
val ProjectBorderRed = Color(0xFFE57373)
val ProjectBorderPalette = listOf(
    ProjectBorderRed, TaskOrange, Color(0xFFFFD54F), TaskGreen, TaskBlue, TaskPurple, TaskPink
)

fun taskColor(idx: Int): Color = TaskPalette[idx.coerceIn(0, TaskPalette.lastIndex)]
fun projectBorderColor(idx: Int): Color = ProjectBorderPalette[idx.coerceIn(0, ProjectBorderPalette.lastIndex)]

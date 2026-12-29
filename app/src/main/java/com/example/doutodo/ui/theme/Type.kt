package com.example.doutodo.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// 字阶对齐 Penpot 定稿文本框高度（6/8 小字按用户定案原值，不设下限）
object Tx {
    // 日历块：15m 标题 6/8；30m 标题+时间 6/11；45m 标题 10/14 + 时间 8/11；≥1h 标题 10/14 + 时间 8/11
    val Block15Title = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 6.sp, lineHeight = 8.sp)
    val Block30 = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 6.sp, lineHeight = 11.sp)
    val Block30Time = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 6.sp, lineHeight = 11.sp)
    val Block45Title = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 10.sp, lineHeight = 14.sp)
    val Block45Time = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 8.sp, lineHeight = 11.sp)
    val BlockTitle = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 10.sp, lineHeight = 14.sp)
    val BlockTime = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 8.sp, lineHeight = 11.sp)

    // 项目页
    val TaskTitle = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 10.sp, lineHeight = 19.sp)
    val TaskDuration = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 8.sp, lineHeight = 15.sp)
    val ProjectName = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 20.sp)

    // 顶栏/日期条
    val Month = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 23.sp)
    val DateNum = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp)
    val DateNumSelected = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 19.sp)
    val Weekday = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 15.sp)
    val AxisLabel = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 10.sp, lineHeight = 13.5.sp)
    val NowLabel = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 15.sp)
    val NavLabel = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp)

    // 表单
    val SheetHeading = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 19.sp)
    val TabLabel = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 17.5.sp)
    val TabLabelSelected = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 17.5.sp)
    val FormLabel = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 15.sp)
    val FormField = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 19.sp)
    val FormFieldDone = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 19.sp)
    val ChipLabel = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp)
    val ChipLabelSelected = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp)
    val WheelSelected = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 21.6.sp)
    val WheelUnit = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 21.sp)
    val WheelAdjacent = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 17.5.sp)
    val Colon = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 21.6.sp)
    val DeleteX = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 18.sp, lineHeight = 24.sp)
    val AddCriterion = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 17.5.sp)
    val ButtonLabel = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 19.sp)
    val CancelLabel = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 19.sp)

    // 通用
    val Body = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 19.sp)
    val BodyMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 19.sp)
    val Meta = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp)
    val Caption = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 14.sp)
    val SectionLabel = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 24.sp)
}

val Typography = Typography(
    bodyLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = Tx.Body,
    bodySmall = Tx.Meta,
    labelMedium = Tx.Caption,
    titleMedium = Tx.ProjectName
)

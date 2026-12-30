package com.example.doutodo.data

/** 需要跨进程恢复的 UI 瞬态（仅两个值，存 Room meta 表，不改领域快照结构）。 */
data class UiPrefs(
    val tabIndex: Int = 0, // 0 = 项目，1 = 日历
    val selectedDateEpochDay: Long,
)

package com.example.doutodo.data

/**
 * 可持久化的领域状态快照。
 * UI 的页面/手势瞬态不在这里；这里只包含重启后必须恢复的项目、任务、块、暂存引用与项目页排序。
 */
data class AppSnapshot(
    val projects: List<Project> = emptyList(),
    val tasks: List<TaskItem> = emptyList(),
    val blocks: List<CalBlock> = emptyList(),
    val staged: List<StagedRef> = emptyList(),
    val expandedProjects: List<String> = emptyList(),
    val leftKeys: List<String> = emptyList(),
    val rightKeys: List<String> = emptyList(),
    val taskOrder: List<String> = emptyList(),
)

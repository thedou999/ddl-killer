package com.example.doutodo.data

import java.time.LocalDate

data class Criterion(val id: String, val text: String, val done: Boolean = false)

data class Project(
    val id: String,
    val title: String,
    val colorIdx: Int,
    val criteria: List<Criterion> = emptyList()
)

data class TaskItem(
    val id: String,
    val title: String,
    val minutes: Int,
    val colorIdx: Int,
    val projectId: String? = null
)

/** 日历块：从任务生成后独立存在，改时长/勾选不回写任务与项目 */
data class CalBlock(
    val id: String,
    val taskId: String,
    val title: String,
    val minutes: Int,
    val colorIdx: Int,
    val date: LocalDate,
    val startMin: Int,
    val done: Boolean = false
)

/** 暂存引用：移动语义——被暂存的项从项目页消失，落位生成块后仍留在暂存区，可重复拖出 */
sealed interface StagedRef {
    data class TaskRef(val taskId: String) : StagedRef
    data class ProjectRef(val projectId: String) : StagedRef
}

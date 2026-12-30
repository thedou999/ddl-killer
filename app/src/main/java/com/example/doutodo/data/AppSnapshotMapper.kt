package com.example.doutodo.data

import com.example.doutodo.data.local.BlockEntity
import com.example.doutodo.data.local.ColumnEntryEntity
import com.example.doutodo.data.local.CriterionEntity
import com.example.doutodo.data.local.ExpandedProjectEntity
import com.example.doutodo.data.local.ProjectEntity
import com.example.doutodo.data.local.StagedEntity
import com.example.doutodo.data.local.TaskEntity
import com.example.doutodo.data.local.TaskOrderEntity
import java.time.LocalDate

/** 快照与 Room 实体之间的映射集合；顺序通过 position 列保留。 */
data class AppEntities(
    val projects: List<ProjectEntity>,
    val criteria: List<CriterionEntity>,
    val tasks: List<TaskEntity>,
    val blocks: List<BlockEntity>,
    val staged: List<StagedEntity>,
    val columnEntries: List<ColumnEntryEntity>,
    val taskOrder: List<TaskOrderEntity>,
    val expandedProjects: List<ExpandedProjectEntity>,
)

fun AppSnapshot.toEntities(): AppEntities {
    val criteriaRows = projects.flatMapIndexed { pIndex, p ->
        p.criteria.mapIndexed { cIndex, c ->
            CriterionEntity(p.id, c.id, c.text, c.done, cIndex)
        }
    }
    val columnRows = leftKeys.mapIndexed { i, key -> ColumnEntryEntity("left", key, i) } +
        rightKeys.mapIndexed { i, key -> ColumnEntryEntity("right", key, i) }
    val stagedRows = staged.mapIndexed { i, ref ->
        when (ref) {
            is StagedRef.TaskRef -> StagedEntity("task", ref.taskId, i)
            is StagedRef.ProjectRef -> StagedEntity("project", ref.projectId, i)
        }
    }
    return AppEntities(
        projects = projects.mapIndexed { i, p -> ProjectEntity(p.id, p.title, p.colorIdx, i) },
        criteria = criteriaRows,
        tasks = tasks.mapIndexed { i, t -> TaskEntity(t.id, t.title, t.minutes, t.colorIdx, t.projectId, i) },
        blocks = blocks.mapIndexed { i, b ->
            BlockEntity(b.id, b.taskId, b.title, b.minutes, b.colorIdx, b.date.toEpochDay(), b.startMin, b.done, i)
        },
        staged = stagedRows,
        columnEntries = columnRows,
        taskOrder = taskOrder.mapIndexed { i, id -> TaskOrderEntity(id, i) },
        expandedProjects = expandedProjects.mapIndexed { i, id -> ExpandedProjectEntity(id, i) },
    )
}

fun AppEntities.toSnapshot(): AppSnapshot {
    val criteriaByProject = criteria.sortedBy { it.position }.groupBy { it.projectId }
    val projects = projects.sortedBy { it.position }.map { p ->
        Project(
            id = p.id,
            title = p.title,
            colorIdx = p.colorIdx,
            criteria = criteriaByProject[p.id].orEmpty().map { Criterion(it.id, it.text, it.done) },
        )
    }
    val tasks = tasks.sortedBy { it.position }.map {
        TaskItem(it.id, it.title, it.minutes, it.colorIdx, it.projectId)
    }
    val blocks = blocks.sortedBy { it.position }.map {
        CalBlock(
            id = it.id,
            taskId = it.taskId,
            title = it.title,
            minutes = it.minutes,
            colorIdx = it.colorIdx,
            date = LocalDate.ofEpochDay(it.dateEpochDay),
            startMin = it.startMin,
            done = it.done,
        )
    }
    val staged = staged.sortedBy { it.position }.map {
        when (it.type) {
            "project" -> StagedRef.ProjectRef(it.refId)
            else -> StagedRef.TaskRef(it.refId)
        }
    }
    val left = columnEntries.filter { it.side == "left" }.sortedBy { it.position }.map { it.entryKey }
    val right = columnEntries.filter { it.side == "right" }.sortedBy { it.position }.map { it.entryKey }
    return AppSnapshot(
        projects = projects,
        tasks = tasks,
        blocks = blocks,
        staged = staged,
        expandedProjects = expandedProjects.sortedBy { it.position }.map { it.projectId },
        leftKeys = left,
        rightKeys = right,
        taskOrder = taskOrder.sortedBy { it.position }.map { it.taskId },
    )
}

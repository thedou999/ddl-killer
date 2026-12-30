package com.example.doutodo.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val colorIdx: Int,
    val position: Int,
)

@Entity(tableName = "criteria", primaryKeys = ["projectId", "id"])
data class CriterionEntity(
    val projectId: String,
    val id: String,
    val text: String,
    val done: Boolean,
    val position: Int,
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val minutes: Int,
    val colorIdx: Int,
    val projectId: String?,
    val position: Int,
)

@Entity(tableName = "blocks")
data class BlockEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val title: String,
    val minutes: Int,
    val colorIdx: Int,
    val dateEpochDay: Long,
    val startMin: Int,
    val done: Boolean,
    val position: Int,
)

@Entity(tableName = "staged", primaryKeys = ["type", "refId"])
data class StagedEntity(
    val type: String,
    val refId: String,
    val position: Int,
)

@Entity(tableName = "column_entries", primaryKeys = ["side", "entryKey"])
data class ColumnEntryEntity(
    val side: String,
    val entryKey: String,
    val position: Int,
)

@Entity(tableName = "task_order")
data class TaskOrderEntity(
    @PrimaryKey val taskId: String,
    val position: Int,
)

@Entity(tableName = "expanded_projects")
data class ExpandedProjectEntity(
    @PrimaryKey val projectId: String,
    val position: Int,
)

@Entity(tableName = "meta")
data class MetaEntity(
    @PrimaryKey val key: String,
    val value: String,
)

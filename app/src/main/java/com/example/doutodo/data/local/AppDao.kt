package com.example.doutodo.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface AppDao {
    @Query("SELECT * FROM projects ORDER BY position") suspend fun projects(): List<ProjectEntity>
    @Query("SELECT * FROM criteria ORDER BY projectId, position") suspend fun criteria(): List<CriterionEntity>
    @Query("SELECT * FROM tasks ORDER BY position") suspend fun tasks(): List<TaskEntity>
    @Query("SELECT * FROM blocks ORDER BY position") suspend fun blocks(): List<BlockEntity>
    @Query("SELECT * FROM staged ORDER BY position") suspend fun staged(): List<StagedEntity>
    @Query("SELECT * FROM column_entries ORDER BY side, position") suspend fun columnEntries(): List<ColumnEntryEntity>
    @Query("SELECT * FROM task_order ORDER BY position") suspend fun taskOrder(): List<TaskOrderEntity>
    @Query("SELECT * FROM expanded_projects ORDER BY position") suspend fun expandedProjects(): List<ExpandedProjectEntity>
    @Query("SELECT value FROM meta WHERE `key` = :key") suspend fun meta(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putProjects(rows: List<ProjectEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putCriteria(rows: List<CriterionEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putTasks(rows: List<TaskEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putBlocks(rows: List<BlockEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putStaged(rows: List<StagedEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putColumnEntries(rows: List<ColumnEntryEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putTaskOrder(rows: List<TaskOrderEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putExpandedProjects(rows: List<ExpandedProjectEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putMeta(row: MetaEntity)

    @Query("DELETE FROM projects") suspend fun clearProjects()
    @Query("DELETE FROM criteria") suspend fun clearCriteria()
    @Query("DELETE FROM tasks") suspend fun clearTasks()
    @Query("DELETE FROM blocks") suspend fun clearBlocks()
    @Query("DELETE FROM staged") suspend fun clearStaged()
    @Query("DELETE FROM column_entries") suspend fun clearColumnEntries()
    @Query("DELETE FROM task_order") suspend fun clearTaskOrder()
    @Query("DELETE FROM expanded_projects") suspend fun clearExpandedProjects()
}

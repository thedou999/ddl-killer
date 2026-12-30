package com.example.doutodo.data

import androidx.room.withTransaction
import com.example.doutodo.data.local.AppDatabase
import com.example.doutodo.data.local.MetaEntity
import java.time.LocalDate

/**
 * 垂直切片阶段的快照仓储：每次提交在一个 Room 事务里整包替换领域表。
 * 数据量很小、类型少，避免为实时拖拽维护一套增删改增量；规模扩大后再改为按实体增量写入。
 */
class AppRepository(private val db: AppDatabase) {
    private val dao = db.appDao()

    /** 未初始化过返回 null；初始化过即使内容为空也返回空快照，不重复塞示例数据。 */
    suspend fun load(): AppSnapshot? {
        if (dao.meta(KEY_SEEDED) != "1") return null
        val entities = AppEntities(
            projects = dao.projects(),
            criteria = dao.criteria(),
            tasks = dao.tasks(),
            blocks = dao.blocks(),
            staged = dao.staged(),
            columnEntries = dao.columnEntries(),
            taskOrder = dao.taskOrder(),
            expandedProjects = dao.expandedProjects(),
        )
        return entities.toSnapshot()
    }

    suspend fun save(snapshot: AppSnapshot) {
        val rows = snapshot.toEntities()
        db.withTransaction {
            dao.clearCriteria()
            dao.clearProjects()
            dao.clearTasks()
            dao.clearBlocks()
            dao.clearStaged()
            dao.clearColumnEntries()
            dao.clearTaskOrder()
            dao.clearExpandedProjects()
            if (rows.projects.isNotEmpty()) dao.putProjects(rows.projects)
            if (rows.criteria.isNotEmpty()) dao.putCriteria(rows.criteria)
            if (rows.tasks.isNotEmpty()) dao.putTasks(rows.tasks)
            if (rows.blocks.isNotEmpty()) dao.putBlocks(rows.blocks)
            if (rows.staged.isNotEmpty()) dao.putStaged(rows.staged)
            if (rows.columnEntries.isNotEmpty()) dao.putColumnEntries(rows.columnEntries)
            if (rows.taskOrder.isNotEmpty()) dao.putTaskOrder(rows.taskOrder)
            if (rows.expandedProjects.isNotEmpty()) dao.putExpandedProjects(rows.expandedProjects)
            dao.putMeta(MetaEntity(KEY_SEEDED, "1"))
        }
    }

    suspend fun loadUiPrefs(): UiPrefs = UiPrefs(
        tabIndex = dao.meta(KEY_TAB)?.toIntOrNull()?.coerceIn(0, 1) ?: 0,
        selectedDateEpochDay = dao.meta(KEY_SELECTED_DATE)?.toLongOrNull() ?: LocalDate.now().toEpochDay(),
    )

    suspend fun saveUiPrefs(prefs: UiPrefs) {
        dao.putMeta(MetaEntity(KEY_TAB, prefs.tabIndex.coerceIn(0, 1).toString()))
        dao.putMeta(MetaEntity(KEY_SELECTED_DATE, prefs.selectedDateEpochDay.toString()))
    }

    companion object {
        private const val KEY_SEEDED = "seeded"
        private const val KEY_TAB = "ui.tab"
        private const val KEY_SELECTED_DATE = "ui.selectedDate"
    }
}

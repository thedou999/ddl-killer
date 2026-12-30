package com.example.doutodo

import com.example.doutodo.data.StagedRef
import com.example.doutodo.data.TaskItem
import com.example.doutodo.ui.AppState
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppStateTest {
    private fun stateWithProject(): AppState {
        val s = AppState()
        s.addProject("P", 0, emptyList())
        val pid = s.projects.first().id
        s.addTask("A", 30, 0, pid)
        s.addTask("B", 45, 1, pid)
        s.addTask("C", 60, 2, null)
        return s
    }

    @Test fun visibleTasksOfProject_followsTaskOrderAndExcludesStaged() {
        val s = stateWithProject()
        val pid = s.projects.first().id
        val a = s.tasks.first { it.title == "A" }
        val b = s.tasks.first { it.title == "B" }
        // reorder B before A
        s.taskOrder.clear()
        s.taskOrder.addAll(listOf(b.id, a.id))
        assertEquals(listOf(b.id, a.id), s.visibleTasksOfProject(pid).map { it.id })

        s.stageTask(a.id)
        assertEquals(listOf(b.id), s.visibleTasksOfProject(pid).map { it.id })
        assertTrue(s.isTaskStaged(a.id))

        s.unstage(StagedRef.TaskRef(a.id))
        assertEquals(listOf(b.id, a.id), s.visibleTasksOfProject(pid).map { it.id })
    }

    @Test fun stagingProject_hidesProjectAndItsTasksFromProjectPage() {
        val s = stateWithProject()
        val pid = s.projects.first().id
        s.stageProject(pid)
        assertTrue(s.isProjectStaged(pid))
        assertTrue(s.visibleProjects().isEmpty())
        assertTrue(s.visibleTasksOfProject(pid).isEmpty())
        // tasks still available to stage/drag
        assertEquals(2, s.stagedTasks().size)
        // duplicate staging ignored
        s.stageProject(pid)
        assertEquals(1, s.staged.size)
    }

    @Test fun standaloneTasks_excludeStaged() {
        val s = stateWithProject()
        val c = s.tasks.first { it.title == "C" }
        assertEquals(listOf(c.id), s.standaloneTasks().map { it.id })
        s.stageTask(c.id)
        assertTrue(s.standaloneTasks().isEmpty())
        assertEquals(listOf(c.id), s.stagedTasks().map { it.id })
    }

    @Test fun placeBlock_createsIndependentCopyAndKeepsStagedTask() {
        val s = stateWithProject()
        val pid = s.projects.first().id
        val a = s.tasks.first { it.title == "A" }
        s.stageTask(a.id)
        val date = LocalDate.of(2026, 12, 29)
        s.placeBlock(a.id, date, 10 * 60 + 7)

        assertEquals(1, s.blocks.size)
        val block = s.blocks.first()
        assertEquals(10 * 60 + 7, block.startMin)
        assertEquals(30, block.minutes)
        assertEquals(a.title, block.title)
        assertEquals(a.colorIdx, block.colorIdx)
        assertEquals(date, block.date)
        // source task remains staged and can be placed again
        assertTrue(s.isTaskStaged(a.id))
        s.placeBlock(a.id, date, 11 * 60)
        assertEquals(2, s.blocksOn(date).size)
        // editing block does not write back to task
        s.blocks[0] = block.copy(minutes = 90, title = "changed", done = true)
        val task = s.taskById(a.id)!!
        assertEquals(30, task.minutes)
        assertEquals("A", task.title)
        assertFalse(s.blocksOn(date).first().title == task.title)
        // ensure pid referenced (unused warning guard)
        assertTrue(s.projectById(pid) != null)
    }

    @Test fun updateTask_coercesMinimum15Minutes() {
        val s = stateWithProject()
        val a = s.tasks.first { it.title == "A" }
        s.updateTask(a.id, "A2", 5, 3, null)
        val updated = s.taskById(a.id)!!
        assertEquals(TaskItem(a.id, "A2", 15, 3, null), updated)
    }

    @Test fun placeBlock_neverOverlapsEvenWhenRequestedInsideShortGap() {
        val s = stateWithProject()
        val c = s.tasks.first { it.title == "C" } // 60 min
        val date = LocalDate.of(2026, 12, 29)
        // occupy 10:00-10:30 and 11:00-12:00 (leave a 30-minute gap)
        s.placeBlock(c.id, date, 600)
        s.placeBlock(c.id, date, 660)
        // second block is 60 min so 11:00-12:00; request 45-min task at 10:30 (gap is only 30 min)
        val b = s.tasks.first { it.title == "B" } // 45 min
        s.placeBlock(b.id, date, 630)
        val blocks = s.blocksOn(date).sortedBy { it.startMin }
        assertEquals(listOf(600, 660, 720), blocks.map { it.startMin })
        for (i in blocks.indices) for (j in i + 1 until blocks.size) {
            val a = blocks[i]; val x = blocks[j]
            assertFalse(a.startMin < x.startMin + x.minutes && a.startMin + a.minutes > x.startMin)
        }
    }
}

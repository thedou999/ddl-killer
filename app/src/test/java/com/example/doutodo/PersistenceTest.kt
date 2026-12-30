package com.example.doutodo

import com.example.doutodo.data.AppSnapshot
import com.example.doutodo.data.StagedRef
import com.example.doutodo.data.toEntities
import com.example.doutodo.data.toSnapshot
import com.example.doutodo.ui.AppState
import com.example.doutodo.ui.fakeState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PersistenceTest {
    @Test fun snapshot_restore_preservesDomainData() {
        val source = fakeState()
        source.stageTask("t-mail")
        source.stageProject("p-move")
        val snap = source.snapshot()

        val restored = AppState()
        restored.restore(snap)

        assertEquals(snap, restored.snapshot())
    }

    @Test fun entities_roundtrip_preservesAllFieldsAndOrder() {
        val source = fakeState()
        source.stageTask("t-mail")
        source.stageProject("p-move")
        source.toggleCriterion("p-personal", "c2")
        val snap = source.snapshot()

        val roundTripped = snap.toEntities().toSnapshot()

        assertEquals(snap, roundTripped)
        assertEquals(2, roundTripped.staged.size)
        assertEquals(StagedRef.TaskRef("t-mail"), roundTripped.staged.first())
        assertEquals(StagedRef.ProjectRef("p-move"), roundTripped.staged.last())
        assertEquals(listOf("proj:p-zhou", "task:t-mail", "proj:p-move", "task:t-fit", "task:t-desk"), roundTripped.leftKeys)
        assertEquals(6, roundTripped.blocks.size)
        assertEquals(snap.expandedProjects, roundTripped.expandedProjects)
        assertEquals(snap.taskOrder, roundTripped.taskOrder)
    }

    @Test fun commit_emitsCurrentSnapshot() {
        var last: AppSnapshot? = null
        var count = 0
        val s = AppState(onCommit = { last = it; count++ })
        s.addTask("T", 30, 1, null)
        assertNull(last)
        s.commit()
        assertEquals(1, count)
        assertEquals(listOf("T"), last!!.tasks.map { it.title })
    }

    @Test fun restore_doesNotTriggerCommit() {
        var count = 0
        val s = AppState(onCommit = { count++ })
        s.restore(fakeState().snapshot())
        assertEquals(0, count)
    }
}

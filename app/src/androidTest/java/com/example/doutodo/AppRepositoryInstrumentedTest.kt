package com.example.doutodo

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.doutodo.data.AppRepository
import com.example.doutodo.data.AppSnapshot
import com.example.doutodo.data.UiPrefs
import com.example.doutodo.data.local.AppDatabase
import com.example.doutodo.ui.fakeState
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class AppRepositoryInstrumentedTest {
    private lateinit var db: AppDatabase
    private lateinit var repository: AppRepository

    @Before fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        repository = AppRepository(db)
    }

    @After fun tearDown() {
        db.close()
    }

    @Test fun saveThenLoad_roundTripsDomainSnapshot() = runBlocking {
        assertNull(repository.load())
        val source = fakeState()
        source.stageTask("t-mail")
        source.stageProject("p-move")
        val snapshot = source.snapshot()
        repository.save(snapshot)
        assertEquals(snapshot, repository.load())
    }

    @Test fun savedEmptyDatabase_isNotReseeded() = runBlocking {
        repository.save(AppSnapshot())
        assertEquals(AppSnapshot(), repository.load())
    }

    @Test fun uiPrefs_roundTripAndDefaults() = runBlocking {
        val defaults = repository.loadUiPrefs()
        assertEquals(0, defaults.tabIndex)
        val prefs = UiPrefs(tabIndex = 1, selectedDateEpochDay = LocalDate.of(2027, 1, 15).toEpochDay())
        repository.saveUiPrefs(prefs)
        assertEquals(prefs, repository.loadUiPrefs())
        // saving domain snapshot must not overwrite UI prefs
        repository.save(AppSnapshot())
        assertEquals(prefs, repository.loadUiPrefs())
    }
}

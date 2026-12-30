package com.example.doutodo.ui

import android.app.Application
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.doutodo.data.AppRepository
import com.example.doutodo.data.AppSnapshot
import com.example.doutodo.data.UiPrefs
import com.example.doutodo.data.local.AppDatabase
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

/**
 * App 级 ViewModel：
 * - 初始化时从 Room 读取快照；首次启动写入示例数据，之后即使数据被清空也不再重新塞入。
 * - AppState 保持原有可观察列表接口不变；每次 commit() 通过 conflated Channel 异步保存最新快照。
 * - 配置变更（旋转等）复用同一个 ViewModel，不重新读取数据库；进程重建后从 Room 恢复。
 */
class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AppRepository(AppDatabase.get(application))
    private val saveChannel = Channel<AppSnapshot>(Channel.CONFLATED)
    private val writeMutex = Mutex()

    val state = AppState(onCommit = { snapshot -> saveChannel.trySend(snapshot) })
    var ready by mutableStateOf(false)
        private set
    private val prefsReady = CompletableDeferred<Unit>()

    init {
        // tab / selectedDate 的持久化与领域快照分开存 meta 表；加载完成前不写，避免覆盖旧值
        viewModelScope.launch {
            prefsReady.await()
            snapshotFlow {
                UiPrefs(
                    tabIndex = if (state.tab == Tab.Calendar) 1 else 0,
                    selectedDateEpochDay = state.selectedDate.toEpochDay(),
                )
            }.collectLatest { prefs ->
                writeMutex.withLock {
                    runCatching { repository.saveUiPrefs(prefs) }
                        .onFailure { Log.e(TAG, "save ui prefs failed", it) }
                }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            for (snapshot in saveChannel) {
                writeMutex.withLock {
                    runCatching { repository.save(snapshot) }
                        .onFailure { Log.e(TAG, "save snapshot failed", it) }
                }
            }
        }
        viewModelScope.launch {
            try {
                val loaded = withContext(Dispatchers.IO) {
                    writeMutex.withLock { repository.load() }
                }
                val snapshot = if (loaded != null) {
                    loaded
                } else {
                    val seed = fakeState().snapshot()
                    withContext(Dispatchers.IO) {
                        writeMutex.withLock { repository.save(seed) }
                    }
                    seed
                }
                val prefs = withContext(Dispatchers.IO) {
                    writeMutex.withLock { repository.loadUiPrefs() }
                }
                state.restore(snapshot)
                state.tab = if (prefs.tabIndex == 1) Tab.Calendar else Tab.Projects
                state.selectedDate = LocalDate.ofEpochDay(prefs.selectedDateEpochDay)
                ready = true
                prefsReady.complete(Unit)
            } catch (t: Throwable) {
                Log.e(TAG, "load snapshot failed; falling back to in-memory seed", t)
                state.restore(fakeState().snapshot())
                ready = true
                prefsReady.complete(Unit)
            }
        }
    }

    /**
     * Activity 进入后台时同步刷一次最新状态（微小数据量，Room 事务很快），
     * 避免刚操作完就进程被杀时异步 channel 尚未来得及落盘。
     */
    fun flushNow() {
        if (!ready) return
        val snapshot = state.snapshot()
        val prefs = UiPrefs(
            tabIndex = if (state.tab == Tab.Calendar) 1 else 0,
            selectedDateEpochDay = state.selectedDate.toEpochDay(),
        )
        runBlocking(Dispatchers.IO) {
            writeMutex.withLock {
                runCatching {
                    repository.save(snapshot)
                    repository.saveUiPrefs(prefs)
                }.onFailure { Log.e(TAG, "flush snapshot failed", it) }
            }
        }
    }

    private companion object {
        const val TAG = "AppViewModel"
    }
}

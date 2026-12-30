package com.example.doutodo.ui

import android.app.Application
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.doutodo.data.AppRepository
import com.example.doutodo.data.AppSnapshot
import com.example.doutodo.data.local.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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

    init {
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
                state.restore(snapshot)
                ready = true
            } catch (t: Throwable) {
                Log.e(TAG, "load snapshot failed; falling back to in-memory seed", t)
                state.restore(fakeState().snapshot())
                ready = true
            }
        }
    }

    private companion object {
        const val TAG = "AppViewModel"
    }
}

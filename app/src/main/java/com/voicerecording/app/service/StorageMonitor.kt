package com.voicerecording.app.service

import android.content.Context
import android.os.Environment
import android.os.StatFs
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class StorageState(
    val availableBytes: Long,
    val isSufficient: Boolean
)

@Singleton
class StorageMonitor @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val _storageState = MutableStateFlow(StorageState(0L, true))
    val storageState: StateFlow<StorageState> = _storageState.asStateFlow()
    
    companion object {
        private const val STORAGE_THRESHOLD_BYTES = 100L * 1024 * 1024 // 100MB
    }
    
    fun getAvailableSpace(): Long {
        val path = context.filesDir
        val stat = StatFs(path.path)
        return stat.availableBlocksLong * stat.blockSizeLong
    }
    
    fun isStorageSufficient(): Boolean {
        val available = getAvailableSpace()
        return available >= STORAGE_THRESHOLD_BYTES
    }
    
    fun updateStorageState() {
        val available = getAvailableSpace()
        _storageState.value = StorageState(
            availableBytes = available,
            isSufficient = available >= STORAGE_THRESHOLD_BYTES
        )
    }
}

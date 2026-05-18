package com.example.privacygalleryscanner.data.datastore

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class ScanStateRepository(
    private val scanStateDataStore: ScanStateDataStore,
) {
    val lastMediaIdFlow: Flow<Long> = scanStateDataStore.lastMediaId

    suspend fun getLastMediaId(): Long {
        return scanStateDataStore.lastMediaId.first()
    }

    suspend fun setLastMediaId(mediaId: Long) {
        scanStateDataStore.setLastMediaId(mediaId)
    }
}

package com.aegis.mobile.feature.appscanner.data

import com.aegis.mobile.feature.appscanner.model.AppInventorySnapshot

interface AppInventoryRepository {
    suspend fun loadVisibleApplications(): AppInventorySnapshot
}

package com.aegis.mobile.feature.appscanner.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.aegis.mobile.feature.appscanner.model.AppInventorySnapshot

class PackageManagerAppInventoryRepository(
    context: Context
) : AppInventoryRepository {
    private val collector = AppInventoryCollector(context.applicationContext.packageManager)

    override suspend fun loadVisibleApplications(): AppInventorySnapshot =
        withContext(Dispatchers.IO) {
            collector.collectVisibleApplications()
        }
}

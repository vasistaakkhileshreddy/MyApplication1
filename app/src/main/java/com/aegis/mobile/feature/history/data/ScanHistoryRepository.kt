package com.aegis.mobile.feature.history.data

import com.aegis.mobile.feature.riskengine.model.RiskReport
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class ScanHistoryRepository(private val dao: ScanHistoryDao) {

    val allScans: Flow<List<ScanHistoryEntity>> = dao.getAllScans()

    suspend fun getScanById(id: Long): ScanHistoryEntity? {
        return dao.getScanById(id)
    }

    suspend fun saveScan(
        report: RiskReport,
        deviceModel: String,
        androidVersion: String
    ): Long {
        val now = LocalDateTime.now()
        val formattedDate = now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
        val entity = ScanHistoryEntity(
            timestampMillis = System.currentTimeMillis(),
            formattedDateTime = formattedDate,
            score = report.score,
            rating = report.rating.name,
            coveragePercentage = report.coveragePercentage,
            scoringRulesVersion = SCORING_RULES_VERSION,
            deviceModel = deviceModel,
            androidVersion = androidVersion,
            deductionsJson = ScanHistoryEntity.serializeDeductions(report.deductions),
            unassessedChecksJson = ScanHistoryEntity.serializeUnassessed(report.unassessedChecks)
        )
        return dao.insertScan(entity)
    }

    suspend fun deleteScan(id: Long) {
        dao.deleteScan(id)
    }

    suspend fun deleteAllScans() {
        dao.deleteAllScans()
    }

    companion object {
        const val SCORING_RULES_VERSION = "1.0.0"
    }
}

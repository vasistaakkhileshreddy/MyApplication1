package com.aegis.mobile.feature.history

import com.aegis.mobile.feature.history.data.ScanHistoryDao
import com.aegis.mobile.feature.history.data.ScanHistoryEntity
import com.aegis.mobile.feature.history.data.ScanHistoryRepository
import com.aegis.mobile.feature.riskengine.model.DeductionSeverity
import com.aegis.mobile.feature.riskengine.model.RiskDeduction
import com.aegis.mobile.feature.riskengine.model.RiskRating
import com.aegis.mobile.feature.riskengine.model.RiskReport
import com.aegis.mobile.feature.riskengine.model.UnassessedCheck
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SecurityHistoryTests {

    private lateinit var fakeDao: FakeScanHistoryDao
    private lateinit var repository: ScanHistoryRepository

    @Before
    fun setUp() {
        fakeDao = FakeScanHistoryDao()
        repository = ScanHistoryRepository(fakeDao)
    }

    @Test
    fun testSerializationAndDeserialization() {
        val deductions = listOf(
            RiskDeduction(
                title = "No screen lock",
                reason = "Screen lock disabled",
                recommendation = "Set PIN",
                pointsDeducted = 25,
                severity = DeductionSeverity.HIGH,
                isHeuristic = false
            ),
            RiskDeduction(
                title = "Root indicators",
                reason = "su binary present",
                recommendation = "Check ROM",
                pointsDeducted = 12,
                severity = DeductionSeverity.HIGH,
                isHeuristic = true
            )
        )

        val unassessed = listOf(
            UnassessedCheck("Wi-Fi Security", "Permission denied")
        )

        val deductionsJson = ScanHistoryEntity.serializeDeductions(deductions)
        val unassessedJson = ScanHistoryEntity.serializeUnassessed(unassessed)

        val entity = ScanHistoryEntity(
            id = 1,
            timestampMillis = System.currentTimeMillis(),
            formattedDateTime = "2026-03-31 10:00",
            score = 63,
            rating = RiskRating.MEDIUM.name,
            coveragePercentage = 85,
            scoringRulesVersion = "1.0.0",
            deviceModel = "Pixel 8",
            androidVersion = "15",
            deductionsJson = deductionsJson,
            unassessedChecksJson = unassessedJson
        )

        val deserializedDeductions = entity.getDeductionsList()
        val deserializedUnassessed = entity.getUnassessedChecksList()

        assertEquals(2, deserializedDeductions.size)
        assertEquals("No screen lock", deserializedDeductions[0].title)
        assertEquals(25, deserializedDeductions[0].pointsDeducted)
        assertFalse(deserializedDeductions[0].isHeuristic)

        assertEquals("Root indicators", deserializedDeductions[1].title)
        assertTrue(deserializedDeductions[1].isHeuristic)

        assertEquals(1, deserializedUnassessed.size)
        assertEquals("Wi-Fi Security", deserializedUnassessed[0].checkName)
    }

    @Test
    fun testSaveScanStoresRulesVersionAndDeviceDetails() = runBlocking {
        val report = RiskReport(
            score = 80,
            rating = RiskRating.LOW,
            coveragePercentage = 100,
            assessedWeight = 110,
            totalWeight = 110,
            deductions = emptyList(),
            unassessedChecks = emptyList()
        )

        val id = repository.saveScan(report, deviceModel = "Pixel 9", androidVersion = "15")
        assertTrue(id > 0)

        val savedScan = repository.getScanById(id)
        assertNotNull(savedScan)
        assertEquals(80, savedScan!!.score)
        assertEquals("LOW", savedScan.rating)
        assertEquals("1.0.0", savedScan.scoringRulesVersion)
        assertEquals("Pixel 9", savedScan.deviceModel)
        assertEquals("15", savedScan.androidVersion)
    }

    @Test
    fun testReadingScansReturnsNewestFirst() = runBlocking {
        fakeDao.insertScan(
            ScanHistoryEntity(
                timestampMillis = 1000L,
                formattedDateTime = "2026-03-31 09:00",
                score = 90,
                rating = "LOW",
                coveragePercentage = 100,
                scoringRulesVersion = "1.0.0",
                deviceModel = "Pixel 8",
                androidVersion = "15",
                deductionsJson = "",
                unassessedChecksJson = ""
            )
        )

        fakeDao.insertScan(
            ScanHistoryEntity(
                timestampMillis = 2000L,
                formattedDateTime = "2026-03-31 10:00",
                score = 50,
                rating = "MEDIUM",
                coveragePercentage = 90,
                scoringRulesVersion = "1.0.0",
                deviceModel = "Pixel 8",
                androidVersion = "15",
                deductionsJson = "",
                unassessedChecksJson = ""
            )
        )

        val allScans = repository.allScans.first()
        assertEquals(2, allScans.size)
        // Newest timestamp (2000L) should be first
        assertEquals(2000L, allScans[0].timestampMillis)
        assertEquals(1000L, allScans[1].timestampMillis)
    }

    @Test
    fun testDeleteSingleScan() = runBlocking {
        val id1 = repository.saveScan(
            RiskReport(score = 90, rating = RiskRating.LOW, coveragePercentage = 100, assessedWeight = 110, deductions = emptyList(), unassessedChecks = emptyList()),
            "Pixel 8",
            "15"
        )
        val id2 = repository.saveScan(
            RiskReport(score = 70, rating = RiskRating.MEDIUM, coveragePercentage = 100, assessedWeight = 110, deductions = emptyList(), unassessedChecks = emptyList()),
            "Pixel 8",
            "15"
        )

        repository.deleteScan(id1)

        val remainingScans = repository.allScans.first()
        assertEquals(1, remainingScans.size)
        assertEquals(id2, remainingScans[0].id)
        assertNull(repository.getScanById(id1))
    }

    @Test
    fun testDeleteAllScans() = runBlocking {
        repository.saveScan(
            RiskReport(score = 90, rating = RiskRating.LOW, coveragePercentage = 100, assessedWeight = 110, deductions = emptyList(), unassessedChecks = emptyList()),
            "Pixel 8",
            "15"
        )
        repository.saveScan(
            RiskReport(score = 70, rating = RiskRating.MEDIUM, coveragePercentage = 100, assessedWeight = 110, deductions = emptyList(), unassessedChecks = emptyList()),
            "Pixel 8",
            "15"
        )

        repository.deleteAllScans()

        val remainingScans = repository.allScans.first()
        assertTrue(remainingScans.isEmpty())
    }

    private fun assertFalse(value: Boolean) {
        org.junit.Assert.assertFalse(value)
    }
}

private class FakeScanHistoryDao : ScanHistoryDao {
    private val scans = mutableListOf<ScanHistoryEntity>()
    private val _scansFlow = MutableStateFlow<List<ScanHistoryEntity>>(emptyList())
    private var nextId = 1L

    private fun notifyFlow() {
        _scansFlow.value = scans.sortedByDescending { it.timestampMillis }
    }

    override fun getAllScans(): Flow<List<ScanHistoryEntity>> = _scansFlow

    override suspend fun getScanById(id: Long): ScanHistoryEntity? {
        return scans.firstOrNull { it.id == id }
    }

    override suspend fun insertScan(scan: ScanHistoryEntity): Long {
        val id = if (scan.id == 0L) nextId++ else scan.id
        val newScan = scan.copy(id = id)
        scans.removeAll { it.id == id }
        scans.add(newScan)
        notifyFlow()
        return id
    }

    override suspend fun deleteScan(id: Long) {
        scans.removeAll { it.id == id }
        notifyFlow()
    }

    override suspend fun deleteAllScans() {
        scans.clear()
        notifyFlow()
    }
}

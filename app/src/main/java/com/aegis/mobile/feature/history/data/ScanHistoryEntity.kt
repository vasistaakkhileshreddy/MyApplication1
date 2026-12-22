package com.aegis.mobile.feature.history.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.aegis.mobile.feature.riskengine.model.DeductionSeverity
import com.aegis.mobile.feature.riskengine.model.RiskDeduction
import com.aegis.mobile.feature.riskengine.model.UnassessedCheck

@Entity(tableName = "scan_history")
data class ScanHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val timestampMillis: Long,
    val formattedDateTime: String,
    val score: Int?, // null if insufficient data
    val rating: String, // LOW, MEDIUM, HIGH, INSUFFICIENT_DATA
    val coveragePercentage: Int,
    val scoringRulesVersion: String, // e.g. "1.0.0"
    val deviceModel: String,
    val androidVersion: String,
    val deductionsJson: String,
    val unassessedChecksJson: String
) {
    fun getDeductionsList(): List<RiskDeduction> {
        if (deductionsJson.isBlank() || deductionsJson == "[]") return emptyList()
        val list = mutableListOf<RiskDeduction>()
        try {
            val objects = extractJsonObjects(deductionsJson)
            for (obj in objects) {
                val title = extractJsonString(obj, "title")
                val reason = extractJsonString(obj, "reason")
                val recommendation = extractJsonString(obj, "recommendation")
                val pointsDeducted = extractJsonInt(obj, "pointsDeducted")
                val severityStr = extractJsonString(obj, "severity")
                val isHeuristic = extractJsonBoolean(obj, "isHeuristic")

                val severity = try {
                    DeductionSeverity.valueOf(severityStr)
                } catch (_: Exception) {
                    DeductionSeverity.MEDIUM
                }

                list.add(
                    RiskDeduction(
                        title = title,
                        reason = reason,
                        recommendation = recommendation,
                        pointsDeducted = pointsDeducted,
                        severity = severity,
                        isHeuristic = isHeuristic
                    )
                )
            }
        } catch (_: Exception) { }
        return list
    }

    fun getUnassessedChecksList(): List<UnassessedCheck> {
        if (unassessedChecksJson.isBlank() || unassessedChecksJson == "[]") return emptyList()
        val list = mutableListOf<UnassessedCheck>()
        try {
            val objects = extractJsonObjects(unassessedChecksJson)
            for (obj in objects) {
                val checkName = extractJsonString(obj, "checkName")
                val reason = extractJsonString(obj, "reason")
                list.add(UnassessedCheck(checkName = checkName, reason = reason))
            }
        } catch (_: Exception) { }
        return list
    }

    companion object {
        fun serializeDeductions(deductions: List<RiskDeduction>): String {
            if (deductions.isEmpty()) return "[]"
            val sb = StringBuilder("[")
            deductions.forEachIndexed { index, d ->
                if (index > 0) sb.append(",")
                sb.append("{")
                sb.append("\"title\":\"").append(escapeJson(d.title)).append("\",")
                sb.append("\"reason\":\"").append(escapeJson(d.reason)).append("\",")
                sb.append("\"recommendation\":\"").append(escapeJson(d.recommendation)).append("\",")
                sb.append("\"pointsDeducted\":").append(d.pointsDeducted).append(",")
                sb.append("\"severity\":\"").append(d.severity.name).append("\",")
                sb.append("\"isHeuristic\":").append(d.isHeuristic)
                sb.append("}")
            }
            sb.append("]")
            return sb.toString()
        }

        fun serializeUnassessed(checks: List<UnassessedCheck>): String {
            if (checks.isEmpty()) return "[]"
            val sb = StringBuilder("[")
            checks.forEachIndexed { index, c ->
                if (index > 0) sb.append(",")
                sb.append("{")
                sb.append("\"checkName\":\"").append(escapeJson(c.checkName)).append("\",")
                sb.append("\"reason\":\"").append(escapeJson(c.reason)).append("\"")
                sb.append("}")
            }
            sb.append("]")
            return sb.toString()
        }

        private fun escapeJson(str: String): String {
            return str.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t")
        }

        private fun extractJsonObjects(jsonStr: String): List<String> {
            val result = mutableListOf<String>()
            var depth = 0
            var start = -1
            var inQuotes = false
            var escape = false

            for (i in jsonStr.indices) {
                val c = jsonStr[i]
                if (escape) {
                    escape = false
                    continue
                }
                if (c == '\\') {
                    escape = true
                    continue
                }
                if (c == '"') {
                    inQuotes = !inQuotes
                    continue
                }
                if (!inQuotes) {
                    if (c == '{') {
                        if (depth == 0) start = i
                        depth++
                    } else if (c == '}') {
                        depth--
                        if (depth == 0 && start != -1) {
                            result.add(jsonStr.substring(start, i + 1))
                            start = -1
                        }
                    }
                }
            }
            return result
        }

        private fun extractJsonString(objJson: String, key: String): String {
            val pattern = "\"${key}\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"".toRegex()
            val match = pattern.find(objJson) ?: return ""
            val raw = match.groupValues[1]
            return raw.replace("\\\"", "\"")
                .replace("\\\\", "\\")
                .replace("\\n", "\n")
                .replace("\\r", "\r")
                .replace("\\t", "\t")
        }

        private fun extractJsonInt(objJson: String, key: String): Int {
            val pattern = "\"${key}\"\\s*:\\s*(-?\\d+)".toRegex()
            val match = pattern.find(objJson) ?: return 0
            return match.groupValues[1].toIntOrNull() ?: 0
        }

        private fun extractJsonBoolean(objJson: String, key: String): Boolean {
            val pattern = "\"${key}\"\\s*:\\s*(true|false)".toRegex()
            val match = pattern.find(objJson) ?: return false
            return match.groupValues[1].toBoolean()
        }
    }
}

package com.aegis.mobile.feature.apkfilescanner.model

import com.aegis.mobile.feature.appscanner.model.AppPermission

data class FileInspectionReport(
    val fileName: String,
    val fileSize: Long,
    val reportedType: String,
    val sha256: String,
    val flags: List<String>,
    val detectedHeaderType: String
)

data class ApkAnalysisReport(
    val packageName: String,
    val versionName: String?,
    val versionCode: Long,
    val targetSdkVersion: Int?,
    val requestedPermissions: List<AppPermission>,
    val signingCertSha256: String,
    val installedComparisonStatus: String
)

data class FileAnalysisResult(
    val fileReport: FileInspectionReport,
    val apkReport: ApkAnalysisReport?
)

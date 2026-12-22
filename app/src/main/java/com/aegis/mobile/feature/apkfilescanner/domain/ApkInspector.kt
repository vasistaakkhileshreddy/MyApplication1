package com.aegis.mobile.feature.apkfilescanner.domain

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.aegis.mobile.feature.apkfilescanner.model.ApkAnalysisReport
import com.aegis.mobile.feature.appscanner.domain.PermissionRiskAnalyzer
import com.aegis.mobile.feature.appscanner.model.AppPermission
import com.aegis.mobile.feature.appscanner.model.PermissionCategory
import com.aegis.mobile.feature.appscanner.model.PermissionProtection
import com.aegis.mobile.feature.appscanner.model.PermissionStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

class ApkInspector(
    private val context: Context
) {
    private val packageManager = context.packageManager

    suspend fun inspectApk(uri: Uri): ApkAnalysisReport? = withContext(Dispatchers.IO) {
        var tempFile: File? = null
        try {
            tempFile = File.createTempFile("aegis_apk_", ".apk", context.cacheDir)
            context.contentResolver.openInputStream(uri)?.use { input ->
                tempFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null

            val flags = PackageManager.GET_PERMISSIONS or if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                @Suppress("DEPRECATION")
                PackageManager.GET_SIGNATURES
            }

            val pkgInfo = packageManager.getPackageArchiveInfo(tempFile.absolutePath, flags)
                ?: return@withContext null

            // Fix applicationInfo sourceDir so package manager can load resources if needed
            pkgInfo.applicationInfo?.sourceDir = tempFile.absolutePath
            pkgInfo.applicationInfo?.publicSourceDir = tempFile.absolutePath

            val packageName = pkgInfo.packageName ?: "unknown.package"
            val versionName = pkgInfo.versionName
            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.versionCode.toLong()
            }
            val targetSdk = pkgInfo.applicationInfo?.targetSdkVersion?.takeIf { it > 0 }

            val requestedPermissions = extractPermissions(pkgInfo)
            val certSha256 = extractSigningCertSha256(pkgInfo)

            val comparisonStatus = compareWithInstalled(packageName, versionCode, certSha256)

            ApkAnalysisReport(
                packageName = packageName,
                versionName = versionName,
                versionCode = versionCode,
                targetSdkVersion = targetSdk,
                requestedPermissions = requestedPermissions,
                signingCertSha256 = certSha256,
                installedComparisonStatus = comparisonStatus
            )
        } catch (_: Exception) {
            null
        } finally {
            runCatching { tempFile?.delete() }
        }
    }

    private fun extractPermissions(pkgInfo: PackageInfo): List<AppPermission> {
        val requested = pkgInfo.requestedPermissions ?: return emptyList()
        val flags = pkgInfo.requestedPermissionsFlags

        return requested.mapIndexed { index, permName ->
            val granted = flags?.getOrNull(index)?.let {
                it and PackageInfo.REQUESTED_PERMISSION_GRANTED != 0
            } ?: false

            AppPermission(
                name = permName,
                protection = PermissionProtection.RUNTIME,
                status = if (granted) PermissionStatus.GRANTED else PermissionStatus.DENIED,
                runtimeConsentStatus = if (granted) PermissionStatus.GRANTED else PermissionStatus.DENIED,
                sensitiveCategory = sensitiveCategory(permName)
            )
        }
    }

    private fun extractSigningCertSha256(pkgInfo: PackageInfo): String {
        return try {
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.signingInfo?.apkContentsSigners ?: pkgInfo.signingInfo?.signingCertificateHistory
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.signatures
            }

            if (signatures.isNullOrEmpty()) return "Unavailable"

            val certBytes = signatures[0].toByteArray()
            val md = MessageDigest.getInstance("SHA-256")
            md.digest(certBytes).joinToString("") { "%02x".format(it) }.lowercase()
        } catch (_: Exception) {
            "Unavailable"
        }
    }

    private fun compareWithInstalled(apkPackageName: String, apkVersionCode: Long, apkCertSha256: String): String {
        return try {
            val installedFlags = PackageManager.GET_PERMISSIONS or if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                @Suppress("DEPRECATION")
                PackageManager.GET_SIGNATURES
            }

            val installedInfo = packageManager.getPackageInfo(apkPackageName, installedFlags)
            val installedVersionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                installedInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                installedInfo.versionCode.toLong()
            }

            val installedCertSha256 = extractSigningCertSha256(installedInfo)

            val versionMatch = when {
                apkVersionCode > installedVersionCode -> "APK version is newer than installed version"
                apkVersionCode < installedVersionCode -> "APK version is older than installed version (Downgrade risk)"
                else -> "APK version matches installed version"
            }

            val certMatch = if (apkCertSha256 != "Unavailable" && installedCertSha256 != "Unavailable") {
                if (apkCertSha256 == installedCertSha256) "Signing certificate matches installed app" else "Signing certificate DIFFERS from installed app (Mismatch risk)"
            } else {
                "Signing certificate comparison unavailable"
            }

            "$versionMatch; $certMatch"
        } catch (_: PackageManager.NameNotFoundException) {
            "Cannot compare (Package not installed on device)"
        } catch (_: Exception) {
            "Cannot compare"
        }
    }

    private fun sensitiveCategory(permissionName: String): PermissionCategory? {
        return when (permissionName) {
            "android.permission.ACCESS_COARSE_LOCATION",
            "android.permission.ACCESS_FINE_LOCATION",
            "android.permission.ACCESS_BACKGROUND_LOCATION" -> PermissionCategory.LOCATION

            "android.permission.CAMERA" -> PermissionCategory.CAMERA
            "android.permission.RECORD_AUDIO" -> PermissionCategory.MICROPHONE

            "android.permission.READ_CONTACTS",
            "android.permission.WRITE_CONTACTS",
            "android.permission.GET_ACCOUNTS" -> PermissionCategory.CONTACTS

            "android.permission.READ_PHONE_STATE",
            "android.permission.READ_PHONE_NUMBERS",
            "android.permission.CALL_PHONE",
            "android.permission.READ_CALL_LOG",
            "android.permission.WRITE_CALL_LOG",
            "android.permission.SEND_SMS",
            "android.permission.RECEIVE_SMS",
            "android.permission.READ_SMS" -> PermissionCategory.CALLS_AND_MESSAGES

            "android.permission.READ_CALENDAR",
            "android.permission.WRITE_CALENDAR" -> PermissionCategory.CALENDAR

            "android.permission.BODY_SENSORS",
            "android.permission.ACTIVITY_RECOGNITION" -> PermissionCategory.SENSORS

            "android.permission.READ_MEDIA_IMAGES",
            "android.permission.READ_MEDIA_VIDEO",
            "android.permission.READ_MEDIA_AUDIO",
            "android.permission.READ_EXTERNAL_STORAGE",
            "android.permission.WRITE_EXTERNAL_STORAGE" -> PermissionCategory.MEDIA_AND_FILES

            "android.permission.POST_NOTIFICATIONS" -> PermissionCategory.NOTIFICATIONS
            else -> null
        }
    }
}

package com.aegis.mobile.feature.appscanner.data

import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.PermissionInfo
import android.os.Build
import com.aegis.mobile.feature.appscanner.domain.PermissionRiskAnalyzer
import com.aegis.mobile.feature.appscanner.model.AppInventorySnapshot
import com.aegis.mobile.feature.appscanner.model.AppPermission
import com.aegis.mobile.feature.appscanner.model.InstalledApp
import com.aegis.mobile.feature.appscanner.model.PermissionCategory
import com.aegis.mobile.feature.appscanner.model.PermissionProtection
import com.aegis.mobile.feature.appscanner.model.PermissionStatus

class AppInventoryCollector(
    private val packageManager: PackageManager,
    private val riskAnalyzer: PermissionRiskAnalyzer = PermissionRiskAnalyzer()
) {
    fun collectVisibleApplications(): AppInventorySnapshot {
        val permissionProtectionCache = mutableMapOf<String, PermissionProtection>()
        val applications = installedApplicationInfo()
            .mapNotNull { applicationInfo ->
                collectApplication(applicationInfo, permissionProtectionCache)
            }
            .sortedBy { it.applicationName.lowercase() }

        return AppInventorySnapshot(
            applications = applications,
            deviceApiLevel = Build.VERSION.SDK_INT,
            collectedAtMillis = System.currentTimeMillis()
        )
    }

    private fun installedApplicationInfo(): List<ApplicationInfo> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getInstalledApplications(
                PackageManager.ApplicationInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.getInstalledApplications(0)
        }
    }

    private fun collectApplication(
        applicationInfo: ApplicationInfo,
        permissionProtectionCache: MutableMap<String, PermissionProtection>
    ): InstalledApp? {
        return try {
            val packageInfo = packageInfo(applicationInfo.packageName)
            val permissions = collectPermissions(packageInfo, permissionProtectionCache)
            val label = applicationInfo.loadLabel(packageManager).toString()
                .ifBlank { applicationInfo.packageName }
            val icon = runCatching { applicationInfo.loadIcon(packageManager) }.getOrNull()
            val systemFlags = ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP
            val isSystem = applicationInfo.flags and systemFlags != 0
            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                packageInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                packageInfo.versionCode.toLong()
            }

            InstalledApp(
                applicationName = label,
                packageName = applicationInfo.packageName,
                versionName = packageInfo.versionName,
                versionCode = versionCode,
                targetSdkVersion = applicationInfo.targetSdkVersion.takeIf { it > 0 },
                firstInstallTime = packageInfo.firstInstallTime.takeIf { it > 0L },
                lastUpdateTime = packageInfo.lastUpdateTime.takeIf { it > 0L },
                isSystemApplication = isSystem,
                icon = icon,
                requestedPermissions = permissions,
                riskFindings = riskAnalyzer.analyze(
                    targetSdkVersion = applicationInfo.targetSdkVersion.takeIf { it > 0 },
                    deviceApiLevel = Build.VERSION.SDK_INT,
                    permissions = permissions
                )
            )
        } catch (_: PackageManager.NameNotFoundException) {
            // The app may have been removed between the inventory and detail queries.
            null
        } catch (_: SecurityException) {
            // Package visibility can change or deny details for an individual package.
            null
        }
    }

    private fun packageInfo(packageName: String): PackageInfo {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getPackageInfo(
                packageName,
                PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
        }
    }

    private fun collectPermissions(
        packageInfo: PackageInfo,
        permissionProtectionCache: MutableMap<String, PermissionProtection>
    ): List<AppPermission> {
        val requested = packageInfo.requestedPermissions ?: return emptyList()
        val flags = packageInfo.requestedPermissionsFlags

        return requested.mapIndexed { index, permissionName ->
            val granted = flags?.getOrNull(index)?.let { permissionFlags ->
                permissionFlags and PackageInfo.REQUESTED_PERMISSION_GRANTED != 0
            }
            val protection = permissionProtectionCache.getOrPut(permissionName) {
                findPermissionProtection(permissionName)
            }
            val status = when {
                protection == PermissionProtection.SPECIAL -> PermissionStatus.NOT_ASSESSABLE
                granted == null -> PermissionStatus.NOT_ASSESSABLE
                granted -> PermissionStatus.GRANTED
                else -> PermissionStatus.DENIED
            }
            val runtimeConsentStatus = when (protection) {
                PermissionProtection.RUNTIME -> status
                PermissionProtection.NORMAL,
                PermissionProtection.SIGNATURE -> PermissionStatus.NOT_APPLICABLE
                PermissionProtection.SPECIAL,
                PermissionProtection.UNKNOWN -> PermissionStatus.NOT_ASSESSABLE
            }

            AppPermission(
                name = permissionName,
                protection = protection,
                status = status,
                runtimeConsentStatus = runtimeConsentStatus,
                sensitiveCategory = sensitiveCategory(permissionName)
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun findPermissionProtection(permissionName: String): PermissionProtection {
        if (permissionName in SPECIAL_ACCESS_PERMISSIONS) return PermissionProtection.SPECIAL

        return try {
            val permissionInfo = packageManager.getPermissionInfo(permissionName, 0)
            val baseProtection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                permissionInfo.getProtection()
            } else {
                @Suppress("DEPRECATION")
                permissionInfo.protectionLevel and PermissionInfo.PROTECTION_MASK_BASE
            }
            when (baseProtection) {
                PermissionInfo.PROTECTION_DANGEROUS -> PermissionProtection.RUNTIME
                PermissionInfo.PROTECTION_NORMAL -> PermissionProtection.NORMAL
                PermissionInfo.PROTECTION_SIGNATURE,
                PermissionInfo.PROTECTION_SIGNATURE_OR_SYSTEM -> PermissionProtection.SIGNATURE
                else -> PermissionProtection.UNKNOWN
            }
        } catch (_: PackageManager.NameNotFoundException) {
            PermissionProtection.UNKNOWN
        } catch (_: SecurityException) {
            PermissionProtection.UNKNOWN
        }
    }

    private companion object {
        val SPECIAL_ACCESS_PERMISSIONS = setOf(
            "android.permission.SYSTEM_ALERT_WINDOW",
            "android.permission.WRITE_SETTINGS",
            "android.permission.MANAGE_EXTERNAL_STORAGE",
            "android.permission.REQUEST_INSTALL_PACKAGES",
            "android.permission.PACKAGE_USAGE_STATS",
            "android.permission.SCHEDULE_EXACT_ALARM",
            "android.permission.ACCESS_NOTIFICATION_POLICY"
        )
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
            "android.permission.ADD_VOICEMAIL",
            "android.permission.USE_SIP",
            "android.permission.PROCESS_OUTGOING_CALLS",
            "android.permission.SEND_SMS",
            "android.permission.RECEIVE_SMS",
            "android.permission.READ_SMS",
            "android.permission.RECEIVE_MMS",
            "android.permission.RECEIVE_WAP_PUSH" -> PermissionCategory.CALLS_AND_MESSAGES

            "android.permission.READ_CALENDAR",
            "android.permission.WRITE_CALENDAR" -> PermissionCategory.CALENDAR

            "android.permission.BODY_SENSORS",
            "android.permission.BODY_SENSORS_BACKGROUND",
            "android.permission.ACTIVITY_RECOGNITION" -> PermissionCategory.SENSORS

            "android.permission.READ_MEDIA_IMAGES",
            "android.permission.READ_MEDIA_VIDEO",
            "android.permission.READ_MEDIA_AUDIO",
            "android.permission.READ_EXTERNAL_STORAGE",
            "android.permission.WRITE_EXTERNAL_STORAGE",
            "android.permission.MANAGE_EXTERNAL_STORAGE" -> PermissionCategory.MEDIA_AND_FILES

            "android.permission.BLUETOOTH_SCAN",
            "android.permission.BLUETOOTH_CONNECT",
            "android.permission.BLUETOOTH_ADVERTISE",
            "android.permission.NEARBY_WIFI_DEVICES",
            "android.permission.UWB_RANGING" -> PermissionCategory.NEARBY_DEVICES

            "android.permission.POST_NOTIFICATIONS" -> PermissionCategory.NOTIFICATIONS
            else -> null
        }
    }
}

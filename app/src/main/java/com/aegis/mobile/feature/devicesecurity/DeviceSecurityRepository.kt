package com.aegis.mobile.feature.devicesecurity

import android.app.KeyguardManager
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.os.Build
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class AndroidDeviceSecurityRepository(context: Context) : DeviceSecurityRepository {
    private val appContext = context.applicationContext

    override suspend fun collectDeviceSecurity(): DeviceSecurity = withContext(Dispatchers.IO) {
        DeviceSecurity(
            manufacturer = Build.MANUFACTURER.orEmpty().ifBlank { "Unavailable" },
            model = Build.MODEL.orEmpty().ifBlank { "Unavailable" },
            androidVersion = Build.VERSION.RELEASE.orEmpty().ifBlank { "Unavailable" },
            apiLevel = Build.VERSION.SDK_INT,
            securityPatch = collectSecurityPatch(),
            secureScreenLock = collectScreenLock(),
            usbDebugging = collectUsbDebugging(),
            encryption = collectEncryption(),
            rootIndicators = collectRootIndicators(),
            collectedAtMillis = System.currentTimeMillis()
        )
    }

    private fun collectSecurityPatch(): DeviceFinding {
        val patch = Build.VERSION.SECURITY_PATCH.orEmpty()
        return if (patch.isBlank()) {
            DeviceFinding(
                value = "Unavailable",
                status = FindingStatus.UNAVAILABLE,
                detail = "Android did not provide a security patch level."
            )
        } else {
            DeviceFinding(
                value = patch,
                status = FindingStatus.UNKNOWN,
                detail = "Patch level reported by Android. AEGIS does not determine whether a newer update is available."
            )
        }
    }

    private fun collectScreenLock(): DeviceFinding {
        return try {
            val keyguard = appContext.getSystemService(KeyguardManager::class.java)
                ?: return unavailable("Android did not provide KeyguardManager.")
            if (keyguard.isDeviceSecure) {
                DeviceFinding(
                    value = "Secure lock configured",
                    status = FindingStatus.SECURE,
                    detail = "Android reports a PIN, pattern, or password screen lock."
                )
            } else {
                DeviceFinding(
                    value = "No secure lock detected",
                    status = FindingStatus.WARNING,
                    detail = "Android reports no PIN, pattern, or password screen lock."
                )
            }
        } catch (_: SecurityException) {
            unavailable("Android did not allow this status to be read.")
        } catch (_: RuntimeException) {
            unavailable("The lock status could not be read on this device.")
        }
    }

    private fun collectUsbDebugging(): DeviceFinding {
        return try {
            val value = Settings.Global.getInt(
                appContext.contentResolver,
                Settings.Global.ADB_ENABLED,
                0
            )
            if (value == 1) {
                DeviceFinding(
                    value = "Enabled",
                    status = FindingStatus.WARNING,
                    detail = "Android returned an enabled value for USB debugging."
                )
            } else {
                DeviceFinding(
                    value = "Disabled",
                    status = FindingStatus.SECURE,
                    detail = "Android reports USB debugging is disabled."
                )
            }
        } catch (_: SecurityException) {
            unavailable("Android does not expose this setting to AEGIS.")
        } catch (_: RuntimeException) {
            unavailable("The setting could not be read on this device.")
        }
    }

    private fun collectEncryption(): DeviceFinding {
        return try {
            val manager = appContext.getSystemService(DevicePolicyManager::class.java)
                ?: return unavailable("Android did not provide DevicePolicyManager.")
            when (manager.storageEncryptionStatus) {
                DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE,
                DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE_PER_USER ->
                    DeviceFinding(
                        value = "Active",
                        status = FindingStatus.SECURE,
                        detail = "Android reports storage encryption active. This does not assess every storage or backup path."
                    )

                DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE_DEFAULT_KEY ->
                    DeviceFinding(
                        value = "Active with default key",
                        status = FindingStatus.WARNING,
                        detail = "Android reports encryption active with a default key; additional protection may be needed."
                    )

                DevicePolicyManager.ENCRYPTION_STATUS_INACTIVE ->
                    DeviceFinding(
                        value = "Inactive",
                        status = FindingStatus.WARNING,
                        detail = "Android reports storage encryption inactive."
                    )

                DevicePolicyManager.ENCRYPTION_STATUS_UNSUPPORTED ->
                    unavailable("Android reports this encryption status as unsupported.")

                else -> DeviceFinding(
                    value = "Unknown",
                    status = FindingStatus.UNKNOWN,
                    detail = "Android returned an unrecognized encryption status."
                )
            }
        } catch (_: SecurityException) {
            unavailable("Android does not expose encryption status to this app.")
        } catch (_: RuntimeException) {
            unavailable("The encryption status could not be read on this device.")
        }
    }

    private fun collectRootIndicators(): DeviceFinding {
        val indicators = buildList {
            if (Build.TAGS?.contains("test-keys", ignoreCase = true) == true) {
                add("test-keys build tag")
            }
            listOf(
                "/system/bin/su",
                "/system/xbin/su",
                "/sbin/su",
                "/system/app/Superuser.apk",
                "/system/bin/.ext/.su",
                "/data/local/xbin/su",
                "/data/local/bin/su",
                "/data/local/su"
            ).forEach { path ->
                if (File(path).exists()) add(path)
            }
        }

        return if (indicators.isEmpty()) {
            DeviceFinding(
                value = "No common indicators found",
                status = FindingStatus.UNKNOWN,
                detail = "These limited checks cannot prove that a device is not rooted; root tools can hide indicators."
            )
        } else {
            DeviceFinding(
                value = "Potential indicators found",
                status = FindingStatus.WARNING,
                detail = "Found: ${indicators.joinToString()}. This is not proof that the device is rooted."
            )
        }
    }

    private fun unavailable(detail: String) = DeviceFinding(
        value = "Unavailable",
        status = FindingStatus.UNAVAILABLE,
        detail = detail
    )
}

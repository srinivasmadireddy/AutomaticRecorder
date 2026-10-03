package com.autorecorder.app.helper

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.autorecorder.app.BuildConfig
import com.autorecorder.app.model.CallSource
import com.autorecorder.app.util.AppLog

data class HelperPingResult(
    val installed: Boolean,
    val versionCode: Int,
    val versionSupported: Boolean
)

object AudioHelperClient {

    fun helperPackage(): String = BuildConfig.HELPER_APP_PACKAGE

    fun mainPackage(): String = BuildConfig.MAIN_APP_PACKAGE

    fun isMainAppInstalled(context: Context): Boolean =
        isPackageInstalled(context, mainPackage())

    fun isHelperInstalled(context: Context): Boolean =
        isPackageInstalled(context, helperPackage())

    fun isHelperReady(context: Context): Boolean {
        val ping = pingHelper(context)
        return ping.installed && ping.versionSupported
    }

    fun pingHelper(context: Context): HelperPingResult {
        if (!isHelperInstalled(context)) {
            return HelperPingResult(installed = false, versionCode = 0, versionSupported = false)
        }
        val versionCode = packageVersionCode(context, helperPackage())
        val supported = versionCode >= BuildConfig.HELPER_MIN_VERSION_CODE
        if (supported) {
            runCatching { sendToControlService(context, AudioHelperContract.ACTION_PING, Intent()) }
                .onFailure { AppLog.w("AudioHelper", "Ping send failed: ${it.message}") }
        }
        return HelperPingResult(installed = true, versionCode = versionCode, versionSupported = supported)
    }

    fun startVoipRecording(
        context: Context,
        sessionId: String,
        source: CallSource,
        callerName: String?,
        phoneNumber: String?,
        startedAtMillis: Long
    ): Boolean {
        val intent = Intent().apply {
            putExtra(AudioHelperContract.EXTRA_SESSION_ID, sessionId)
            putExtra(AudioHelperContract.EXTRA_SOURCE, source.name)
            putExtra(AudioHelperContract.EXTRA_CALLER_NAME, callerName)
            putExtra(AudioHelperContract.EXTRA_PHONE_NUMBER, phoneNumber)
            putExtra(AudioHelperContract.EXTRA_STARTED_AT_MILLIS, startedAtMillis)
        }
        return runCatching {
            sendToControlService(context, AudioHelperContract.ACTION_START_VOIP, intent)
            true
        }.getOrElse {
            AppLog.e("AudioHelper", "startVoipRecording failed", it)
            false
        }
    }

    fun stopVoipRecording(context: Context, sessionId: String) {
        val intent = Intent().apply {
            putExtra(AudioHelperContract.EXTRA_SESSION_ID, sessionId)
        }
        runCatching {
            sendToControlService(context, AudioHelperContract.ACTION_STOP_VOIP, intent)
        }.onFailure { AppLog.e("AudioHelper", "stopVoipRecording failed", it) }
    }

    private fun sendToControlService(context: Context, action: String, extras: Intent) {
        val launch = Intent(action).apply {
            component = ComponentName(helperPackage(), AudioHelperContract.CONTROL_SERVICE_CLASS)
            extras.extras?.let { putExtras(it) }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(launch)
        } else {
            context.startService(launch)
        }
    }

    private fun isPackageInstalled(context: Context, packageName: String): Boolean =
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getApplicationInfo(
                    packageName,
                    PackageManager.ApplicationInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getApplicationInfo(packageName, 0)
            }
            true
        }.getOrDefault(false)

    private fun packageVersionCode(context: Context, packageName: String): Int =
        runCatching {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, 0)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode.toInt()
            else @Suppress("DEPRECATION") info.versionCode
        }.getOrDefault(0)
}

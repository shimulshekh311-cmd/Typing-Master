package com.example.data.repository

import android.content.Context
import android.os.Build
import android.util.Log
import com.example.data.model.AppUpdateInfo

class AppUpdateRepository(private val context: Context) {

    fun getCurrentVersion(): Pair<Long, String> {
        return try {
            val pInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    android.content.pm.PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pInfo.versionCode.toLong()
            }
            val versionName = pInfo.versionName ?: "1.0"
            versionCode to versionName
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching package info: ${e.message}")
            1L to "1.0"
        }
    }

    suspend fun fetchUpdateInfo(): AppUpdateInfo {
        val (currentCode, currentName) = getCurrentVersion()
        return AppUpdateInfo(
            currentVersionCode = currentCode,
            currentVersionName = currentName,
            latestVersionCode = currentCode,
            latestVersionName = currentName,
            updateUrl = "",
            releaseNotes = "অ্যাপটি লেটেস্ট সংস্করণে আপ-টু-ডেট আছে।",
            isForceUpdate = false,
            isUpdateAvailable = false
        )
    }

    companion object {
        private const val TAG = "AppUpdateRepo"
    }
}

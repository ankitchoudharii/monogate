package com.monogate.app.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppRepository(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager
    private val iconCache = LruCache<String, ImageBitmap>(160)

    suspend fun getInstalledApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }

        val homePackages = queryLauncherActivities(homeIntent)
            .mapNotNull { it.activityInfo?.packageName }
            .toSet()

        val resolveInfos = queryLauncherActivities(launcherIntent)
        val seenPackages = HashSet<String>()
        val apps = ArrayList<InstalledApp>(resolveInfos.size)

        for (info in resolveInfos) {
            val activityInfo = info.activityInfo ?: continue
            val pkg = activityInfo.packageName ?: continue
            if (pkg == context.packageName || pkg in homePackages || !seenPackages.add(pkg)) {
                continue
            }

            val appInfo = activityInfo.applicationInfo
            val label = runCatching { info.loadLabel(packageManager).toString().trim() }
                .getOrNull()
                ?.takeIf { it.isNotEmpty() }
                ?: pkg

            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0

            apps.add(
                InstalledApp(
                    packageName = pkg,
                    label = label,
                    isSystemApp = isSystem
                )
            )
        }

        apps.sortWith(compareBy<InstalledApp> { it.label.lowercase() }.thenBy { it.packageName })
        apps
    }

    suspend fun getAppLabel(packageName: String): String = withContext(Dispatchers.IO) {
        runCatching {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getApplicationInfo(
                    packageName,
                    PackageManager.ApplicationInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.getApplicationInfo(packageName, 0)
            }
            packageManager.getApplicationLabel(info).toString()
        }.getOrElse { packageName }
    }

    private fun queryLauncherActivities(intent: Intent): List<ResolveInfo> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(intent, 0)
        }
    }

    suspend fun getAppIcon(packageName: String, sizePx: Int = 112): ImageBitmap? =
        withContext(Dispatchers.IO) {
            iconCache.get(packageName)?.let { return@withContext it }
            runCatching {
                val drawable = packageManager.getApplicationIcon(packageName)
                val bitmap = drawable.toBitmap(width = sizePx, height = sizePx).asImageBitmap()
                iconCache.put(packageName, bitmap)
                bitmap
            }.getOrNull()
        }
}

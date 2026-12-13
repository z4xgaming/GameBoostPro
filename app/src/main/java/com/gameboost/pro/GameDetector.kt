package com.gameboost.pro
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
data class GameInfo(val packageName: String, val name: String, val icon: Drawable?)
class GameDetector(private val context: Context) {
    fun detectGames(): List<GameInfo> {
        val pm = context.packageManager
        val r = mutableListOf<GameInfo>()
        for (app in pm.getInstalledApplications(PackageManager.GET_META_DATA)) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                app.category == ApplicationInfo.CATEGORY_GAME) {
                try { r.add(GameInfo(app.packageName,
                    pm.getApplicationLabel(app).toString(),
                    pm.getApplicationIcon(app))) } catch (_: Exception) {}
            }
        }
        return r.sortedBy { it.name }
    }
}

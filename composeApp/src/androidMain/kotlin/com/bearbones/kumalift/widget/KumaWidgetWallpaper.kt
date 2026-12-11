package com.bearbones.kumalift.widget

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.os.Build

/**
 * Reads the user's system wallpaper through the public [WallpaperManager] API (never the launcher's
 * pixels) and downsamples it to a tiny bitmap used as the blurred backdrop of the glass card.
 * Returns null when the OS denies access (no permission / live wallpaper), so callers fall back to
 * the plain translucent glass.
 */
object KumaWidgetWallpaper {
    class Backdrop(val bitmap: Bitmap, val key: Int)

    fun load(context: Context): Backdrop? = try {
        val wm = WallpaperManager.getInstance(context)
        val id = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            wm.getWallpaperId(WallpaperManager.FLAG_SYSTEM)
        } else {
            0
        }
        val src = (wm.drawable as? BitmapDrawable)?.bitmap
        if (src == null || src.width < 2 || src.height < 2) {
            null
        } else {
            val w = 72
            val h = (w * src.height / src.width.toFloat()).toInt().coerceAtLeast(24)
            Backdrop(Bitmap.createScaledBitmap(src, w, h, true), id)
        }
    } catch (_: Throwable) {
        null
    }
}

package com.example.ui.util

import com.example.data.prefs.AppPrefs

/**
 * Menyambungkan setelan aplikasi ([AppPrefs]) ke pengaturan watermark.
 * Dipakai bersama oleh pratinjau di kamera, pratinjau form, dan saat menyimpan foto.
 */
fun AppPrefs.toWatermarkConfig(): WatermarkRenderer.Config = WatermarkRenderer.Config(
    showLogo = wmShowLogo,
    logoPath = wmLogoPath,
    showClock = wmShowClock,
    clockFormat = wmClockFormat,
    showCoordinates = wmShowCoordinates,
    showAddress = wmShowAddress,
    showRembug = wmShowRembug,
    showFooter = wmShowFooter,
    footerText = wmFooterText,
    position = WatermarkRenderer.Position.fromRaw(wmPosition),
    theme = WatermarkRenderer.Theme.fromRaw(wmTheme),
    scale = wmScale,
    aspectRatio = photoAspectRatio.ratio
)

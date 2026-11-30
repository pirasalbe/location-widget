package com.example.locationwidget

import android.content.Context

private const val C = "https://a.basemaps.cartocdn.com"

enum class MapStyle(val label: String, val url: String, val dark: Boolean, val duo: Pair<Int, Int>? = null) {
    VOYAGER("Voyager (Google Maps-like)", "$C/rastertiles/voyager/{z}/{x}/{y}@2x.png", false),
    LIGHT("Light minimal", "$C/light_all/{z}/{x}/{y}@2x.png", false),
    DARK("Dark", "$C/dark_all/{z}/{x}/{y}@2x.png", true),
    DUSK("Dusk (duotone)", "$C/dark_all/{z}/{x}/{y}@2x.png", true, 0xFF14123A.toInt() to 0xFFFF9EC4.toInt()),
    SAND("Sand (duotone)", "$C/light_all/{z}/{x}/{y}@2x.png", false, 0xFF5B4636.toInt() to 0xFFF7EEDD.toInt()),
    TOPO("Terrain", "https://a.tile.opentopomap.org/{z}/{x}/{y}.png", false),
    SAT("Satellite", "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}", true),
}

data class Settings(
    val earth: Boolean, val style: MapStyle, val zoom: Float,
    val tilt: Float, val clouds: Boolean, val refreshMin: Int,
)

object Prefs {
    val REFRESH_OPTIONS = listOf(15, 30, 60, 180, 360) // minutes; 15 is the WorkManager minimum
    fun sp(c: Context) = c.getSharedPreferences("p", 0)
    fun load(c: Context): Settings {
        val p = sp(c)
        return Settings(
            p.getBoolean("earth", false),
            MapStyle.entries[p.getInt("style", 0).coerceIn(0, MapStyle.entries.size - 1)],
            p.getFloat("zoom", 1.6f), p.getFloat("tilt", 15f),
            p.getBoolean("clouds", true), p.getInt("refresh", 60),
        )
    }
    fun save(c: Context, s: Settings) = sp(c).edit()
        .putBoolean("earth", s.earth).putInt("style", s.style.ordinal).putFloat("zoom", s.zoom)
        .putFloat("tilt", s.tilt).putBoolean("clouds", s.clouds).putInt("refresh", s.refreshMin).apply()
}

package com.example.locationwidget

import android.content.Context

private const val C = "https://a.basemaps.cartocdn.com"
private const val MAPTILER_KEYS = "https://cloud.maptiler.com/account/keys/"

enum class MapStyle(
    val label: String,
    val url: String,
    val dark: Boolean,
    val duo: Pair<Int, Int>? = null,
    val needsKey: Boolean = false,
    val keyUrl: String? = null,
) {
    VOYAGER("Voyager (Google Maps-like)", "$C/rastertiles/voyager/{z}/{x}/{y}@2x.png", false),
    LIGHT("Light minimal", "$C/light_all/{z}/{x}/{y}@2x.png", false),
    DARK("Dark", "$C/dark_all/{z}/{x}/{y}@2x.png", true),
    DUSK("Dusk (duotone)", "$C/dark_all/{z}/{x}/{y}@2x.png", true, 0xFF14123A.toInt() to 0xFFFF9EC4.toInt()),
    SAND("Sand (duotone)", "$C/light_all/{z}/{x}/{y}@2x.png", false, 0xFF5B4636.toInt() to 0xFFF7EEDD.toInt()),
    TOPO("Terrain", "https://a.tile.opentopomap.org/{z}/{x}/{y}.png", false),
    SAT("Satellite", "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}", true),
    MAPTILER_STREETS(
        "MapTiler Streets (API key)", "https://api.maptiler.com/maps/streets-v4/{z}/{x}/{y}@2x.png?key={key}",
        false, needsKey = true, keyUrl = MAPTILER_KEYS,
    ),
    MAPTILER_OUTDOOR(
        "MapTiler Outdoor (API key)", "https://api.maptiler.com/maps/outdoor-v4/{z}/{x}/{y}@2x.png?key={key}",
        false, needsKey = true, keyUrl = MAPTILER_KEYS,
    ),
    MAPTILER_WATERCOLOR(
        "MapTiler Watercolor (API key)", "https://api.maptiler.com/maps/aquarelle-v4/{z}/{x}/{y}@2x.png?key={key}",
        false, needsKey = true, keyUrl = MAPTILER_KEYS,
    ),
}

data class Settings(
    val earth: Boolean, val style: MapStyle, val zoom: Float,
    val tilt: Float, val clouds: Boolean, val refreshMin: Int,
    val apiKey: String = "",
)

object Prefs {
    const val REFRESH_MIN = 15
    const val REFRESH_MAX = 360
    const val REFRESH_STEP = 15
    fun sp(c: Context) = c.getSharedPreferences("p", 0)
    fun load(c: Context): Settings {
        val p = sp(c)
        return Settings(
            p.getBoolean("earth", false),
            MapStyle.entries[p.getInt("style", 0).coerceIn(0, MapStyle.entries.size - 1)],
            p.getFloat("zoom", 1.6f).coerceIn(1f, 3f), p.getFloat("tilt", 15f).coerceIn(0f, 50f),
            p.getBoolean("clouds", true), p.getInt("refresh", 60).coerceIn(REFRESH_MIN, REFRESH_MAX),
            p.getString("apiKey", "") ?: "",
        )
    }
    fun save(c: Context, s: Settings) = sp(c).edit()
        .putBoolean("earth", s.earth).putInt("style", s.style.ordinal).putFloat("zoom", s.zoom)
        .putFloat("tilt", s.tilt).putBoolean("clouds", s.clouds).putInt("refresh", s.refreshMin)
        .putString("apiKey", s.apiKey).apply()
}

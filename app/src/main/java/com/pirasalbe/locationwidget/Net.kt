package com.pirasalbe.locationwidget

import android.content.Context
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object Net {
    /** Disk-cached GET. Serves stale cache if the network fails, so refreshes cost little battery/data. */
    fun get(c: Context, url: String, maxAgeMs: Long): File? {
        val f = File(c.cacheDir, "net/" + url.hashCode().toUInt().toString(16)).also { it.parentFile!!.mkdirs() }
        if (f.exists() && System.currentTimeMillis() - f.lastModified() < maxAgeMs) return f
        return try {
            val cn = URL(url).openConnection() as HttpURLConnection
            cn.setRequestProperty("User-Agent", "LocationWidget/1.0 (personal Android widget)")
            cn.connectTimeout = 10_000; cn.readTimeout = 20_000
            if (cn.responseCode != 200) f.takeIf { it.exists() }
            else { cn.inputStream.use { i -> f.outputStream().use { o -> i.copyTo(o) } }; f }
        } catch (_: Exception) { f.takeIf { it.exists() } }
    }
}

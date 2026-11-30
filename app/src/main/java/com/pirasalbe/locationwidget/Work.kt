package com.pirasalbe.locationwidget

import android.Manifest
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import androidx.work.*
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.Tasks
import java.util.Locale
import java.util.concurrent.TimeUnit

const val ACTION_WIDGET_TAP = "com.pirasalbe.locationwidget.WIDGET_TAP"
private const val DOUBLE_TAP_MS = 400L

data class Fix(val lat: Double, val lon: Double, val name: String, val time: Long)

object Scheduler {
    /** Periodic refresh. Only runs with network + battery not low; WorkManager batches it with other jobs (Doze-friendly). */
    fun schedule(c: Context) {
        val req = PeriodicWorkRequestBuilder<RenderWorker>(Prefs.load(c).refreshMin.toLong(), TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED).setRequiresBatteryNotLow(true).build())
            .setInputData(workDataOf("fresh" to true)).build()
        WorkManager.getInstance(c).enqueueUniquePeriodicWork("periodic", ExistingPeriodicWorkPolicy.UPDATE, req)
    }
    fun renderNow(c: Context, fresh: Boolean) {
        val req = OneTimeWorkRequestBuilder<RenderWorker>().setInputData(workDataOf("fresh" to fresh)).build()
        WorkManager.getInstance(c).enqueueUniqueWork("now", ExistingWorkPolicy.REPLACE, req)
    }
    fun cancel(c: Context) { WorkManager.getInstance(c).cancelUniqueWork("periodic") }
}

object Loc {
    fun hasPerm(c: Context) = listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        .any { ContextCompat.checkSelfPermission(c, it) == PackageManager.PERMISSION_GRANTED }

    fun get(c: Context, fresh: Boolean): Fix? {
        val sp = Prefs.sp(c)
        var lat = sp.getString("lat", null)?.toDoubleOrNull()
        var lon = sp.getString("lon", null)?.toDoubleOrNull()
        var t = sp.getLong("t", 0)
        if (fresh && hasPerm(c)) try {
            val cl = LocationServices.getFusedLocationProviderClient(c)
            val l = Tasks.await(cl.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null), 20, TimeUnit.SECONDS)
                ?: Tasks.await(cl.lastLocation, 5, TimeUnit.SECONDS)
            if (l != null) { lat = l.latitude; lon = l.longitude; t = System.currentTimeMillis() }
        } catch (_: Exception) {}
        if (lat == null || lon == null) return null
        var name = sp.getString("name", "") ?: ""
        val nl = sp.getString("nlat", null)?.toDoubleOrNull(); val no = sp.getString("nlon", null)?.toDoubleOrNull()
        val r = FloatArray(1)
        if (nl != null && no != null) Location.distanceBetween(lat, lon, nl, no, r)
        if (nl == null || no == null || r[0] > 300) {
            geocode(c, lat, lon)?.let { name = it }
            sp.edit().putString("nlat", "$lat").putString("nlon", "$lon").putString("name", name).apply()
        }
        sp.edit().putString("lat", "$lat").putString("lon", "$lon").putLong("t", t).apply()
        return Fix(lat, lon, name, t)
    }

    @Suppress("DEPRECATION")
    private fun geocode(c: Context, lat: Double, lon: Double): String? = try {
        Geocoder(c, Locale.getDefault()).getFromLocation(lat, lon, 1)?.firstOrNull()
            ?.let { it.locality ?: it.subAdminArea ?: it.adminArea }
    } catch (_: Exception) { null }
}

class RenderWorker(c: Context, p: WorkerParameters) : Worker(c, p) {
    override fun doWork(): Result {
        val c = applicationContext
        val m = AppWidgetManager.getInstance(c)
        val ids = m.getAppWidgetIds(ComponentName(c, LocationWidget::class.java))
        if (ids.isEmpty()) return Result.success()
        val s = Prefs.load(c)
        val f = Loc.get(c, inputData.getBoolean("fresh", true)) ?: return Result.success()
        val tap = PendingIntent.getBroadcast(c, 1,
            Intent(c, WidgetTapReceiver::class.java).setAction(ACTION_WIDGET_TAP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        for (id in ids) {
            val o = m.getAppWidgetOptions(id)
            val w = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 110)
            val h = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
            val rv = RemoteViews(c.packageName, R.layout.widget)
            rv.setImageViewBitmap(R.id.img, Render.draw(c, s, f, w, h))
            rv.setOnClickPendingIntent(R.id.img, tap)
            m.updateAppWidget(id, rv)
        }
        return Result.success()
    }
}

/** Single tap refreshes; a second tap within [DOUBLE_TAP_MS] opens settings instead. */
class WidgetTapReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, intent: Intent) {
        if (intent.action != ACTION_WIDGET_TAP) return
        val sp = Prefs.sp(c)
        val now = SystemClock.elapsedRealtime()
        val last = sp.getLong("lastWidgetTap", 0L)
        val isDouble = last != 0L && now - last in 0..DOUBLE_TAP_MS
        sp.edit().putLong("lastWidgetTap", if (isDouble) 0L else now).apply()
        if (isDouble) {
            c.startActivity(Intent(c, SettingsActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP))
        } else {
            Scheduler.renderNow(c, true)
        }
    }
}

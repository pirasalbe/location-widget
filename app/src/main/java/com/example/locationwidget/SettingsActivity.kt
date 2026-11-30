package com.example.locationwidget

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.R as M
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.color.DynamicColors
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.radiobutton.MaterialRadioButton
import com.google.android.material.slider.Slider

class SettingsActivity : AppCompatActivity() {
    private val bg = registerForActivityResult(RequestPermission()) { Scheduler.renderNow(this, true) }
    private val fg = registerForActivityResult(RequestMultiplePermissions()) {
        // Android 10+: background location must be requested separately, after foreground.
        if (Build.VERSION.SDK_INT >= 29) bg.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        else Scheduler.renderNow(this, true)
    }

    override fun onCreate(b: Bundle?) {
        DynamicColors.applyToActivityIfAvailable(this)
        super.onCreate(b)
        val s = Prefs.load(this)
        val d = resources.displayMetrics.density
        fun dp(i: Int) = (i * d).toInt()
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(24), dp(20), dp(32)) }
        fun title(t: String, big: Boolean = false) = TextView(this).apply {
            text = t
            setTextAppearance(if (big) M.style.TextAppearance_Material3_HeadlineMedium else M.style.TextAppearance_Material3_TitleMedium)
            setPadding(0, dp(if (big) 0 else 20), 0, dp(4))
        }
        root.addView(title("Location Widget", true))

        root.addView(title("Mode"))
        val tg = MaterialButtonToggleGroup(this).apply { isSingleSelection = true; isSelectionRequired = true }
        fun tb(t: String) = MaterialButton(this, null, M.attr.materialButtonOutlinedStyle).apply { id = View.generateViewId(); text = t }
        val bMap = tb("Map"); val bEarth = tb("Earth")
        tg.addView(bMap); tg.addView(bEarth); tg.check(if (s.earth) bEarth.id else bMap.id)
        root.addView(tg)

        root.addView(title("Map style"))
        val rg = RadioGroup(this)
        MapStyle.entries.forEach { st -> rg.addView(MaterialRadioButton(this).apply { id = 1000 + st.ordinal; text = st.label }) }
        rg.check(1000 + s.style.ordinal); root.addView(rg)

        root.addView(title("Earth zoom"))
        val zoom = Slider(this).apply { valueFrom = 1f; valueTo = 3f; value = s.zoom }; root.addView(zoom)
        root.addView(title("Earth angle"))
        val tilt = Slider(this).apply { valueFrom = 0f; valueTo = 50f; value = s.tilt }; root.addView(tilt)
        val clouds = MaterialSwitch(this).apply { text = "Show clouds / weather imagery"; isChecked = s.clouds }; root.addView(clouds)

        val opts = Prefs.REFRESH_OPTIONS
        fun lbl(m: Int) = if (m < 60) "Refresh every $m min" else "Refresh every ${m / 60} h"
        val rl = title(lbl(s.refreshMin)); root.addView(rl)
        val rs = Slider(this).apply {
            valueFrom = 0f; valueTo = (opts.size - 1).toFloat(); stepSize = 1f
            value = opts.indexOf(s.refreshMin).coerceAtLeast(0).toFloat()
            addOnChangeListener { _, v, _ -> rl.text = lbl(opts[v.toInt()]) }
        }
        root.addView(rs)
        root.addView(TextView(this).apply { text = "Longer intervals use less battery. Updates only run with network and when battery isn't low." })

        val perm = MaterialButton(this, null, M.attr.materialButtonOutlinedStyle).apply {
            text = "Grant location access (incl. background)"
            setOnClickListener { fg.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) }
        }
        root.addView(perm, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(20) })
        val apply = MaterialButton(this).apply {
            text = "Apply"
            setOnClickListener {
                Prefs.save(this@SettingsActivity, Settings(
                    tg.checkedButtonId == bEarth.id, MapStyle.entries[rg.checkedRadioButtonId - 1000],
                    zoom.value, tilt.value, clouds.isChecked, opts[rs.value.toInt()]))
                Scheduler.schedule(this@SettingsActivity); Scheduler.renderNow(this@SettingsActivity, true)
                Toast.makeText(this@SettingsActivity, "Applied", Toast.LENGTH_SHORT).show()
            }
        }
        root.addView(apply, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        setContentView(ScrollView(this).apply { addView(root) })
    }
}

package com.example.locationwidget

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.R as M
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.card.MaterialCardView
import com.google.android.material.color.DynamicColors
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.radiobutton.MaterialRadioButton
import com.google.android.material.slider.Slider
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.roundToInt

class SettingsActivity : AppCompatActivity() {
    private val bg = registerForActivityResult(RequestPermission()) { Scheduler.renderNow(this, true) }
    private val fg = registerForActivityResult(RequestMultiplePermissions()) {
        // Android 10+: background location must be requested separately, after foreground.
        if (Build.VERSION.SDK_INT >= 29) bg.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        else Scheduler.renderNow(this, true)
    }

    private val d get() = resources.displayMetrics.density
    private fun dp(i: Int) = (i * d).toInt()

    private var earth = false
    private var style = MapStyle.VOYAGER
    private var apiKey = ""
    private var zoom = 1.6f
    private var tilt = 15f
    private var clouds = true
    private var refreshMin = 60

    private lateinit var previewImg: ImageView
    private lateinit var previewLabel: TextView
    private lateinit var modeGroup: MaterialButtonToggleGroup
    private lateinit var bMap: MaterialButton
    private lateinit var bEarth: MaterialButton
    private lateinit var styleGroup: RadioGroup
    private lateinit var mapSection: LinearLayout
    private lateinit var earthSection: LinearLayout
    private lateinit var keySection: LinearLayout
    private lateinit var keyBox: TextInputLayout
    private lateinit var keyInput: TextInputEditText
    private lateinit var keyInfo: TextView
    private lateinit var keyButton: MaterialButton
    private lateinit var cloudsSwitch: MaterialSwitch

    private val previewExec = Executors.newSingleThreadExecutor()
    private val previewToken = AtomicInteger()
    private val main = Handler(Looper.getMainLooper())
    private var previewRunnable: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        DynamicColors.applyToActivityIfAvailable(this)
        super.onCreate(savedInstanceState)
        val s = Prefs.load(this)
        earth = s.earth; style = s.style; apiKey = s.apiKey; zoom = s.zoom
        tilt = s.tilt; clouds = s.clouds; refreshMin = s.refreshMin

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(32))
        }
        fun title(t: String, big: Boolean = false) = TextView(this).apply {
            text = t
            setTextAppearance(if (big) M.style.TextAppearance_Material3_HeadlineMedium else M.style.TextAppearance_Material3_TitleMedium)
            setPadding(0, dp(if (big) 0 else 20), 0, dp(4))
        }
        fun body(t: String) = TextView(this).apply {
            text = t
            setTextAppearance(M.style.TextAppearance_Material3_BodyMedium)
            alpha = 0.72f
        }

        root.addView(title("Location Widget", true))
        root.addView(body("Pick a look, tune it, and check the preview before you apply."))

        previewLabel = TextView(this).apply {
            setTextAppearance(M.style.TextAppearance_Material3_TitleSmall)
            setPadding(0, dp(18), 0, dp(6))
        }
        root.addView(previewLabel)
        val previewCard = MaterialCardView(this).apply {
            radius = dp(24).toFloat()
            cardElevation = dp(2).toFloat()
            setContentPadding(0, 0, 0, 0)
        }
        previewImg = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            contentDescription = "Widget preview"
        }
        previewCard.addView(previewImg, LinearLayout.LayoutParams(-1, dp(190)))
        root.addView(previewCard, LinearLayout.LayoutParams(-1, -2))
        val hasLocation = Prefs.sp(this).getString("lat", null) != null
        root.addView(body(if (hasLocation) "Preview uses your last known location."
            else "Preview uses a sample location until a location is available.").apply { setPadding(0, dp(6), 0, 0) })

        root.addView(title("Mode"))
        modeGroup = MaterialButtonToggleGroup(this).apply {
            isSingleSelection = true
            isSelectionRequired = true
        }
        fun tb(t: String) = MaterialButton(this, null, M.attr.materialButtonOutlinedStyle).apply {
            id = View.generateViewId(); text = t
        }
        bMap = tb("Map"); bEarth = tb("Earth")
        modeGroup.addView(bMap); modeGroup.addView(bEarth)
        modeGroup.check(if (earth) bEarth.id else bMap.id)
        root.addView(modeGroup, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })

        mapSection = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        mapSection.addView(title("Map style"))
        styleGroup = RadioGroup(this)
        MapStyle.entries.forEach { st ->
            styleGroup.addView(MaterialRadioButton(this).apply {
                id = 1000 + st.ordinal
                text = st.label
            })
        }
        styleGroup.check(1000 + style.ordinal)
        mapSection.addView(styleGroup)

        keySection = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        keySection.addView(title("API key"))
        keyBox = TextInputLayout(this).apply {
            hint = "MapTiler API key"
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
            endIconMode = TextInputLayout.END_ICON_PASSWORD_TOGGLE
        }
        keyInput = TextInputEditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            imeOptions = EditorInfo.IME_ACTION_DONE
            setText(apiKey)
        }
        keyBox.addView(keyInput)
        keySection.addView(keyBox)
        keyInfo = body("")
        keySection.addView(keyInfo, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        keyButton = MaterialButton(this, null, M.attr.materialButtonOutlinedStyle).apply { text = "Get a free API key" }
        keySection.addView(keyButton, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        mapSection.addView(keySection)
        root.addView(mapSection)

        earthSection = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        earthSection.addView(QuantityRow(this, "Zoom", 1f, 3f, 0.1f, zoom, "×",
            format = { String.format(Locale.US, "%.1f", it) },
            onChanged = { zoom = it; schedulePreview() }))
        earthSection.addView(QuantityRow(this, "Angle", 0f, 50f, 1f, tilt, "°",
            format = { it.roundToInt().toString() },
            onChanged = { tilt = it; schedulePreview() }))
        cloudsSwitch = MaterialSwitch(this).apply {
            text = "Show clouds / weather imagery"
            isChecked = clouds
        }
        earthSection.addView(cloudsSwitch, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(16) })
        root.addView(earthSection)

        root.addView(QuantityRow(this, "Refresh interval", Prefs.REFRESH_MIN.toFloat(),
            Prefs.REFRESH_MAX.toFloat(), Prefs.REFRESH_STEP.toFloat(), refreshMin.toFloat(), "min",
            format = { it.roundToInt().toString() },
            onChanged = { refreshMin = it.roundToInt() }))
        root.addView(body("Longer intervals use less battery. Updates only run with network and when the battery isn't low.")
            .apply { setPadding(0, dp(4), 0, 0) })

        val perm = MaterialButton(this, null, M.attr.materialButtonOutlinedStyle).apply {
            text = "Grant location access (incl. background)"
            setOnClickListener { fg.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) }
        }
        root.addView(perm, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(24) })
        val apply = MaterialButton(this).apply {
            text = "Apply"
            setOnClickListener {
                val st = currentSettings()
                Prefs.save(this@SettingsActivity, st)
                Scheduler.schedule(this@SettingsActivity); Scheduler.renderNow(this@SettingsActivity, true)
                val message = if (!st.earth && st.style.needsKey && st.apiKey.isBlank()) {
                    keyBox.error = "Required for this style"
                    "Saved. Add an API key to load ${st.style.label}."
                } else "Applied"
                Toast.makeText(this@SettingsActivity, message, Toast.LENGTH_SHORT).show()
            }
        }
        root.addView(apply, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })

        setContentView(ScrollView(this).apply { isFillViewport = true; addView(root) })

        modeGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                earth = checkedId == bEarth.id
                syncSections(); schedulePreview()
            }
        }
        styleGroup.setOnCheckedChangeListener { _, id ->
            val index = id - 1000
            if (index in MapStyle.entries.indices) {
                style = MapStyle.entries[index]
                syncKeySection(); schedulePreview()
            }
        }
        keyInput.doAfterTextChanged {
            apiKey = it?.toString() ?: ""
            keyBox.error = null
            syncKeySection(); schedulePreview()
        }
        cloudsSwitch.setOnCheckedChangeListener { _, checked -> clouds = checked; schedulePreview() }
        keyButton.setOnClickListener { openUrl(style.keyUrl) }

        syncSections(); syncKeySection()
        updatePreviewLabel()
        previewImg.post { schedulePreview() }
    }

    override fun onDestroy() {
        previewRunnable?.let { main.removeCallbacks(it) }
        previewToken.incrementAndGet()
        previewExec.shutdownNow()
        super.onDestroy()
    }

    private fun currentSettings() = Settings(earth, style, zoom, tilt, clouds, refreshMin, apiKey.trim())

    private fun syncSections() {
        mapSection.visibility = if (earth) View.GONE else View.VISIBLE
        earthSection.visibility = if (earth) View.VISIBLE else View.GONE
    }

    private fun syncKeySection() {
        val needed = style.needsKey
        keySection.visibility = if (needed) View.VISIBLE else View.GONE
        if (needed) {
            keyInfo.text = "This style is hosted by MapTiler. Sign in (or create a free account) at MapTiler Cloud, " +
                "open API keys, create a key, then paste it here. Without a key the map stays blank."
            keyButton.text = "Open MapTiler API keys"
        }
    }

    private fun schedulePreview() {
        updatePreviewLabel()
        previewRunnable?.let { main.removeCallbacks(it) }
        val runnable = Runnable { renderPreview() }
        previewRunnable = runnable
        main.postDelayed(runnable, 250)
    }

    private fun updatePreviewLabel() {
        if (!::previewLabel.isInitialized) return
        previewLabel.text = if (earth) buildString {
            append("Earth · zoom ")
            append(String.format(Locale.US, "%.1f", zoom))
            append("× · angle ")
            append(tilt.roundToInt())
            append("°")
            if (clouds) append(" · clouds")
        } else "Map · ${style.label}"
    }

    private fun renderPreview() {
        if (!::previewImg.isInitialized) return
        val settings = currentSettings()
        val token = previewToken.incrementAndGet()
        val w = previewImg.width.takeIf { it > 0 }?.let { (it / d).toInt() } ?: 240
        val h = previewImg.height.takeIf { it > 0 }?.let { (it / d).toInt() } ?: 180
        val ctx = applicationContext
        previewExec.execute {
            if (token != previewToken.get()) return@execute
            val bmp = try {
                Render.draw(ctx, settings, previewFix(ctx), w.coerceAtLeast(64), h.coerceAtLeast(64))
            } catch (_: Exception) { null }
            if (bmp != null) main.post {
                if (token == previewToken.get() && !isFinishing) previewImg.setImageBitmap(bmp)
            }
        }
    }

    private fun previewFix(c: Context): Fix {
        val p = Prefs.sp(c)
        val lat = p.getString("lat", null)?.toDoubleOrNull()
        val lon = p.getString("lon", null)?.toDoubleOrNull()
        val name = p.getString("name", "") ?: ""
        return if (lat != null && lon != null) Fix(lat, lon, name, p.getLong("t", 0))
        else Fix(48.8566, 2.3522, "Sample location", System.currentTimeMillis())
    }

    private fun openUrl(url: String?) {
        if (url.isNullOrBlank()) return
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        catch (_: Exception) { Toast.makeText(this, "No browser available", Toast.LENGTH_SHORT).show() }
    }
}

/** Slider + editable numeric field. Both stay in sync, and the field lets you type an exact value. */
@SuppressLint("ViewConstructor")
private class QuantityRow(
    context: Context,
    label: String,
    from: Float,
    to: Float,
    step: Float,
    initial: Float,
    unit: String,
    private val format: (Float) -> String,
    private val onChanged: (Float) -> Unit,
) : LinearLayout(context) {
    private val slider = Slider(context)
    private val input = TextInputEditText(context)
    private var syncing = false

    init {
        orientation = VERTICAL
        val d = resources.displayMetrics.density
        fun dp(i: Int) = (i * d).toInt()

        addView(TextView(context).apply {
            text = label
            setTextAppearance(M.style.TextAppearance_Material3_TitleMedium)
            setPadding(0, dp(20), 0, dp(4))
        })

        slider.valueFrom = from
        slider.valueTo = to
        slider.stepSize = step
        slider.value = snap(initial)

        input.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        input.imeOptions = EditorInfo.IME_ACTION_DONE
        input.gravity = Gravity.END or Gravity.CENTER_VERTICAL
        input.setTextAppearance(M.style.TextAppearance_Material3_BodyLarge)
        input.setText(format(slider.value))

        val box = TextInputLayout(context).apply {
            hint = unit
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
        }
        box.addView(input)

        addView(LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(slider, LinearLayout.LayoutParams(0, -2, 1f))
            addView(box, LinearLayout.LayoutParams(dp(96), -2).apply { marginStart = dp(12) })
        })

        slider.addOnChangeListener { _, value, _ ->
            if (syncing) return@addOnChangeListener
            syncing = true
            input.setText(format(value))
            input.setSelection(input.text?.length ?: 0)
            syncing = false
            onChanged(value)
        }
        input.doAfterTextChanged {
            if (syncing) return@doAfterTextChanged
            val typed = input.text?.toString()?.toFloatOrNull() ?: return@doAfterTextChanged
            val snapped = snap(typed)
            if (snapped != slider.value) {
                syncing = true
                slider.value = snapped
                syncing = false
            }
            onChanged(snapped)
        }
        input.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                syncing = true
                input.setText(format(slider.value))
                input.setSelection(input.text?.length ?: 0)
                syncing = false
            }
        }
    }

    private fun snap(value: Float): Float {
        val steps = ((value - slider.valueFrom) / slider.stepSize).roundToInt()
        return (slider.valueFrom + steps * slider.stepSize).coerceIn(slider.valueFrom, slider.valueTo)
    }
}

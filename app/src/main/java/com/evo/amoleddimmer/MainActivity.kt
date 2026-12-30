package com.evo.amoleddimmer

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.accessibility.AccessibilityManager
import android.widget.*

class MainActivity : Activity() {
    private lateinit var prefs: android.content.SharedPreferences
    private lateinit var status: TextView
    private lateinit var toggle: Switch
    private lateinit var coverageLabel: TextView
    private lateinit var coverageSeek: SeekBar
    private lateinit var preview: MeshView
    private lateinit var accessibilityStatus: TextView
    private val red = Color.rgb(255,48,48)
    private fun dp(v: Int) = (v * resources.displayMetrics.density + .5f).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = DimmerPrefs.prefs(this)
        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK
        buildUi()
        if (android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 701)
        }
    }

    private fun buildUi() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(24), dp(18), dp(32))
            setBackgroundColor(Color.BLACK)
        }
        val scroll = ScrollView(this).apply { setBackgroundColor(Color.BLACK); addView(page) }
        val logo = text("EVO  /  DISPLAY TECHNOLOGY", 12, red, true)
        logo.letterSpacing = .12f
        page.addView(logo)
        page.addView(text("OLED\nDIMMER", 34, Color.WHITE, true).apply { setPadding(0,dp(12),0,dp(4)) })
        page.addView(text("PURE-BLACK PIXEL MESH ENGINE", 11, 0xff929292.toInt(), true))
        status = text("Filter is off", 13, 0xffbbbbbb.toInt(), false).apply { setPadding(0,dp(16),0,dp(10)) }
        page.addView(status)

        toggle = Switch(this).apply {
            text = "  FILTER POWER"
            textSize = 15f
            setTextColor(Color.WHITE)
            isChecked = DimmerPrefs.enabled(this@MainActivity)
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean(DimmerPrefs.ENABLED, checked).apply()
                if (checked && !isAccessibilityEnabled()) {
                    status.text = "Enable EVO OLED DIMMER in Accessibility settings, then return here."
                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                } else {
                    OledAccessibilityService.instance?.refreshMesh()
                    status.text = if (checked) "Black mesh enabled across supported apps." else "Filter is off."
                }
            }
        }
        page.addView(toggle)

        section(page, "LIVE MESH PREVIEW")
        preview = MeshView(this)
        preview.setBackgroundColor(0xff383838.toInt())
        preview.configure(prefs)
        page.addView(preview, LinearLayout.LayoutParams(-1, dp(118)).apply { topMargin=dp(8) })
        section(page, "BLACK PIXEL COVERAGE")
        coverageLabel = text("", 14, Color.WHITE, true)
        page.addView(coverageLabel)
        coverageSeek = SeekBar(this).apply {
            max = 94
            progress = prefs.getInt(DimmerPrefs.COVERAGE,50).coerceIn(1,95)-1
            setOnSeekBarChangeListener(object: SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                    val value = p+1
                    prefs.edit().putInt(DimmerPrefs.COVERAGE,value).apply()
                    coverageLabel.text = "$value% target black coverage"
                    updatePreview()
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }
        page.addView(coverageSeek)
        coverageLabel.text = "${coverageSeek.progress+1}% target black coverage"
        val presetRow = LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER; }
        listOf(10,20,30,40,50,60,75,90).forEach { value ->
            val b = Button(this).apply {
                text = "$value"
                textSize = 9f
                setTextColor(Color.WHITE)
                setPadding(0,0,0,0)
                setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff202020.toInt()))
                setOnClickListener { coverageSeek.progress=value-1 }
            }
            presetRow.addView(b, LinearLayout.LayoutParams(0,dp(40),1f).apply { setMargins(dp(1),dp(3),dp(1),dp(3)) })
        }
        page.addView(presetRow)

        section(page, "DIMMING MODE")
        addSpinner(page, "Mode", arrayOf("MODE A  •  BLACK MESH","MODE B  •  COMBINED MESH + DIM LAYER"), DimmerPrefs.MODE, 0)
        section(page, "MESH PATTERN")
        addSpinner(page, "Pattern", arrayOf("Square grid","Checkerboard","Fine pixel mesh","Diagonal mesh","Custom mesh"), DimmerPrefs.PATTERN, 0)
        addSpinner(page, "Pattern orientation", arrayOf("Diagonal ↘","Diagonal ↙","Diagonal ↖","Diagonal ↗"), DimmerPrefs.ORIENTATION, 0)
        section(page, "PIXEL SHIFTING")
        addSpinner(page, "Shift interval", arrayOf("Disabled","Every 30 seconds","Every 1 minute","Every 5 minutes","Every 10 minutes"), DimmerPrefs.SHIFT_INTERVAL, 0,
            intArrayOf(0,30,60,300,600))
        addSpinner(page, "Shift direction", arrayOf("Horizontal","Vertical","Diagonal"), DimmerPrefs.SHIFT_DIRECTION, 0)
        addSeek(page,"Shift distance (dp)",1,20,DimmerPrefs.SHIFT_DISTANCE,2)
        section(page, "ADVANCED MESH SETTINGS")
        addSeek(page,"Cell size (dp)",2,40,DimmerPrefs.CELL,6)
        addSeek(page,"Black element size (dp, 0 = auto)",0,40,DimmerPrefs.BLOCK,0)
        addSeek(page,"Horizontal spacing (dp)",0,40,DimmerPrefs.HSPACE,0)
        addSeek(page,"Vertical spacing (dp)",0,40,DimmerPrefs.VSPACE,0)
        addSeek(page,"Combined dim layer opacity (%)",0,80,DimmerPrefs.COMBINED_ALPHA,18)

        section(page, "ACCESSIBILITY & OVERLAY")
        accessibilityStatus = text("", 13, 0xffcccccc.toInt(), false)
        page.addView(accessibilityStatus)
        page.addView(button("OPEN ACCESSIBILITY SETTINGS") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })
        page.addView(text("This app uses Android's TYPE_ACCESSIBILITY_OVERLAY. A separate Display over other apps permission is not required. The overlay is non-touchable and does not read screen content.",12,0xff888888.toInt(),false).apply { setPadding(0,dp(10),0,dp(10)) })
        page.addView(button("TURN FILTER OFF") {
            toggle.isChecked = false
            prefs.edit().putBoolean(DimmerPrefs.ENABLED,false).apply()
            OledAccessibilityService.instance?.refreshMesh()
        })
        page.addView(text("Pixel shifting distributes the mesh pattern; it cannot guarantee OLED burn-in prevention. Black coverage is geometric screen-area coverage, not direct control of physical OLED subpixels. Battery savings are not guaranteed.",11,0xff777777.toInt(),false).apply { setPadding(0,dp(18),0,0) })
        setContentView(scroll)
        updateStatus()
    }

    private fun addSpinner(parent: LinearLayout, label: String, items: Array<String>, key: String, default: Int, values: IntArray? = null) {
        parent.addView(text(label,12,0xffaaaaaa.toInt(),false))
        val spinner = Spinner(this)
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, items)
        val stored = prefs.getInt(key,default)
        val selected = if (values == null) stored else values.indexOf(stored).let { if(it<0) 0 else it }
        spinner.setSelection(selected.coerceIn(0,items.lastIndex))
        spinner.onItemSelectedListener = object: android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(p: android.widget.AdapterView<*>?) {}
            override fun onItemSelected(p: android.widget.AdapterView<*>?, v: View?, position: Int, id: Long) {
                val value = values?.get(position) ?: position
                prefs.edit().putInt(key,value).apply()
                updatePreview()
            }
        }
        parent.addView(spinner)
    }

    private fun addSeek(parent: LinearLayout, label: String, min: Int, max: Int, key: String, default: Int) {
        val title = text("",12,0xffcccccc.toInt(),false)
        parent.addView(title)
        val seek = SeekBar(this).apply {
            this.max = max-min
            progress = (prefs.getInt(key,default)-min).coerceIn(0,max-min)
            setOnSeekBarChangeListener(object: SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, user: Boolean) {
                    val v=p+min; title.text="$label  •  $v"
                    prefs.edit().putInt(key,v).apply(); updatePreview()
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }
        title.text="$label  •  ${seek.progress+min}"
        parent.addView(seek)
    }

    private fun updatePreview() {
        if (::preview.isInitialized) preview.configure(prefs)
        OledAccessibilityService.instance?.refreshMesh()
    }
    private fun updateStatus() {
        if (::accessibilityStatus.isInitialized) {
            accessibilityStatus.text = if (isAccessibilityEnabled()) "Accessibility service: ENABLED" else "Accessibility service: NOT ENABLED"
            accessibilityStatus.setTextColor(if(isAccessibilityEnabled()) 0xff68d391.toInt() else 0xffff6666.toInt())
        }
        if (::status.isInitialized) status.text = if (DimmerPrefs.enabled(this)) "Filter requested • service status: ${if(isAccessibilityEnabled()) "ready" else "needs accessibility permission"}" else "Filter is off"
    }
    private fun isAccessibilityEnabled(): Boolean {
        val expected = ComponentName(this,OledAccessibilityService::class.java).flattenToString()
        val manager = getSystemService(ACCESSIBILITY_SERVICE) as AccessibilityManager
        return manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { it.resolveInfo.serviceInfo.packageName == packageName && it.resolveInfo.serviceInfo.name == OledAccessibilityService::class.java.name } ||
            Settings.Secure.getString(contentResolver,Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)?.contains(expected) == true
    }
    private fun section(parent: LinearLayout, label: String) {
        parent.addView(text(label,12,red,true).apply { setPadding(0,dp(22),0,dp(8)) })
    }
    private fun text(value: String,size: Int,color: Int,bold: Boolean): TextView =
        TextView(this).apply { text=value; textSize=size.toFloat(); setTextColor(color); if(bold) setTypeface(null,1) }
    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text=label; textSize=11f; setTextColor(Color.WHITE); setAllCaps(false)
        backgroundTintList=android.content.res.ColorStateList.valueOf(0xff242424.toInt())
        setOnClickListener { action() }
    }
    override fun onResume() { super.onResume(); if (::status.isInitialized) updateStatus() }
}

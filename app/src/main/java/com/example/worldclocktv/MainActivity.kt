package com.example.worldclocktv

import android.app.Activity
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.*
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

class MainActivity : Activity() {
    private val h = Handler(Looper.getMainLooper())
    private val clockViews = mutableListOf<Pair<String, TextView>>()
    private lateinit var clocksBox: LinearLayout
    private lateinit var alarmsBox: LinearLayout
    private val tf = DateTimeFormatter.ofPattern("HH:mm:ss  •  EEE d MMM")
    private val prefs by lazy { getSharedPreferences("wc", MODE_PRIVATE) }

    private var zones: MutableList<String>
        get() = (prefs.getString("zones", null) ?: "Asia/Amman;Asia/Riyadh;Europe/London;America/New_York;Asia/Tokyo")
            .split(";").filter { it.isNotBlank() }.toMutableList()
        set(v) { prefs.edit().putString("zones", v.joinToString(";")).apply() }

    private val tick = object : Runnable {
        override fun run() {
            clockViews.forEach { (z, tv) -> tv.text = "$z\n${ZonedDateTime.now(ZoneId.of(z)).format(tf)}" }
            h.postDelayed(this, 1000)
        }
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(60, 40, 60, 40); setBackgroundColor(Color.parseColor("#101418")) }
        val bar = LinearLayout(this)
        bar.addView(btn("＋ ساعة") { pickZone { z -> zones = zones.apply { if (!contains(z)) add(z) }; build() } })
        bar.addView(btn("＋ منبه") { pickZone { z -> TimePickerDialog(this, { _, hh, mm -> Alarms.add(this, z, hh, mm); build() }, 8, 0, true).show() } })
        bar.addView(btn("إذن العرض فوق الشاشة") { askOverlay() })
        root.addView(bar)
        clocksBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        alarmsBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val inner = LinearLayout(this)
        inner.orientation = LinearLayout.VERTICAL
        inner.addView(clocksBox)
        inner.addView(alarmsBox)
        val scroll = ScrollView(this)
        scroll.addView(inner)
        root.addView(scroll)
        setContentView(root)
        build()
    }

    private fun btn(t: String, f: () -> Unit) = Button(this).apply { text = t; textSize = 20f; setOnClickListener { f() } }

    private fun build() {
        clocksBox.removeAllViews(); alarmsBox.removeAllViews(); clockViews.clear()
        zones.forEach { z ->
            val tv = TextView(this).apply {
                textSize = 28f; setTextColor(Color.WHITE); setPadding(20, 20, 20, 20)
                isFocusable = true; isFocusableInTouchMode = true
                setOnFocusChangeListener { v, f -> v.setBackgroundColor(if (f) Color.parseColor("#33FFFFFF") else Color.TRANSPARENT) }
                setOnClickListener { confirm("حذف $z؟") { zones = zones.apply { remove(z) }; build() } }
            }
            clocksBox.addView(tv); clockViews.add(z to tv)
        }
        alarmsBox.addView(TextView(this).apply { text = "\nالمنبهات (اضغط للحذف)"; textSize = 24f; setTextColor(Color.parseColor("#90CAF9")) })
        Alarms.all(this).forEach { a ->
            alarmsBox.addView(TextView(this).apply {
                text = "⏰ %02d:%02d — %s".format(a[2].toInt(), a[3].toInt(), a[1]); textSize = 26f
                setTextColor(Color.WHITE); setPadding(20, 16, 20, 16)
                isFocusable = true; isFocusableInTouchMode = true
                setOnFocusChangeListener { v, f -> v.setBackgroundColor(if (f) Color.parseColor("#33FFFFFF") else Color.TRANSPARENT) }
                setOnClickListener { confirm("حذف المنبه؟") { Alarms.remove(this@MainActivity, a[0]); build() } }
            })
        }
        h.removeCallbacks(tick); h.post(tick)
    }

    private fun confirm(msg: String, ok: () -> Unit) =
        AlertDialog.Builder(this).setMessage(msg).setPositiveButton("نعم") { _, _ -> ok() }.setNegativeButton("لا", null).show()

    private fun pickZone(onPick: (String) -> Unit) {
        val ids = ZoneId.getAvailableZoneIds().filter { it.contains("/") && !it.startsWith("Etc") && !it.startsWith("SystemV") }.sorted()
        val ad = ArrayAdapter(this, android.R.layout.simple_list_item_1, ids.toMutableList())
        val et = EditText(this).apply { hint = "ابحث: Amman, Riyadh, Tokyo…"; setSingleLine() }
        val lv = ListView(this).apply { adapter = ad; layoutParams = LinearLayout.LayoutParams(-1, 700) }
        et.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                ad.clear(); ad.addAll(ids.filter { it.contains(s.toString().trim(), true) }); ad.notifyDataSetChanged()
            }
            override fun beforeTextChanged(a: CharSequence?, b: Int, c: Int, d: Int) {}
            override fun onTextChanged(a: CharSequence?, b: Int, c: Int, d: Int) {}
        })
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; addView(et); addView(lv) }
        val d = AlertDialog.Builder(this).setView(box).create()
        lv.setOnItemClickListener { _, _, i, _ -> onPick(ad.getItem(i)!!); d.dismiss() }
        d.show()
    }

    private fun askOverlay() {
        try {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, "شغّل عبر ADB: adb shell appops set $packageName SYSTEM_ALERT_WINDOW allow", Toast.LENGTH_LONG).show()
        }
    }

    override fun onDestroy() { h.removeCallbacks(tick); super.onDestroy() }
}

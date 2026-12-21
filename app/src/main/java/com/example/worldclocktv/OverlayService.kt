package com.example.worldclocktv

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.media.RingtoneManager
import android.os.*
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView
import android.widget.Toast

/** Shows the alarm banner in the TOP-LEFT corner for 30 seconds and plays the alarm sound. */
class OverlayService : Service() {
    private var view: TextView? = null
    private val h = Handler(Looper.getMainLooper())

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, f: Int, s: Int): Int {
        val label = i?.getStringExtra("label") ?: "⏰"
        val nb = if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(NotificationChannel("alarm", "Alarm", NotificationManager.IMPORTANCE_LOW))
            Notification.Builder(this, "alarm")
        } else Notification.Builder(this)
        startForeground(1, nb.setContentTitle(label).setSmallIcon(android.R.drawable.ic_lock_idle_alarm).build())

        if (Settings.canDrawOverlays(this)) {
            val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                       else WindowManager.LayoutParams.TYPE_PHONE
            val lp = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT
            ).apply { gravity = Gravity.TOP or Gravity.START; x = 40; y = 30 }
            view = TextView(this).apply {
                text = label; textSize = 32f; setTextColor(Color.WHITE)
                setBackgroundColor(Color.parseColor("#CC1565C0")); setPadding(40, 24, 40, 24)
            }
            getSystemService(Context.WINDOW_SERVICE).let { (it as WindowManager).addView(view, lp) }
        } else {
            Toast.makeText(this, label, Toast.LENGTH_LONG).show()
        }
        val r = RingtoneManager.getRingtone(this, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
        r?.play()
        h.postDelayed({ r?.stop(); stopSelf() }, 30_000)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        view?.let { (getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeView(it) }
        super.onDestroy()
    }
}

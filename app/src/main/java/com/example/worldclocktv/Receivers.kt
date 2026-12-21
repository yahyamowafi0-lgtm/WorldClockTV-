package com.example.worldclocktv

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val id = i.getIntExtra("id", 0)
        val a = Alarms.all(c).firstOrNull { it[0] == id.toString() } ?: return
        Alarms.schedule(c, id, a[1], a[2].toInt(), a[3].toInt()) // repeat tomorrow
        val label = "⏰ %02d:%02d — %s".format(a[2].toInt(), a[3].toInt(), a[1])
        val s = Intent(c, OverlayService::class.java).putExtra("label", label)
        if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(s) else c.startService(s)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) = Alarms.rescheduleAll(c)
}

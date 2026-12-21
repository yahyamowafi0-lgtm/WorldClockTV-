package com.example.worldclocktv

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.ZoneId
import java.time.ZonedDateTime

/** Alarm record stored as "id|zone|hour|minute". */
object Alarms {
    private fun prefs(c: Context) = c.getSharedPreferences("wc", Context.MODE_PRIVATE)

    fun all(c: Context): List<List<String>> =
        prefs(c).getStringSet("alarms", emptySet())!!.map { it.split("|") }.sortedBy { it[0] }

    fun add(c: Context, zone: String, h: Int, m: Int) {
        val id = (System.currentTimeMillis() % 1_000_000_000).toInt()
        val set = prefs(c).getStringSet("alarms", emptySet())!!.toMutableSet()
        set.add("$id|$zone|$h|$m")
        prefs(c).edit().putStringSet("alarms", set).apply()
        schedule(c, id, zone, h, m)
    }

    fun remove(c: Context, id: String) {
        val set = prefs(c).getStringSet("alarms", emptySet())!!.filterNot { it.startsWith("$id|") }.toSet()
        prefs(c).edit().putStringSet("alarms", set).apply()
        val am = c.getSystemService(AlarmManager::class.java)
        am.cancel(pending(c, id.toInt()))
    }

    private fun pending(c: Context, id: Int) = PendingIntent.getBroadcast(
        c, id, Intent(c, AlarmReceiver::class.java).putExtra("id", id),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    /** Next occurrence of hh:mm in the chosen zone (daily repeat is done by re-scheduling on fire). */
    fun schedule(c: Context, id: Int, zone: String, h: Int, m: Int) {
        val z = ZoneId.of(zone)
        val now = ZonedDateTime.now(z)
        var t = now.withHour(h).withMinute(m).withSecond(0).withNano(0)
        if (!t.isAfter(now)) t = t.plusDays(1)
        val pi = pending(c, id)
        c.getSystemService(AlarmManager::class.java)
            .setAlarmClock(AlarmManager.AlarmClockInfo(t.toInstant().toEpochMilli(), pi), pi)
    }

    fun rescheduleAll(c: Context) =
        all(c).forEach { schedule(c, it[0].toInt(), it[1], it[2].toInt(), it[3].toInt()) }
}

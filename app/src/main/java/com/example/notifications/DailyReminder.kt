package com.example.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import java.util.Calendar
import java.util.Locale

class DailyReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    DailyReminderScheduler.postReminderNotification(context, isTest = false)
  }
}

object DailyReminderScheduler {
  const val CHANNEL_ID = "scan2money_daily_reminder"
  const val NOTIFICATION_ID = 2026
  private const val REQUEST_CODE = 4041
  private const val ACTION_DAILY_REMINDER = "com.example.notifications.ACTION_DAILY_REMINDER"

  private val REMINDER_MESSAGES = listOf(
    "Scan today's groceries or QR promo codes to unlock your +10% ad reward share.",
    "Quick check-in: log a product barcode today and build your Scan2Money streak.",
    "New cashback & Open Food Facts scans await. Tap to open the live scanner.",
    "Turn everyday product barcodes into points and USDT (BEP-20) rewards.",
  )

  fun hasNotificationPermission(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
    return ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.POST_NOTIFICATIONS,
    ) == PackageManager.PERMISSION_GRANTED
  }

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
      val existing = manager.getNotificationChannel(CHANNEL_ID)
      if (existing == null) {
        val channel = NotificationChannel(
          CHANNEL_ID,
          "Daily Scan Reminders",
          NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
          description = "Daily reminders to scan barcodes, check rewards, and keep your streak active."
        }
        manager.createNotificationChannel(channel)
      }
    }
  }

  fun computeNextTriggerMillis(
    hour: Int,
    minute: Int,
    nowMillis: Long = System.currentTimeMillis(),
  ): Long {
    val safeHour = hour.coerceIn(0, 23)
    val safeMinute = minute.coerceIn(0, 59)
    val cal = Calendar.getInstance().apply {
      timeInMillis = nowMillis
      set(Calendar.HOUR_OF_DAY, safeHour)
      set(Calendar.MINUTE, safeMinute)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
      if (timeInMillis <= nowMillis) {
        add(Calendar.DAY_OF_YEAR, 1)
      }
    }
    return cal.timeInMillis
  }

  fun scheduleDailyReminder(
    context: Context,
    hour: Int,
    minute: Int,
  ) {
    val appCtx = context.applicationContext
    ensureChannel(appCtx)
    val triggerAtMs = computeNextTriggerMillis(hour, minute)
    runCatching {
      val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return@runCatching
      val pendingIntent = buildReminderPendingIntent(appCtx)
      alarmManager.setInexactRepeating(
        AlarmManager.RTC_WAKEUP,
        triggerAtMs,
        AlarmManager.INTERVAL_DAY,
        pendingIntent,
      )
    }
  }

  fun cancelDailyReminder(context: Context) {
    val appCtx = context.applicationContext
    runCatching {
      val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return@runCatching
      val pendingIntent = buildReminderPendingIntent(appCtx)
      alarmManager.cancel(pendingIntent)
      pendingIntent.cancel()
    }
  }

  fun sendTestReminderNotification(context: Context): Boolean =
    postReminderNotification(context, isTest = true)

  @SuppressLint("MissingPermission")
  internal fun postReminderNotification(
    context: Context,
    isTest: Boolean,
  ): Boolean {
    val appCtx = context.applicationContext
    if (!hasNotificationPermission(appCtx)) return false
    ensureChannel(appCtx)

    val launchIntent = Intent(appCtx, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val contentPendingIntent = PendingIntent.getActivity(
      appCtx,
      REQUEST_CODE + 1,
      launchIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val dayIndex = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
    val body = if (isTest) {
      "Daily reminder preview: your Scan2Money reminder notifications are active."
    } else {
      REMINDER_MESSAGES[dayIndex % REMINDER_MESSAGES.size]
    }
    val title = if (isTest) "Scan2Money Reminder Active" else "Time for Your Daily Scan"

    val notification = NotificationCompat.Builder(appCtx, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_notification_scan)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_DEFAULT)
      .setAutoCancel(true)
      .setContentIntent(contentPendingIntent)
      .build()

    return runCatching {
      NotificationManagerCompat.from(appCtx).notify(NOTIFICATION_ID, notification)
      true
    }.getOrDefault(false)
  }

  fun formatTimeLabel(hour: Int, minute: Int): String {
    val safeHour = hour.coerceIn(0, 23)
    val safeMinute = minute.coerceIn(0, 59)
    val amPm = if (safeHour >= 12) "PM" else "AM"
    val hour12 = when (val h = safeHour % 12) {
      0 -> 12
      else -> h
    }
    return String.format(Locale.US, "%d:%02d %s", hour12, safeMinute, amPm)
  }

  private fun buildReminderPendingIntent(context: Context): PendingIntent {
    val intent = Intent(context, DailyReminderReceiver::class.java).apply {
      action = ACTION_DAILY_REMINDER
    }
    return PendingIntent.getBroadcast(
      context,
      REQUEST_CODE,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }
}

package io.github.luigi.youtubesleeptimer

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.media.AudioManager
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import androidx.core.app.NotificationCompat
import java.util.Calendar

class OverlayService : Service() {

    private var overlayView: View? = null
    private var windowManager: WindowManager? = null
    private var snoozeMinutes = 5

    override fun onCreate() {
        super.onCreate()
        startForeground(NOTIFICATION_ID, buildNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        snoozeMinutes = intent?.getIntExtra(MainActivity.EXTRA_SNOOZE_MINUTES, 5) ?: 5
        // Best-effort: pause media playback
        try {
            val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            am.dispatchMediaKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_MEDIA_PAUSE))
            am.dispatchMediaKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_MEDIA_PAUSE))
        } catch (_: Exception) { }
        showOverlay()
        return START_NOT_STICKY
    }

    private fun showOverlay() {
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }

        overlayView = LayoutInflater.from(this).inflate(R.layout.overlay_warning, null)
        windowManager?.addView(overlayView, params)

        overlayView?.findViewById<TextView>(R.id.messageText)?.text =
            "Slaap nu! Je hebt 20 minuten gekeken.\nSleep now! You've watched for 20 minutes.\n\nPut your phone down and charge it."

        overlayView?.findViewById<Button>(R.id.snooze5Button)?.setOnClickListener {
            scheduleSnooze(5)
            removeOverlay()
            stopSelf()
        }

        overlayView?.findViewById<Button>(R.id.snooze10Button)?.setOnClickListener {
            scheduleSnooze(10)
            removeOverlay()
            stopSelf()
        }

        overlayView?.findViewById<Button>(R.id.dismissButton)?.setOnLongClickListener {
            removeOverlay()
            stopSelf()
            true
        }
    }

    private fun scheduleSnooze(minutes: Int) {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, TimerAlarmReceiver::class.java).apply {
            putExtra(MainActivity.EXTRA_TIMER_MINUTES, minutes)
            putExtra(MainActivity.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            this, 2, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerAt = System.currentTimeMillis() + minutes * 60 * 1000L
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
    }

    private fun removeOverlay() {
        overlayView?.let { windowManager?.removeView(it) }
        overlayView = null
    }

    override fun onDestroy() {
        removeOverlay()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): android.os.IBinder? = null

    private fun buildNotification(): Notification {
        val channel = NotificationChannel(
            CHANNEL_ID, "Sleep Timer", NotificationManager.IMPORTANCE_LOW
        )
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
            .createNotificationChannel(channel)

        val snooze5Intent = PendingIntent.getBroadcast(
            this, 3, Intent(this, TimerAlarmReceiver::class.java).apply {
                putExtra(MainActivity.EXTRA_TIMER_MINUTES, 5)
                putExtra(MainActivity.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
            }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val snooze10Intent = PendingIntent.getBroadcast(
            this, 4, Intent(this, TimerAlarmReceiver::class.java).apply {
                putExtra(MainActivity.EXTRA_TIMER_MINUTES, 10)
                putExtra(MainActivity.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
            }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Sleep Timer — Time's up!")
            .setContentText("Slaap nu! Put your phone down and charge it.")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setOngoing(true)
            .addAction(0, "Snooze 5 min", snooze5Intent)
            .addAction(0, "Snooze 10 min", snooze10Intent)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "sleep_timer"
        private const val NOTIFICATION_ID = 1
    }
}
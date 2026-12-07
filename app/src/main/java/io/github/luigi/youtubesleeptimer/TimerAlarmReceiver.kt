package io.github.luigi.youtubesleeptimer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class TimerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val serviceIntent = Intent(context, OverlayService::class.java).apply {
            putExtra(MainActivity.EXTRA_TIMER_MINUTES, intent.getIntExtra(MainActivity.EXTRA_TIMER_MINUTES, 20))
            putExtra(MainActivity.EXTRA_SNOOZE_MINUTES, intent.getIntExtra(MainActivity.EXTRA_SNOOZE_MINUTES, 5))
        }
        context.startForegroundService(serviceIntent)
    }
}
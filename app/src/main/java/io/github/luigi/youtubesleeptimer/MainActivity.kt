package io.github.luigi.youtubesleeptimer

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.util.Calendar

class MainActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_TIMER_MINUTES = "timer_minutes"
        const val EXTRA_SNOOZE_MINUTES = "snooze_minutes"
        const val PREFS_NAME = "yst_prefs"
        const val KEY_TIMER_MINUTES = "timer_minutes"
        const val KEY_SNOOZE_MINUTES = "snooze_minutes"
        const val KEY_SELECTED_URL = "selected_url"
        const val KEY_SCHEDULES = "schedules_json"
    }

    private val youtubers = listOf(
        YouTuber("MrCreeps", "https://www.youtube.com/@MrCreeps",
            "https://www.youtube.com/@MrCreeps/search?query=sleep+stories", R.drawable.avatar_mrcreeps),
        YouTuber("Lighthouse Horror", "https://www.youtube.com/@LighthouseHorror",
            "https://www.youtube.com/@LighthouseHorror/search?query=sleep+stories", R.drawable.avatar_lighthouse),
        YouTuber("CreepsMcPasta", "https://www.youtube.com/@CreepsMcPasta",
            "https://www.youtube.com/@CreepsMcPasta/search?query=sleep+stories", R.drawable.avatar_creepsmcpasta),
        YouTuber("LetsRead", "https://www.youtube.com/@LetsReadPodcast",
            "https://www.youtube.com/@LetsReadPodcast/search?query=sleep+stories", R.drawable.avatar_letsread),
        YouTuber("MrNightmare", "https://www.youtube.com/@mrnightmare",
            "https://www.youtube.com/@mrnightmare/search?query=sleep+stories", R.drawable.avatar_mrnightmare)
    )

    private var selectedYouTubers: List<YouTuber> = emptyList()
    private lateinit var adapter: YouTuberAdapter
    private var schedules: MutableList<Schedule> = mutableListOf()
    private lateinit var scheduleListText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val urlField = findViewById<EditText>(R.id.urlField)
        val timerField = findViewById<EditText>(R.id.timerField)
        val snoozeField = findViewById<EditText>(R.id.snoozeField)
        val startButton = findViewById<Button>(R.id.startButton)
        val scheduleButton = findViewById<Button>(R.id.scheduleButton)
        val addScheduleButton = findViewById<Button>(R.id.addScheduleButton)
        val recyclerView = findViewById<RecyclerView>(R.id.youtuberList)
        scheduleListText = findViewById(R.id.scheduleListText)

        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        timerField.setText(prefs.getInt(KEY_TIMER_MINUTES, 20).toString())
        snoozeField.setText(prefs.getInt(KEY_SNOOZE_MINUTES, 5).toString())
        urlField.setText(prefs.getString(KEY_SELECTED_URL, ""))

        // Load schedules
        try {
            val json = prefs.getString(KEY_SCHEDULES, "[]") ?: "[]"
            schedules = Schedule.listFromJson(json)
        } catch (_: Exception) {
            schedules = mutableListOf()
        }
        updateScheduleList()

        adapter = YouTuberAdapter(youtubers) { selected ->
            selectedYouTubers = selected
        }
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter
        recyclerView.isNestedScrollingEnabled = false

        startButton.setOnClickListener {
            val pool = if (selectedYouTubers.isNotEmpty()) selectedYouTubers else youtubers
            val url = urlField.text.toString().trim().ifEmpty {
                pool.random().searchUrl
            }
            val minutes = timerField.text.toString().toIntOrNull() ?: 20
            val snooze = snoozeField.text.toString().toIntOrNull() ?: 5

            if (!checkPermissions()) return@setOnClickListener

            prefs.edit()
                .putString(KEY_SELECTED_URL, url)
                .putInt(KEY_TIMER_MINUTES, minutes)
                .putInt(KEY_SNOOZE_MINUTES, snooze)
                .apply()

            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            // Activate PlugNap bedtime mode if installed
            try {
                sendBroadcast(Intent("io.github.georg912.plugnap.ACTION_ACTIVATE").apply {
                    setPackage("io.github.georg912.plugnap")
                })
            } catch (_: Exception) { }
            scheduleTimer(minutes, snooze)
            val name = if (selectedYouTubers.isNotEmpty()) "Selected pool (${selectedYouTubers.size})" else "All"
            Toast.makeText(this, "Timer: $minutes min. Pool: $name. Snooze: $snooze min", Toast.LENGTH_SHORT).show()
            finish()
        }

        scheduleButton.setOnClickListener {
            val cal = Calendar.getInstance()
            TimePickerDialog(this, { _, hour, minute ->
                val pool = if (selectedYouTubers.isNotEmpty()) selectedYouTubers else youtubers
                val url = urlField.text.toString().trim().ifEmpty {
                    pool.random().searchUrl
                }
                val minutes = timerField.text.toString().toIntOrNull() ?: 20
                val snooze = snoozeField.text.toString().toIntOrNull() ?: 5

                if (!checkPermissions()) return@TimePickerDialog

                prefs.edit()
                    .putString(KEY_SELECTED_URL, url)
                    .putInt(KEY_TIMER_MINUTES, minutes)
                    .putInt(KEY_SNOOZE_MINUTES, snooze)
                    .apply()

                scheduleAtTime(hour, minute, minutes, snooze)
                Toast.makeText(this, "Scheduled for $hour:$minute. Timer: $minutes min.", Toast.LENGTH_SHORT).show()
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show()
        }

        addScheduleButton.setOnClickListener {
            showScheduleDialog(prefs)
        }
    }

    private fun showScheduleDialog(prefs: android.content.SharedPreferences) {
        val view = layoutInflater.inflate(R.layout.dialog_schedule, null)
        val hourField = view.findViewById<EditText>(R.id.schedHour)
        val minuteField = view.findViewById<EditText>(R.id.schedMinute)
        val timerField = view.findViewById<EditText>(R.id.schedTimer)
        val snoozeField = view.findViewById<EditText>(R.id.schedSnooze)
        val allDaysCheck = view.findViewById<android.widget.CheckBox>(R.id.allDaysCheck)

        val dayChecks = listOf(
            view.findViewById<android.widget.CheckBox>(R.id.daySun),
            view.findViewById<android.widget.CheckBox>(R.id.dayMon),
            view.findViewById<android.widget.CheckBox>(R.id.dayTue),
            view.findViewById<android.widget.CheckBox>(R.id.dayWed),
            view.findViewById<android.widget.CheckBox>(R.id.dayThu),
            view.findViewById<android.widget.CheckBox>(R.id.dayFri),
            view.findViewById<android.widget.CheckBox>(R.id.daySat)
        )

        val cal = Calendar.getInstance()
        hourField.setText(cal.get(Calendar.HOUR_OF_DAY).toString())
        minuteField.setText(cal.get(Calendar.MINUTE).toString())
        timerField.setText("20")
        snoozeField.setText("5")

        AlertDialog.Builder(this)
            .setTitle("New Schedule")
            .setView(view)
            .setPositiveButton("Save") { _, _ ->
                val hour = hourField.text.toString().toIntOrNull() ?: 22
                val minute = minuteField.text.toString().toIntOrNull() ?: 0
                val timer = timerField.text.toString().toIntOrNull() ?: 20
                val snooze = snoozeField.text.toString().toIntOrNull() ?: 5
                val allDays = allDaysCheck.isChecked
                val days = if (allDays) emptySet() else dayChecks.mapIndexedNotNull { i, cb ->
                    if (cb.isChecked) i + 1 else null // Calendar.DAY_OF_WEEK: 1=Sun
                }.toSet()

                val schedule = Schedule(
                    hour = hour, minute = minute, days = days,
                    timerMinutes = timer, snoozeMinutes = snooze
                )
                schedules.add(schedule)
                prefs.edit().putString(KEY_SCHEDULES, Schedule.listToJson(schedules)).apply()
                scheduleAlarm(schedule)
                updateScheduleList()
                Toast.makeText(this, "Schedule saved: ${hour}:${minute} ${schedule.dayLabel()}", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun updateScheduleList() {
        if (schedules.isEmpty()) {
            scheduleListText.text = "No schedules"
        } else {
            scheduleListText.text = schedules.joinToString("\n") { s ->
                "${s.hour}:${String.format("%02d", s.minute)} — ${s.dayLabel()} — ${s.timerMinutes}min (snooze ${s.snoozeMinutes}min)"
            }
        }
    }

    private fun scheduleAlarm(schedule: Schedule) {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, TimerAlarmReceiver::class.java).apply {
            putExtra(EXTRA_TIMER_MINUTES, schedule.timerMinutes)
            putExtra(EXTRA_SNOOZE_MINUTES, schedule.snoozeMinutes)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            this, schedule.id.toInt(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, schedule.hour)
            set(Calendar.MINUTE, schedule.minute)
            set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pendingIntent)
    }

    private fun checkPermissions(): Boolean {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Grant overlay permission first", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            return false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = getSystemService(Context.ALARM_SERVICE) as AlarmManager
            if (!am.canScheduleExactAlarms()) {
                Toast.makeText(this, "Grant exact alarm permission", Toast.LENGTH_LONG).show()
                startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                return false
            }
        }
        return true
    }

    private fun scheduleTimer(minutes: Int, snooze: Int) {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, TimerAlarmReceiver::class.java).apply {
            putExtra(EXTRA_TIMER_MINUTES, minutes)
            putExtra(EXTRA_SNOOZE_MINUTES, snooze)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerAt = System.currentTimeMillis() + minutes * 60 * 1000L
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
    }

    private fun scheduleAtTime(hour: Int, minute: Int, timerMinutes: Int, snooze: Int) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, TimerAlarmReceiver::class.java).apply {
            putExtra(EXTRA_TIMER_MINUTES, timerMinutes)
            putExtra(EXTRA_SNOOZE_MINUTES, snooze)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            this, 1, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pendingIntent)
    }
}
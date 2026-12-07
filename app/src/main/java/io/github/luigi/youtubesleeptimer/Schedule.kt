package io.github.luigi.youtubesleeptimer

import java.util.Calendar
import org.json.JSONArray
import org.json.JSONObject

data class Schedule(
    val id: Long = System.currentTimeMillis(),
    val hour: Int,
    val minute: Int,
    val days: Set<Int>, // Calendar.DAY_OF_WEEK values (1=Sunday..7=Saturday), empty = every day
    val timerMinutes: Int = 20,
    val snoozeMinutes: Int = 5,
    val youtuberIndex: Int = -1, // -1 = random from all
    val enabled: Boolean = true
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("hour", hour)
        put("minute", minute)
        put("days", JSONArray(days.toList()))
        put("timerMinutes", timerMinutes)
        put("snoozeMinutes", snoozeMinutes)
        put("youtuberIndex", youtuberIndex)
        put("enabled", enabled)
    }

    companion object {
        fun fromJson(json: JSONObject): Schedule = Schedule(
            id = json.getLong("id"),
            hour = json.getInt("hour"),
            minute = json.getInt("minute"),
            days = (0 until json.getJSONArray("days").length()).map {
                json.getJSONArray("days").getInt(it)
            }.toSet(),
            timerMinutes = json.optInt("timerMinutes", 20),
            snoozeMinutes = json.optInt("snoozeMinutes", 5),
            youtuberIndex = json.optInt("youtuberIndex", -1),
            enabled = json.optBoolean("enabled", true)
        )

        fun listToJson(schedules: List<Schedule>): String {
            val arr = JSONArray()
            schedules.forEach { arr.put(it.toJson()) }
            return arr.toString()
        }

        fun listFromJson(json: String): MutableList<Schedule> {
            val arr = JSONArray(json)
            return (0 until arr.length()).map { fromJson(arr.getJSONObject(it)) }.toMutableList()
        }
    }

    fun dayLabel(): String = if (days.isEmpty()) "Every day" else
        days.sorted().map { dayName(it) }.joinToString(", ")

    private fun dayName(d: Int): String = when (d) {
        Calendar.SUNDAY -> "Sun"
        Calendar.MONDAY -> "Mon"
        Calendar.TUESDAY -> "Tue"
        Calendar.WEDNESDAY -> "Wed"
        Calendar.THURSDAY -> "Thu"
        Calendar.FRIDAY -> "Fri"
        Calendar.SATURDAY -> "Sat"
        else -> "?"
    }
}
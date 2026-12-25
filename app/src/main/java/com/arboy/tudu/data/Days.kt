package com.arboy.tudu.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/** Calendar days as UTC midnight millis, the same format MaterialDatePicker uses. */
object Days {
    const val DAY = 24 * 60 * 60 * 1000L
    private val utc = TimeZone.getTimeZone("UTC")

    fun today(now: Calendar = Calendar.getInstance()): Long = Calendar.getInstance(utc).apply {
        clear()
        set(now[Calendar.YEAR], now[Calendar.MONTH], now[Calendar.DAY_OF_MONTH])
    }.timeInMillis

    fun format(day: Long, pattern: String, locale: Locale = Locale.getDefault()): String =
        SimpleDateFormat(pattern, locale).apply { timeZone = utc }.format(day)
}

package com.arboy.tudu.ui

import android.content.Context
import android.text.format.DateFormat
import com.arboy.tudu.R
import com.arboy.tudu.data.Days
import java.util.Locale

fun Context.dueLabel(day: Long, today: Long): String = when (day) {
    today - Days.DAY -> getString(R.string.yesterday)
    today -> getString(R.string.today)
    today + Days.DAY -> getString(R.string.tomorrow)
    else -> {
        val locale = Locale.getDefault()
        val sameYear = Days.format(day, "yyyy") == Days.format(today, "yyyy")
        val skeleton = if (sameYear) "EEEdMMM" else "dMMMyyyy"
        Days.format(day, DateFormat.getBestDateTimePattern(locale, skeleton), locale)
    }
}

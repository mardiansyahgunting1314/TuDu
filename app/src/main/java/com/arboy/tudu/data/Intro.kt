package com.arboy.tudu.data

import android.content.Context
import androidx.core.content.edit

/** Remembers that the introduction has been shown, so it only appears once. */
class Intro(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("intro", Context.MODE_PRIVATE)

    var seen: Boolean
        get() = prefs.getBoolean("seen", false)
        set(value) = prefs.edit { putBoolean("seen", value) }
}

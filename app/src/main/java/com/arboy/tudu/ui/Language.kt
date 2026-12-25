package com.arboy.tudu.ui

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.arboy.tudu.R
import com.arboy.tudu.databinding.ViewLanguageBinding

/** Until something is picked, the app follows the phone's language. AppCompat stores the choice. */
fun ViewLanguageBinding.setUp() {
    // Each translation names its own language, so this is always the one on screen.
    val current = root.context.getString(R.string.language_tag)
    root.check(if (current == "id") R.id.indonesian else R.id.english)
    indonesian.setOnClickListener { choose("id", current) }
    english.setOnClickListener { choose("en", current) }
}

private fun choose(tag: String, current: String) {
    if (tag != current) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
    }
}

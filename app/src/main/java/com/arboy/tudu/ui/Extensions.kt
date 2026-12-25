package com.arboy.tudu.ui

import androidx.core.widget.doAfterTextChanged
import com.google.android.material.textfield.TextInputLayout

val TextInputLayout.text: String get() = editText?.text?.toString().orEmpty()

/** Also gives back the space under the field once the error is gone. */
fun TextInputLayout.clearErrorOnEdit() {
    editText?.doAfterTextChanged { if (error != null) isErrorEnabled = false }
}

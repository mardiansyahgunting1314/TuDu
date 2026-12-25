package com.arboy.tudu.ui

import android.app.Dialog
import android.os.Bundle
import androidx.fragment.app.DialogFragment
import com.arboy.tudu.R
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/** Asks before [TaskEditorSheet] throws away what was typed. A fragment, so it survives rotation. */
class DiscardDialog : DialogFragment() {
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog =
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.discard_title)
            .setMessage(R.string.discard_message)
            .setNegativeButton(R.string.keep_editing, null)
            .setPositiveButton(R.string.discard) { _, _ ->
                (parentFragment as? TaskEditorSheet)?.dismiss()
            }
            .create()
}

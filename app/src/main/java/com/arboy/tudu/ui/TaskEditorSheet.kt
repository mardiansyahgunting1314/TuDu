package com.arboy.tudu.ui

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager.LayoutParams
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.arboy.tudu.HomeActivity
import com.arboy.tudu.R
import com.arboy.tudu.data.Days
import com.arboy.tudu.data.Priority
import com.arboy.tudu.data.Task
import com.arboy.tudu.databinding.SheetTaskBinding
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.datepicker.MaterialDatePicker
import kotlinx.coroutines.launch

/** Creates a task, or edits one when opened with an id. */
class TaskEditorSheet : BottomSheetDialogFragment() {
    private val viewModel: TaskViewModel by activityViewModels()
    private var _binding: SheetTaskBinding? = null
    private val binding get() = _binding!!

    private val taskId: Long get() = arguments?.getLong(ARG_ID) ?: 0L
    private var original: Task? = null
    private var dueDay: Long? = null

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog =
        object : BottomSheetDialog(requireContext(), theme) {
            /** Swiping down, tapping outside and Back all end up here. */
            override fun cancel() {
                if (!hasChanges()) return super.cancel()
                behavior.state = BottomSheetBehavior.STATE_EXPANDED // a swipe has already hidden it
                confirmDiscard()
            }
        }.apply {
            behavior.state = BottomSheetBehavior.STATE_EXPANDED
            behavior.skipCollapsed = true
        }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View = SheetTaskBinding.inflate(inflater, container, false).also { _binding = it }.root

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val editing = taskId != 0L
        binding.heading.setText(if (editing) R.string.edit_task else R.string.new_task)
        binding.deleteButton.isVisible = editing
        binding.saveButton.isEnabled = !editing
        binding.titleField.clearErrorOnEdit()

        if (savedInstanceState != null) {
            dueDay = savedInstanceState.getLong(STATE_DUE, NONE).takeIf { it != NONE }
        }
        showDueDay()

        if (editing) {
            viewLifecycleOwner.lifecycleScope.launch {
                val task = viewModel.find(taskId) ?: return@launch dismiss()
                original = task
                if (savedInstanceState == null) fill(task)
                binding.saveButton.isEnabled = true
            }
        } else if (savedInstanceState == null) {
            binding.titleInput.requestFocus()
            dialog?.window?.setSoftInputMode(
                LayoutParams.SOFT_INPUT_ADJUST_RESIZE or LayoutParams.SOFT_INPUT_STATE_VISIBLE
            )
        }

        binding.todayChip.setOnClickListener { toggleDueDay(Days.today()) }
        binding.tomorrowChip.setOnClickListener { toggleDueDay(Days.today() + Days.DAY) }
        binding.pickChip.setOnClickListener {
            showDueDay() // undo the chip's own toggle until a date is actually picked
            pickDate()
        }
        binding.pickChip.setOnCloseIconClickListener { toggleDueDay(null) }
        reconnectDatePicker()

        binding.saveButton.setOnClickListener { save() }
        binding.titleInput.setOnEditorActionListener { _, _, _ ->
            if (binding.saveButton.isEnabled) save()
            true
        }
        binding.deleteButton.setOnClickListener {
            original?.let { (activity as? HomeActivity)?.deleteWithUndo(it) }
            dismiss()
        }
    }

    private fun fill(task: Task) {
        binding.titleInput.setText(task.title)
        binding.notesInput.setText(task.notes)
        binding.priorityGroup.check(
            when (task.priority) {
                Priority.LOW -> R.id.priority_low
                Priority.MEDIUM -> R.id.priority_medium
                Priority.HIGH -> R.id.priority_high
            }
        )
        dueDay = task.dueDay
        showDueDay()
    }

    private fun toggleDueDay(day: Long?) {
        dueDay = if (dueDay == day) null else day
        showDueDay()
    }

    private fun showDueDay() {
        val today = Days.today()
        val custom = dueDay?.takeIf { it != today && it != today + Days.DAY }
        binding.todayChip.isChecked = dueDay == today
        binding.tomorrowChip.isChecked = dueDay == today + Days.DAY
        binding.pickChip.isChecked = custom != null
        binding.pickChip.isCloseIconVisible = custom != null
        binding.pickChip.text =
            custom?.let { requireContext().dueLabel(it, today) } ?: getString(R.string.pick_date)
    }

    private fun pickDate() {
        if (childFragmentManager.findFragmentByTag(TAG_PICKER) != null) return
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(R.string.due_date)
            .setSelection(dueDay ?: Days.today())
            .build()
        listenTo(picker)
        picker.show(childFragmentManager, TAG_PICKER)
    }

    /** After a rotation the picker is recreated without its listener. */
    @Suppress("UNCHECKED_CAST")
    private fun reconnectDatePicker() {
        (childFragmentManager.findFragmentByTag(TAG_PICKER) as? MaterialDatePicker<Long>)
            ?.let(::listenTo)
    }

    private fun listenTo(picker: MaterialDatePicker<Long>) {
        picker.addOnPositiveButtonClickListener {
            dueDay = it
            showDueDay()
        }
    }

    private fun draft(base: Task) = base.copy(
        title = binding.titleField.text.trim(),
        notes = binding.notesField.text.trim(),
        dueDay = dueDay,
        priority = when (binding.priorityGroup.checkedButtonId) {
            R.id.priority_low -> Priority.LOW
            R.id.priority_high -> Priority.HIGH
            else -> Priority.MEDIUM
        }
    )

    private fun hasChanges(): Boolean {
        if (_binding == null) return false
        val before = original ?: if (taskId == 0L) Task(title = "") else return false
        return draft(before) != before
    }

    private fun confirmDiscard() {
        if (childFragmentManager.isStateSaved ||
            childFragmentManager.findFragmentByTag(TAG_DISCARD) != null) return
        DiscardDialog().show(childFragmentManager, TAG_DISCARD)
    }

    private fun save() {
        val task = draft(original ?: Task(title = ""))
        if (task.title.isEmpty()) {
            binding.titleField.error = getString(R.string.error_title)
            binding.titleInput.requestFocus()
            return
        }
        if (original == null) {
            viewModel.create(task.title, task.notes, task.dueDay, task.priority)
        } else {
            viewModel.save(task)
        }
        dismiss()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(STATE_DUE, dueDay ?: NONE)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val TAG = "task_editor"
        private const val TAG_PICKER = "date_picker"
        const val TAG_DISCARD = "discard"
        private const val ARG_ID = "id"
        private const val STATE_DUE = "due"
        private const val NONE = Long.MIN_VALUE

        fun newInstance(taskId: Long = 0L) = TaskEditorSheet().apply {
            arguments = bundleOf(ARG_ID to taskId)
        }
    }
}

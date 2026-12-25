package com.arboy.tudu.ui

import android.content.res.ColorStateList
import android.graphics.Paint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.arboy.tudu.R
import com.arboy.tudu.data.Days
import com.arboy.tudu.data.Priority
import com.arboy.tudu.data.Row
import com.arboy.tudu.data.Section
import com.arboy.tudu.data.Task
import com.arboy.tudu.databinding.ItemHeaderBinding
import com.arboy.tudu.databinding.ItemTaskBinding
import com.google.android.material.color.MaterialColors

class TaskAdapter(
    private val onClick: (Task) -> Unit,
    private val onDoneChange: (Task, Boolean) -> Unit
) : ListAdapter<Row, RecyclerView.ViewHolder>(Diff) {

    fun taskAt(position: Int): Task? = (currentList.getOrNull(position) as? Row.Item)?.task

    override fun getItemViewType(position: Int) =
        if (getItem(position) is Row.Header) HEADER else ITEM

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == HEADER) {
            HeaderHolder(ItemHeaderBinding.inflate(inflater, parent, false))
        } else {
            TaskHolder(ItemTaskBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = getItem(position)) {
            is Row.Header -> (holder as HeaderHolder).bind(row)
            is Row.Item -> (holder as TaskHolder).bind(row)
        }
    }

    class HeaderHolder(private val binding: ItemHeaderBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(row: Row.Header) {
            val title = when (row.section) {
                Section.OVERDUE -> R.string.section_overdue
                Section.TODAY -> R.string.today
                Section.UPCOMING -> R.string.section_upcoming
                Section.NO_DATE -> R.string.section_no_date
                Section.DONE -> R.string.section_done
            }
            binding.title.setText(title)
            binding.count.text = row.count.toString()
        }
    }

    inner class TaskHolder(private val binding: ItemTaskBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(row: Row.Item) = with(binding) {
            val task = row.task
            val context = root.context

            title.text = task.title
            title.paintFlags = if (task.isDone) {
                title.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            } else {
                title.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
            }
            title.alpha = if (task.isDone) 0.6f else 1f
            notes.isVisible = task.notes.isNotBlank()
            notes.text = task.notes

            due.isVisible = task.dueDay != null
            task.dueDay?.let { due.text = context.dueLabel(it, Days.today()) }
            val dueColor = MaterialColors.getColor(
                due,
                if (row.section == Section.OVERDUE) com.google.android.material.R.attr.colorError
                else com.google.android.material.R.attr.colorOnSurfaceVariant
            )
            due.setTextColor(dueColor)
            due.compoundDrawableTintList = ColorStateList.valueOf(dueColor)

            val (label, color) = when (task.priority) {
                Priority.HIGH -> R.string.priority_high to R.color.priority_high
                Priority.MEDIUM -> R.string.priority_medium to R.color.priority_medium
                Priority.LOW -> R.string.priority_low to R.color.priority_low
            }
            priority.setText(label)
            priority.compoundDrawableTintList =
                ColorStateList.valueOf(context.getColor(color))

            // Clear first: recycled rows would otherwise report a change for the wrong task.
            checkbox.setOnCheckedChangeListener(null)
            checkbox.isChecked = task.isDone
            checkbox.contentDescription = context.getString(R.string.mark_done, task.title)
            checkbox.setOnCheckedChangeListener { _, checked -> onDoneChange(task, checked) }
            root.setOnClickListener { onClick(task) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<Row>() {
        override fun areItemsTheSame(old: Row, new: Row) = when {
            old is Row.Header && new is Row.Header -> old.section == new.section
            old is Row.Item && new is Row.Item -> old.task.id == new.task.id
            else -> false
        }

        override fun areContentsTheSame(old: Row, new: Row) = old == new
    }

    private companion object {
        const val HEADER = 0
        const val ITEM = 1
    }
}

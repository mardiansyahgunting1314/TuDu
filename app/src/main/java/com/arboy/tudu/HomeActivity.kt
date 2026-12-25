package com.arboy.tudu

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.PopupMenu
import androidx.core.os.ConfigurationCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.ItemTouchHelper
import com.arboy.tudu.data.Filter
import com.arboy.tudu.data.Task
import com.arboy.tudu.databinding.ActivityHomeBinding
import com.arboy.tudu.ui.HomeState
import com.arboy.tudu.ui.SwipeToDelete
import com.arboy.tudu.ui.TaskAdapter
import com.arboy.tudu.ui.TaskEditorSheet
import com.arboy.tudu.ui.TaskViewModel
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

class HomeActivity : AppCompatActivity() {
    private val viewModel: TaskViewModel by viewModels()
    private lateinit var binding: ActivityHomeBinding
    private lateinit var adapter: TaskAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Dates follow the language chosen in the app, also on Android 12 and older.
        ConfigurationCompat.getLocales(resources.configuration)[0]?.let(Locale::setDefault)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = TaskAdapter(
            onClick = { openEditor(it.id) },
            onDoneChange = viewModel::setDone
        )
        val columns = resources.getInteger(R.integer.task_columns)
        binding.list.layoutManager = GridLayoutManager(this, columns).apply {
            spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                override fun getSpanSize(position: Int) =
                    if (adapter.taskAt(position) == null) columns else 1 // headers fill the row
            }
        }
        binding.list.adapter = adapter
        ItemTouchHelper(SwipeToDelete(this) { position ->
            adapter.taskAt(position)?.let(::deleteWithUndo)
        }).attachToRecyclerView(binding.list)

        binding.addButton.setOnClickListener { openEditor() }
        binding.header.menuButton.setOnClickListener { showMenu() }
        binding.filterBar.searchInput.doAfterTextChanged { viewModel.setQuery(it?.toString().orEmpty()) }
        binding.filterBar.chipRow.filters.root.setOnCheckedStateChangeListener { _, ids ->
            viewModel.setFilter(
                when (ids.firstOrNull()) {
                    R.id.filter_today -> Filter.TODAY
                    R.id.filter_upcoming -> Filter.UPCOMING
                    R.id.filter_done -> Filter.DONE
                    else -> Filter.ALL
                }
            )
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state -> state?.let(::render) }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshToday()
        showGreeting()
    }

    private fun showGreeting() {
        binding.header.greeting.setText(
            when (Calendar.getInstance()[Calendar.HOUR_OF_DAY]) {
                in 4..10 -> R.string.greeting_morning
                in 11..14 -> R.string.greeting_midday
                in 15..17 -> R.string.greeting_afternoon
                else -> R.string.greeting_evening
            }
        )
    }

    private fun render(state: HomeState) {
        adapter.submitList(state.rows)

        binding.header.progressTitle.text = when {
            state.total == 0 -> getString(R.string.progress_none)
            state.done == state.total -> getString(R.string.progress_all_done)
            else -> getString(R.string.progress_count, state.done, state.total)
        }
        val percent = if (state.total == 0) 0 else state.done * 100 / state.total
        binding.header.progressPercent.text = getString(R.string.percent, percent)
        binding.header.progressBar.setProgressCompat(percent, true)

        val empty = state.rows.isEmpty()
        binding.list.isVisible = !empty
        binding.empty.root.isVisible = empty
        if (empty) {
            val (title, message) = when {
                state.searching -> R.string.empty_search_title to R.string.empty_search_message
                state.filter == Filter.DONE ->
                    R.string.empty_done_title to R.string.empty_done_message
                state.filter == Filter.TODAY ->
                    R.string.empty_today_title to R.string.empty_today_message
                state.filter == Filter.UPCOMING ->
                    R.string.empty_upcoming_title to R.string.empty_upcoming_message
                else -> R.string.empty_all_title to R.string.empty_all_message
            }
            binding.empty.emptyTitle.setText(title)
            binding.empty.emptyMessage.setText(message)
        }
    }

    private fun openEditor(taskId: Long = 0L) {
        if (supportFragmentManager.findFragmentByTag(TaskEditorSheet.TAG) != null) return
        TaskEditorSheet.newInstance(taskId).show(supportFragmentManager, TaskEditorSheet.TAG)
    }

    fun deleteWithUndo(task: Task) {
        viewModel.delete(task)
        Snackbar.make(binding.root, R.string.task_deleted, Snackbar.LENGTH_LONG)
            .setAnchorView(binding.addButton)
            .setAction(R.string.undo) { viewModel.save(task) }
            .show()
    }

    private fun showMenu() {
        PopupMenu(this, binding.header.menuButton).apply {
            inflate(R.menu.home)
            menu.findItem(R.id.action_clear).isEnabled = (viewModel.state.value?.done ?: 0) > 0
            setOnMenuItemClickListener {
                when (it.itemId) {
                    R.id.action_clear -> confirmClear()
                    R.id.action_about ->
                        startActivity(Intent(this@HomeActivity, AboutActivity::class.java))
                }
                true
            }
        }.show()
    }

    private fun confirmClear() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.clear_done)
            .setMessage(R.string.clear_done_message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete) { _, _ -> viewModel.clearCompleted() }
            .show()
    }
}

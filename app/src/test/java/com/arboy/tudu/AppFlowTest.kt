package com.arboy.tudu

import android.Manifest
import android.app.Activity
import android.app.Application
import android.content.pm.PackageManager
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import android.widget.CheckBox
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.DialogFragment
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.arboy.tudu.data.AppDatabase
import com.arboy.tudu.data.Days
import com.arboy.tudu.data.Intro
import com.arboy.tudu.data.Priority
import com.arboy.tudu.data.Task
import com.arboy.tudu.ui.TaskEditorSheet
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.Duration

/** Drives the real screens. Pictures of them are written to app/build/screenshots. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "in-w411dp-h891dp-xhdpi")
class AppFlowTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()
    private val dao get() = AppDatabase.get(app).tasks()

    @After
    fun closeDatabase() {
        AppDatabase.get(app).close()
        AppDatabase::class.java.getDeclaredField("instance")
            .apply { isAccessible = true }.set(null, null)
        app.deleteDatabase("tudu.db")
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun waitFor(what: String, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + 20_000
        while (!condition()) {
            check(System.currentTimeMillis() < end) { "Timed out waiting for $what" }
            idle()
            Thread.sleep(20)
        }
        idle()
    }

    private fun tasks() = runBlocking { dao.observe().first() }

    private fun shoot(view: View, name: String) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1)) // let animations finish
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        File("build/screenshots").apply { mkdirs() }.resolve("$name.png").outputStream()
            .use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun Activity.type(id: Int, value: String) = findViewById<TextView>(id).setText(value)

    private fun nextActivity(from: Activity) = shadowOf(from).nextStartedActivity?.component?.className

    private fun seed() = runBlocking {
        val today = Days.today()
        listOf(
            Task(title = "Bayar tagihan listrik", dueDay = today - Days.DAY, priority = Priority.HIGH),
            Task(title = "Kirim laporan mingguan", notes = "Lampirkan grafik penjualan", dueDay = today, priority = Priority.HIGH),
            Task(title = "Belanja bulanan", notes = "Susu, telur, roti", dueDay = today),
            Task(title = "Servis motor", dueDay = today + 4 * Days.DAY, priority = Priority.LOW),
            Task(title = "Olahraga pagi", completedAt = 1)
        ).forEach { dao.save(it) }
    }

    @Test
    fun `intro is shown once`() {
        ActivityScenario.launch(MainActivity::class.java).onActivity {
            shoot(it.window.decorView, "intro")
            it.findViewById<View>(R.id.start_button).performClick()
            assertEquals(HomeActivity::class.java.name, nextActivity(it))
        }
        assertTrue(Intro(app).seen)
        val second = Robolectric.buildActivity(MainActivity::class.java).create().get()
        assertTrue(second.isFinishing)
        assertEquals(HomeActivity::class.java.name, nextActivity(second))
    }

    @Test
    fun `about credits the author and links to GitHub without internet permission`() {
        ActivityScenario.launch(AboutActivity::class.java).onActivity {
            shoot(it.window.decorView, "about")
            val note = it.findViewById<TextView>(R.id.backup_note)
            assertTrue(note.isShown && "akun Google" in note.text)
            it.findViewById<View>(R.id.github_button).performClick()
            assertEquals(
                "https://github.com/mardiansyahgunting1314",
                shadowOf(it).nextStartedActivity.dataString
            )
        }
        val permissions = app.packageManager
            .getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS)
            .requestedPermissions.orEmpty()
        assertFalse(Manifest.permission.INTERNET in permissions)
    }

    @Test
    fun `tasks from the version with accounts are kept`() {
        val file = app.getDatabasePath("tudu.db").apply { parentFile!!.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use {
            it.execSQL("CREATE TABLE tasks (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, owner TEXT NOT NULL, title TEXT NOT NULL, notes TEXT NOT NULL, dueDay INTEGER, priority TEXT NOT NULL, createdAt INTEGER NOT NULL, completedAt INTEGER)")
            it.execSQL("CREATE INDEX index_tasks_owner ON tasks (owner)")
            it.execSQL("CREATE TABLE users (email TEXT NOT NULL, name TEXT NOT NULL, salt TEXT NOT NULL, passwordHash TEXT NOT NULL, PRIMARY KEY(email))")
            it.execSQL("INSERT INTO tasks VALUES (3, 'guest', 'Satu', 'n', 86400000, 'HIGH', 7, NULL)")
            it.execSQL("INSERT INTO tasks VALUES (4, 'a@b.co', 'Dua', '', NULL, 'LOW', 8, 9)")
            it.version = 1
        }
        assertEquals(
            listOf(
                Task(3, "Satu", "n", 86400000, Priority.HIGH, 7, null),
                Task(4, "Dua", "", null, Priority.LOW, 8, 9)
            ),
            tasks().sortedBy { it.id }
        )
    }

    @Test
    fun `create, complete, edit, delete and restore a task`() {
        ActivityScenario.launch(HomeActivity::class.java).onActivity { home ->
            val list = home.findViewById<RecyclerView>(R.id.list)
            waitFor("empty state") { home.findViewById<View>(R.id.empty).isShown }
            shoot(home.window.decorView, "empty")

            fun sheet(): View? = (home.supportFragmentManager
                .findFragmentByTag(TaskEditorSheet.TAG) as? TaskEditorSheet)?.view

            home.findViewById<View>(R.id.add_button).performClick()
            idle()
            sheet()!!.findViewById<View>(R.id.save_button).performClick()
            assertEquals(
                home.getString(R.string.error_title),
                sheet()!!.findViewById<TextInputLayout>(R.id.title_field).error
            )
            sheet()!!.findViewById<TextView>(R.id.title_input).text = "Beli kopi"
            sheet()!!.findViewById<View>(R.id.today_chip).performClick()
            sheet()!!.findViewById<View>(R.id.priority_high).performClick()
            shoot(sheet()!!.rootView, "editor")
            sheet()!!.findViewById<View>(R.id.save_button).performClick()
            waitFor("task in list") { list.isShown && list.childCount == 2 }
            val created = tasks().single()
            assertEquals("Beli kopi", created.title)
            assertEquals(Days.today(), created.dueDay)
            assertEquals(Priority.HIGH, created.priority)

            list.getChildAt(1).findViewById<CheckBox>(R.id.checkbox).performClick()
            waitFor("task done") { tasks().single().isDone }

            list.getChildAt(1).performClick()
            waitFor("editor loaded") {
                sheet()?.findViewById<TextView>(R.id.title_input)?.text?.toString() == "Beli kopi"
            }
            sheet()!!.findViewById<TextView>(R.id.title_input).text = "Beli teh"
            sheet()!!.findViewById<View>(R.id.save_button).performClick()
            waitFor("edit saved") { tasks().single().title == "Beli teh" }
            assertTrue(tasks().single().isDone)

            home.deleteWithUndo(tasks().single())
            waitFor("deleted") { tasks().isEmpty() }
            idle()
            home.findViewById<View>(com.google.android.material.R.id.snackbar_action).performClick()
            waitFor("restored") { tasks().size == 1 }
        }
    }

    private fun shootHome(name: String) {
        seed()
        ActivityScenario.launch(HomeActivity::class.java).onActivity { home ->
            val list = home.findViewById<RecyclerView>(R.id.list)
            waitFor("tasks") { list.childCount > 2 }
            shoot(home.window.decorView, name)
            home.findViewById<View>(R.id.filter_today).performClick()
            waitFor("today filter") { list.adapter!!.itemCount == 5 }
            home.type(R.id.search_input, "susu")
            waitFor("search") { list.adapter!!.itemCount == 2 }
        }
    }

    @Test
    fun `home lists, filters and searches`() = shootHome("home")

    @Test
    @Config(qualifiers = "en-w411dp-h891dp-night-xhdpi")
    fun `home works in English and dark mode`() = shootHome("home_dark")

    @Test
    @Config(qualifiers = "in-w320dp-h533dp-xhdpi")
    fun `home works on a small phone`() = shootHome("home_small")

    @Test
    @Config(qualifiers = "in-sw800dp-w800dp-h1280dp-port-xhdpi")
    fun `home works on a tablet in portrait`() = shootHome("tablet_portrait")

    @Test
    @Config(qualifiers = "in-sw800dp-w1280dp-h800dp-land-xhdpi")
    fun `home works on a tablet in landscape`() = shootHome("tablet_landscape")

    @Test
    @Config(qualifiers = "in-sw800dp-w1280dp-h800dp-land-xhdpi")
    fun `intro and about stay readable on a tablet`() {
        ActivityScenario.launch(MainActivity::class.java)
            .onActivity { shoot(it.window.decorView, "tablet_intro") }
        ActivityScenario.launch(AboutActivity::class.java)
            .onActivity { shoot(it.window.decorView, "tablet_about") }
    }

    @Test
    @Config(qualifiers = "in-sw800dp-w800dp-h1280dp-port-xhdpi")
    fun `rotating keeps the search and the half-written task`() {
        val scenario = ActivityScenario.launch(HomeActivity::class.java)
        fun sheet(home: HomeActivity) = (home.supportFragmentManager
            .findFragmentByTag(TaskEditorSheet.TAG) as TaskEditorSheet).requireView()
        scenario.onActivity { home ->
            home.type(R.id.search_input, "kopi")
            home.findViewById<View>(R.id.filter_upcoming).performClick()
            home.findViewById<View>(R.id.add_button).performClick()
            idle()
            sheet(home).findViewById<TextView>(R.id.title_input).text = "Beli kopi"
            sheet(home).findViewById<TextView>(R.id.notes_input).text = "Dua bungkus"
            sheet(home).findViewById<View>(R.id.tomorrow_chip).performClick()
            sheet(home).findViewById<View>(R.id.priority_high).performClick()
        }
        RuntimeEnvironment.setQualifiers("+w1280dp-h800dp-land")
        scenario.recreate()
        scenario.onActivity { shoot(sheet(it).rootView, "tablet_editor") }
        RuntimeEnvironment.setQualifiers("+w800dp-h1280dp-port") // and back again
        scenario.recreate()
        scenario.onActivity { home ->
            idle()
            assertEquals("kopi", home.findViewById<TextView>(R.id.search_input).text.toString())
            assertTrue(home.findViewById<Chip>(R.id.filter_upcoming).isChecked)
            assertEquals("Beli kopi", sheet(home).findViewById<TextView>(R.id.title_input).text.toString())
            sheet(home).findViewById<View>(R.id.save_button).performClick()
            waitFor("saved") { tasks().size == 1 }
            val task = tasks().single()
            assertEquals("Dua bungkus", task.notes)
            assertEquals(Days.today() + Days.DAY, task.dueDay)
            assertEquals(Priority.HIGH, task.priority)
        }
    }

    private val HomeActivity.editor
        get() = supportFragmentManager.findFragmentByTag(TaskEditorSheet.TAG) as TaskEditorSheet?

    private val HomeActivity.discardDialog
        get() = (editor?.childFragmentManager?.findFragmentByTag(TaskEditorSheet.TAG_DISCARD)
            as DialogFragment?)?.dialog as AlertDialog?

    private fun HomeActivity.openEditor(): TaskEditorSheet {
        findViewById<View>(R.id.add_button).performClick()
        settle()
        return editor!!
    }

    private fun settle() = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))

    private val waysToClose = mapOf<String, (BottomSheetDialog) -> Unit>(
        "back" to { it.onBackPressed() },
        "tap outside" to {
            it.findViewById<View>(com.google.android.material.R.id.touch_outside)!!.performClick()
        },
        "swipe" to { it.behavior.state = BottomSheetBehavior.STATE_HIDDEN }
    )

    @Test
    fun `closing an untouched form does not ask`() {
        val id = runBlocking { dao.save(Task(title = "Servis motor", notes = "Oli", priority = Priority.LOW)); dao.observe().first().single().id }
        ActivityScenario.launch(HomeActivity::class.java).onActivity { home ->
            waysToClose.forEach { (way, close) ->
                close(home.openEditor().dialog as BottomSheetDialog)
                settle()
                assertEquals(way, null, home.editor)

                TaskEditorSheet.newInstance(id).show(home.supportFragmentManager, TaskEditorSheet.TAG)
                waitFor("editor loaded") {
                    home.editor?.view?.findViewById<TextView>(R.id.title_input)?.text?.toString() == "Servis motor"
                }
                close(home.editor!!.dialog as BottomSheetDialog)
                settle()
                assertEquals("$way, existing task", null, home.editor)
            }
        }
    }

    @Test
    fun `closing a changed form asks first`() {
        ActivityScenario.launch(HomeActivity::class.java).onActivity { home ->
            waysToClose.forEach { (way, close) ->
                val editor = home.openEditor()
                val sheet = editor.dialog as BottomSheetDialog
                editor.requireView().findViewById<TextView>(R.id.title_input).text = "Beli kopi"
                close(sheet)
                settle()
                assertTrue(way, home.discardDialog!!.isShowing)
                if (way == "back") shoot(home.discardDialog!!.window!!.decorView, "discard")

                home.discardDialog!!.getButton(AlertDialog.BUTTON_NEGATIVE).performClick()
                settle()
                assertEquals(way, null, home.discardDialog)
                assertEquals(way, BottomSheetBehavior.STATE_EXPANDED, sheet.behavior.state)
                assertEquals("Beli kopi", home.editor!!.requireView().findViewById<TextView>(R.id.title_input).text.toString())

                close(sheet)
                settle()
                home.discardDialog!!.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
                settle()
                assertEquals(way, null, home.editor)
            }
            assertTrue(tasks().isEmpty())
        }
    }

    @Test
    fun `the discard question survives rotation`() {
        val scenario = ActivityScenario.launch(HomeActivity::class.java)
        scenario.onActivity { home ->
            val editor = home.openEditor()
            editor.requireView().findViewById<View>(R.id.today_chip).performClick() // not only text counts
            editor.requireView().findViewById<TextView>(R.id.notes_input).text = "Dua bungkus"
            editor.dialog!!.cancel()
            settle()
        }
        RuntimeEnvironment.setQualifiers("+w891dp-h411dp-land")
        scenario.recreate()
        scenario.onActivity { home ->
            settle()
            assertTrue(home.discardDialog!!.isShowing)
            home.discardDialog!!.getButton(AlertDialog.BUTTON_NEGATIVE).performClick()
            settle()
            val form = home.editor!!.requireView()
            assertEquals("Dua bungkus", form.findViewById<TextView>(R.id.notes_input).text.toString())
            assertTrue(form.findViewById<Chip>(R.id.today_chip).isChecked)
            home.editor!!.dialog!!.cancel()
            settle()
            home.discardDialog!!.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
            settle()
            assertEquals(null, home.editor)
        }
    }

    private fun shootEditor(name: String) {
        ActivityScenario.launch(HomeActivity::class.java).onActivity { home ->
            home.findViewById<View>(R.id.add_button).performClick()
            idle()
            val sheet = (home.supportFragmentManager
                .findFragmentByTag(TaskEditorSheet.TAG) as TaskEditorSheet).requireView()
            shoot(sheet.rootView, name)
        }
    }

    @Test
    @Config(qualifiers = "in-w891dp-h411dp-land-xhdpi")
    fun `phone in landscape`() {
        shootHome("landscape")
        shootEditor("landscape_editor")
    }

    @Test
    @Config(qualifiers = "in-w320dp-h640dp-xhdpi")
    fun `large text on a narrow phone`() {
        RuntimeEnvironment.setFontScale(1.3f)
        shootHome("large_text")
        shootEditor("large_text_editor")
        ActivityScenario.launch(MainActivity::class.java)
            .onActivity { shoot(it.window.decorView, "large_text_intro") }
    }

    @Test
    fun `language can be switched from the intro and about`() {
        ActivityScenario.launch(MainActivity::class.java).onActivity {
            assertTrue(it.findViewById<MaterialButton>(R.id.indonesian).isChecked)
            it.findViewById<View>(R.id.english).performClick()
            assertEquals("en", AppCompatDelegate.getApplicationLocales().toLanguageTags())
        }
        RuntimeEnvironment.setQualifiers("+en")
        ActivityScenario.launch(AboutActivity::class.java).onActivity {
            assertTrue(it.findViewById<MaterialButton>(R.id.english).isChecked)
            it.findViewById<View>(R.id.indonesian).performClick()
            assertEquals("id", AppCompatDelegate.getApplicationLocales().toLanguageTags())
        }
    }

    @Test
    fun `English fits phones and tablets both ways up`() {
        seed()
        mapOf(
            "phone_port" to "en-sw411dp-w411dp-h891dp-port-xhdpi",
            "phone_land" to "en-sw411dp-w891dp-h411dp-land-xhdpi",
            "tablet_port" to "en-sw800dp-w800dp-h1280dp-port-xhdpi",
            "tablet_land" to "en-sw800dp-w1280dp-h800dp-land-xhdpi"
        ).forEach { (name, qualifiers) ->
            RuntimeEnvironment.setQualifiers(qualifiers)
            ActivityScenario.launch(MainActivity::class.java)
                .onActivity { shoot(it.window.decorView, "en_${name}_intro") }
            ActivityScenario.launch(AboutActivity::class.java)
                .onActivity { shoot(it.window.decorView, "en_${name}_about") }
            ActivityScenario.launch(HomeActivity::class.java).onActivity { home ->
                val list = home.findViewById<RecyclerView>(R.id.list)
                waitFor("tasks") { list.childCount > 1 }
                shoot(home.window.decorView, "en_${name}_home")
            }
            shootEditor("en_${name}_editor")
        }
    }
}

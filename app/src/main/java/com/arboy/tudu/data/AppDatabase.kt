package com.arboy.tudu.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks")
    fun observe(): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun get(id: Long): Task?

    @Upsert
    suspend fun save(task: Task)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE tasks SET completedAt = :completedAt WHERE id = :id")
    suspend fun setCompletedAt(id: Long, completedAt: Long?)

    @Query("DELETE FROM tasks WHERE completedAt IS NOT NULL")
    suspend fun deleteCompleted()
}

@Database(entities = [Task::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun tasks(): TaskDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        /** Version 1 had accounts. Keep everybody's tasks and drop the account data. */
        private val REMOVE_ACCOUNTS = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val columns = "id, title, notes, dueDay, priority, createdAt, completedAt"
                db.execSQL(
                    "CREATE TABLE tasks_new (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "title TEXT NOT NULL, notes TEXT NOT NULL, dueDay INTEGER, " +
                        "priority TEXT NOT NULL, createdAt INTEGER NOT NULL, completedAt INTEGER)"
                )
                db.execSQL("INSERT INTO tasks_new ($columns) SELECT $columns FROM tasks")
                db.execSQL("DROP TABLE tasks")
                db.execSQL("ALTER TABLE tasks_new RENAME TO tasks")
                db.execSQL("DROP TABLE users")
            }
        }

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext, AppDatabase::class.java, "tudu.db"
            ).addMigrations(REMOVE_ACCOUNTS).build().also { instance = it }
        }
    }
}

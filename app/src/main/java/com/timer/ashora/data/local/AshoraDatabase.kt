package com.timer.ashora.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [TaskEntity::class, FocusSessionEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AshoraDatabase : RoomDatabase() {

    abstract fun taskDao(): TaskDao
    abstract fun sessionDao(): FocusSessionDao

    companion object {
        fun create(context: Context): AshoraDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                AshoraDatabase::class.java,
                "ashora.db",
            ).build()
    }
}

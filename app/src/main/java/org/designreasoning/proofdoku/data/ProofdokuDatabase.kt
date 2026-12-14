package org.designreasoning.proofdoku.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [PuzzleProgressEntity::class], version = 1, exportSchema = false)
abstract class ProofdokuDatabase : RoomDatabase() {
    abstract fun puzzleDao(): PuzzleDao

    companion object {
        @Volatile
        private var INSTANCE: ProofdokuDatabase? = null

        fun getInstance(context: Context): ProofdokuDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ProofdokuDatabase::class.java,
                    "proofdoku.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

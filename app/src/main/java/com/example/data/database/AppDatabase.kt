package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.dao.LawDao
import com.example.data.model.Law
import com.example.data.model.LawArticle
import com.example.data.model.UserNote

@Database(
    entities = [Law::class, LawArticle::class, UserNote::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun lawDao(): LawDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "yemeni_judicial_laws_db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}

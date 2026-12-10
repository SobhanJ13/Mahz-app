package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [CustomEffectEntity::class], version = 1, exportSchema = false)
abstract class KitDatabase : RoomDatabase() {
    abstract fun customEffectDao(): CustomEffectDao

    companion object {
        @Volatile
        private var INSTANCE: KitDatabase? = null

        fun getInstance(context: Context): KitDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KitDatabase::class.java,
                    "mahz_kit_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

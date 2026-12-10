package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CartItemEntity::class,
        SavedAddressEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class BwrCartDatabase : RoomDatabase() {
    abstract fun cartDao(): CartDao
    abstract fun addressDao(): AddressDao

    companion object {
        @Volatile
        private var INSTANCE: BwrCartDatabase? = null

        fun getInstance(context: Context): BwrCartDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BwrCartDatabase::class.java,
                    "bwrcart_customer_local.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

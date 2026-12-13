package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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
                ).addMigrations(object : Migration(1, 2) {
                    override fun migrate(db: SupportSQLiteDatabase) {
                        // Keep saved_addresses and historical orders intact, including on API 24.
                        db.execSQL("ALTER TABLE cart_items RENAME TO cart_v1")
                        db.execSQL("""CREATE TABLE cart_items (
                            productId TEXT NOT NULL PRIMARY KEY, storeId TEXT NOT NULL, storeName TEXT NOT NULL,
                            name TEXT NOT NULL, packInfo TEXT NOT NULL, unitPriceInr INTEGER NOT NULL,
                            quantity INTEGER NOT NULL, isVeg INTEGER NOT NULL, imageUrl TEXT, fallbackImageRes INTEGER NOT NULL)""")
                        db.execSQL("""INSERT INTO cart_items SELECT productId, storeId, storeName, name, packInfo,
                            unitPriceInr, quantity, isVeg, NULL, imageRes FROM cart_v1""")
                        db.execSQL("DROP TABLE cart_v1")
                    }
                })
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

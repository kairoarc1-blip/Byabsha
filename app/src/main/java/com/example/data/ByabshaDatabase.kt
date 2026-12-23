package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        StockItemEntity::class,
        SaleClosingEntity::class,
        OnlineOrderEntity::class,
        ExpenseEntity::class,
        AbiInsightEntity::class,
        SyncQueueEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class ByabshaDatabase : RoomDatabase() {
    abstract fun dao(): ByabshaDao

    companion object {
        @Volatile
        private var INSTANCE: ByabshaDatabase? = null

        fun getInstance(context: Context): ByabshaDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ByabshaDatabase::class.java,
                    "byabsha_offline_ledger.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}

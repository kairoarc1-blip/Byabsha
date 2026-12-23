package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ByabshaDao {
    // Stock
    @Query("SELECT * FROM stock_items WHERE profileType = :profileType ORDER BY updatedAt DESC")
    fun observeStock(profileType: String): Flow<List<StockItemEntity>>

    @Query("SELECT * FROM stock_items")
    suspend fun getAllStock(): List<StockItemEntity>

    @Query("SELECT * FROM stock_items WHERE id = :id LIMIT 1")
    suspend fun getStockById(id: Long): StockItemEntity?

    @Query("SELECT * FROM stock_items WHERE entryId = :entryId LIMIT 1")
    suspend fun getStockByEntryId(entryId: String): StockItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStock(item: StockItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStockAll(items: List<StockItemEntity>)

    @Update
    suspend fun updateStock(item: StockItemEntity)

    @Delete
    suspend fun deleteStock(item: StockItemEntity)

    @Query("DELETE FROM stock_items WHERE profileType = :profileType")
    suspend fun clearStockForProfile(profileType: String)

    @Query("DELETE FROM stock_items")
    suspend fun clearAllStock()

    // Sales & Closings
    @Query("SELECT * FROM sales_closings WHERE profileType = :profileType ORDER BY date DESC, timestamp DESC")
    fun observeSalesClosings(profileType: String): Flow<List<SaleClosingEntity>>

    @Query("SELECT * FROM sales_closings")
    suspend fun getAllSales(): List<SaleClosingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSaleClosing(entry: SaleClosingEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSaleClosingAll(entries: List<SaleClosingEntity>)

    @Update
    suspend fun updateSaleClosing(entry: SaleClosingEntity)

    @Delete
    suspend fun deleteSaleClosing(entry: SaleClosingEntity)

    @Query("DELETE FROM sales_closings WHERE profileType = :profileType")
    suspend fun clearSalesForProfile(profileType: String)

    @Query("DELETE FROM sales_closings")
    suspend fun clearAllSales()

    // Online Orders
    @Query("SELECT * FROM online_orders ORDER BY date DESC, timestamp DESC")
    fun observeOnlineOrders(): Flow<List<OnlineOrderEntity>>

    @Query("SELECT * FROM online_orders")
    suspend fun getAllOrders(): List<OnlineOrderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOnlineOrder(order: OnlineOrderEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOnlineOrdersAll(orders: List<OnlineOrderEntity>)

    @Update
    suspend fun updateOnlineOrder(order: OnlineOrderEntity)

    @Delete
    suspend fun deleteOnlineOrder(order: OnlineOrderEntity)

    @Query("DELETE FROM online_orders")
    suspend fun clearOnlineOrders()

    // Expenses
    @Query("SELECT * FROM expenses WHERE profileType = :profileType ORDER BY date DESC, timestamp DESC")
    fun observeExpenses(profileType: String): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses")
    suspend fun getAllExpenses(): List<ExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpensesAll(expenses: List<ExpenseEntity>)

    @Update
    suspend fun updateExpense(expense: ExpenseEntity)

    @Delete
    suspend fun deleteExpense(expense: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE profileType = :profileType")
    suspend fun clearExpensesForProfile(profileType: String)

    @Query("DELETE FROM expenses")
    suspend fun clearAllExpenses()

    // ABI Insights
    @Query("SELECT * FROM abi_insights WHERE profileType = :profileType ORDER BY createdAt DESC LIMIT 20")
    fun observeAbiInsights(profileType: String): Flow<List<AbiInsightEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAbiInsight(insight: AbiInsightEntity): Long

    @Query("SELECT COUNT(*) FROM stock_items WHERE profileType = :profileType")
    suspend fun countStockForProfile(profileType: String): Int

    // Offline Sync Queue
    @Query("SELECT COUNT(*) FROM sync_queue WHERE uid = :uid")
    fun observePendingSyncCount(uid: String): Flow<Int>

    @Query("SELECT * FROM sync_queue WHERE uid = :uid ORDER BY updatedAt ASC")
    suspend fun getPendingSyncItems(uid: String): List<SyncQueueEntity>

    @Query("DELETE FROM sync_queue WHERE uid = :uid AND entityType = :entityType AND entryId = :entryId")
    suspend fun deduplicateSyncEntry(uid: String, entityType: String, entryId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSyncItem(item: SyncQueueEntity): Long

    @Query("DELETE FROM sync_queue WHERE id = :id")
    suspend fun deleteSyncItemById(id: Long)

    @Query("UPDATE sync_queue SET attempts = attempts + 1, lastError = :err WHERE id = :id")
    suspend fun markSyncError(id: Long, err: String)

    @Query("DELETE FROM sync_queue WHERE uid = :uid")
    suspend fun clearSyncQueueForUid(uid: String)
}

package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "stock_items")
data class StockItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entryId: String = "stk_${UUID.randomUUID()}",
    val profileType: String,
    val productName: String,
    val unitType: String,
    val quantity: Double,
    val unitSize: Double? = null,
    val unitSizeUnit: String = SizeUnit.KG.key,
    val pcsPerCarton: Int? = null,
    val sourceUnitType: String? = null,
    val sourceContainerCount: Double? = null,
    val currency: String = "BDT",
    val buyPrice: Double? = null,
    val sellPrice: Double? = null,
    val date: String,
    val status: String = StockStatus.ACTIVE.key,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sales_closings")
data class SaleClosingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entryId: String = "sal_${UUID.randomUUID()}",
    val profileType: String,
    val stockItemId: Long? = null,
    val stockEntryId: String? = null,
    val productName: String,
    val date: String,
    val unitType: String,
    val pcsPerCarton: Int? = null,
    val unitSize: Double? = null,
    val unitSizeUnit: String = SizeUnit.PCS.key,
    val dispatchedQty: Double = 0.0,
    val returnedQty: Double = 0.0,
    val openingQty: Double = 0.0,
    val closingQty: Double = 0.0,
    val soldQty: Double = 0.0,
    val effectiveBuyPrice: Double = 0.0,
    val effectiveSellPrice: Double = 0.0,
    val grossSales: Double = 0.0,
    val cogs: Double = 0.0,
    val grossProfit: Double = 0.0,
    val currency: String = "BDT",
    val source: String = "closing",
    val notes: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "online_orders")
data class OnlineOrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entryId: String = "ord_${UUID.randomUUID()}",
    val orderRef: String,
    val customerName: String,
    val stockItemId: Long? = null,
    val stockEntryId: String? = null,
    val productName: String,
    val unitType: String = UnitType.PIECE.key,
    val quantity: Double,
    val unitSellPrice: Double,
    val unitBuyPrice: Double,
    val deliveryCharge: Double = 0.0,
    val status: String = OrderStatus.PENDING.key,
    val date: String,
    val currency: String = "BDT",
    val notes: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entryId: String = "exp_${UUID.randomUUID()}",
    val profileType: String,
    val category: String,
    val description: String,
    val amount: Double,
    val currency: String = "BDT",
    val date: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "abi_insights")
data class AbiInsightEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileType: String,
    val promptLabel: String,
    val summaryJson: String,
    val responseText: String,
    val date: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sync_queue")
data class SyncQueueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uid: String,
    val entityType: String, // "profile" | "stock" | "sales" | "orders" | "expenses" | "exchange_rate"
    val entryId: String,
    val operation: String, // "upsert" | "delete"
    val payloadJson: String,
    val updatedAt: Long = System.currentTimeMillis(),
    val attempts: Int = 0,
    val lastError: String = ""
)

package com.example.data

import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToLong

class ByabshaRepository(
    private val dao: ByabshaDao,
    val prefs: PreferencesStore
) {
    private val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun observeStock(type: BusinessType): Flow<List<StockItemEntity>> =
        dao.observeStock(type.key)

    fun observeSalesClosings(type: BusinessType): Flow<List<SaleClosingEntity>> =
        dao.observeSalesClosings(type.key)

    fun observeOnlineOrders(): Flow<List<OnlineOrderEntity>> =
        dao.observeOnlineOrders()

    fun observeExpenses(type: BusinessType): Flow<List<ExpenseEntity>> =
        dao.observeExpenses(type.key)

    fun observeAbiInsights(type: BusinessType): Flow<List<AbiInsightEntity>> =
        dao.observeAbiInsights(type.key)

    fun observePendingSyncCount(uid: String): Flow<Int> =
        dao.observePendingSyncCount(uid)

    suspend fun enqueueSync(
        uid: String,
        entityType: String,
        entryId: String,
        operation: String,
        payloadJson: String,
        updatedAt: Long = System.currentTimeMillis()
    ) {
        if (uid.isBlank()) return
        dao.deduplicateSyncEntry(uid, entityType, entryId)
        dao.insertSyncItem(
            SyncQueueEntity(
                uid = uid,
                entityType = entityType,
                entryId = entryId,
                operation = operation,
                payloadJson = payloadJson,
                updatedAt = updatedAt
            )
        )
    }

    suspend fun enqueueProfileSync(profile: BusinessProfile) {
        if (profile.uid.isBlank()) return
        enqueueSync(
            uid = profile.uid,
            entityType = "profile",
            entryId = "profile",
            operation = "upsert",
            payloadJson = BackupJsonHelper.profileToJson(profile).toString()
        )
    }

    suspend fun enqueueExchangeRateSync(uid: String, currencyCode: String, rateToBase: Double) {
        if (uid.isBlank()) return
        val code = IsoCurrencyCatalog.find(currencyCode).code
        val payload = JSONObject().put("rateToBase", rateToBase).toString()
        enqueueSync(uid, "exchange_rate", code, if (rateToBase > 0.0) "upsert" else "delete", payload)
    }

    suspend fun syncPendingQueue(uid: String, cloudRepo: CloudSyncRepository): SyncState {
        if (uid.isBlank()) return SyncState.Synced
        val pending = dao.getPendingSyncItems(uid)
        if (pending.isEmpty()) return SyncState.Synced

        var failedCount = 0
        var lastErr = ""
        for (item in pending) {
            val result = cloudRepo.pushQueueItem(item)
            if (result.isSuccess) {
                dao.deleteSyncItemById(item.id)
            } else {
                failedCount++
                lastErr = result.exceptionOrNull()?.localizedMessage ?: "Sync error"
                dao.markSyncError(item.id, lastErr.take(240))
            }
        }

        val remaining = dao.getPendingSyncItems(uid).size
        return when {
            remaining == 0 -> SyncState.Synced
            failedCount > 0 -> SyncState.Error(lastErr.ifBlank { "Sync failed" }, remaining)
            else -> SyncState.Pending(remaining)
        }
    }

    suspend fun restoreFromCloud(uid: String, snapshot: CloudBackupSnapshot) {
        dao.clearAllStock()
        dao.clearAllSales()
        dao.clearOnlineOrders()
        dao.clearAllExpenses()
        dao.clearSyncQueueForUid(uid)

        if (snapshot.stockItems.isNotEmpty()) dao.insertStockAll(snapshot.stockItems)
        if (snapshot.salesClosings.isNotEmpty()) dao.insertSaleClosingAll(snapshot.salesClosings)
        if (snapshot.onlineOrders.isNotEmpty()) dao.insertOnlineOrdersAll(snapshot.onlineOrders)
        if (snapshot.expenses.isNotEmpty()) dao.insertExpensesAll(snapshot.expenses)

        if (snapshot.exchangeRates.isNotEmpty()) {
            prefs.saveExchangeRates(snapshot.exchangeRates)
        }
        snapshot.profile?.let {
            prefs.saveProfile(it.copy(uid = uid, onboardingCompleted = true))
        }
    }

    suspend fun clearAllLocalUserData(uid: String) {
        dao.clearAllStock()
        dao.clearAllSales()
        dao.clearOnlineOrders()
        dao.clearAllExpenses()
        if (uid.isNotBlank()) dao.clearSyncQueueForUid(uid)
        prefs.clearSessionProfile()
    }

    suspend fun exportBackupJson(profile: BusinessProfile, exchangeRates: Map<String, Double>): String {
        val stock = dao.getAllStock()
        val sales = dao.getAllSales()
        val orders = dao.getAllOrders()
        val exps = dao.getAllExpenses()
        return BackupJsonHelper.exportJson(profile, stock, sales, orders, exps, exchangeRates)
    }

    suspend fun importBackupJson(raw: String, uid: String): Result<Int> {
        val parsed = BackupJsonHelper.parseBackupJson(raw, uid)
        if (parsed.isFailure) return Result.failure(parsed.exceptionOrNull() ?: Exception("Invalid JSON"))
        val snap = parsed.getOrThrow()

        dao.clearAllStock()
        dao.clearAllSales()
        dao.clearOnlineOrders()
        dao.clearAllExpenses()

        if (snap.stockItems.isNotEmpty()) dao.insertStockAll(snap.stockItems)
        if (snap.salesClosings.isNotEmpty()) dao.insertSaleClosingAll(snap.salesClosings)
        if (snap.onlineOrders.isNotEmpty()) dao.insertOnlineOrdersAll(snap.onlineOrders)
        if (snap.expenses.isNotEmpty()) dao.insertExpensesAll(snap.expenses)
        if (snap.exchangeRates.isNotEmpty()) prefs.saveExchangeRates(snap.exchangeRates)
        snap.profile?.let { prefs.saveProfile(it.copy(uid = uid, onboardingCompleted = true)) }

        if (uid.isNotBlank()) {
            snap.profile?.let { enqueueProfileSync(it.copy(uid = uid)) }
            snap.exchangeRates.forEach { (code, rate) -> enqueueExchangeRateSync(uid, code, rate) }
            snap.stockItems.forEach { enqueueSync(uid, "stock", it.entryId, "upsert", BackupJsonHelper.stockToJson(it).toString()) }
            snap.salesClosings.forEach { enqueueSync(uid, "sales", it.entryId, "upsert", BackupJsonHelper.saleToJson(it).toString()) }
            snap.onlineOrders.forEach { enqueueSync(uid, "orders", it.entryId, "upsert", BackupJsonHelper.orderToJson(it).toString()) }
            snap.expenses.forEach { enqueueSync(uid, "expenses", it.entryId, "upsert", BackupJsonHelper.expenseToJson(it).toString()) }
        }

        val count = snap.stockItems.size + snap.salesClosings.size + snap.onlineOrders.size + snap.expenses.size
        return Result.success(count)
    }

    /**
     * Profile-specific stock save with optional ISO 4217 currency override.
     * - Dealer keeps primary unit as Sack/Carton/Bulk Pack with sub-unit breakdown metadata.
     * - Shop & Online Seller auto-convert Carton/Sack stock into total pieces/kg/L
     *   while preserving sourceContainerCount, sourceUnitType, and pcsPerCarton.
     */
    suspend fun saveStock(
        profile: BusinessProfile,
        existingId: Long = 0L,
        productName: String,
        selectedUnit: UnitType,
        enteredQty: Double,
        unitSize: Double?,
        sizeUnit: SizeUnit,
        pcsPerCarton: Int?,
        buyPrice: Double?,
        sellPrice: Double?,
        date: String,
        forceDraft: Boolean,
        notes: String,
        currencyCodeOverride: String? = null
    ) {
        val isShopOrOnline = profile.businessType != BusinessType.DEALER
        val shouldConvertCarton = isShopOrOnline && selectedUnit == UnitType.CARTON && (pcsPerCarton ?: 0) > 0 && existingId == 0L
        val shouldConvertSackOrBulk = isShopOrOnline &&
            (selectedUnit == UnitType.SACK || selectedUnit == UnitType.BULK_PACK) &&
            (unitSize ?: 0.0) > 0.0 &&
            existingId == 0L

        val finalUnit: UnitType
        val finalQty: Double
        val finalBuy: Double?
        val finalSell: Double?
        val srcUnit: String?
        val srcCount: Double?

        when {
            shouldConvertCarton -> {
                val factor = (pcsPerCarton ?: 1).toDouble()
                finalUnit = UnitType.PIECE
                finalQty = enteredQty * factor
                finalBuy = buyPrice?.let { it / factor }
                finalSell = sellPrice?.let { it / factor }
                srcUnit = selectedUnit.key
                srcCount = enteredQty
            }
            shouldConvertSackOrBulk -> {
                val factor = unitSize ?: 1.0
                finalUnit = when (sizeUnit) {
                    SizeUnit.KG -> UnitType.KG
                    SizeUnit.LITER -> UnitType.LITER
                    else -> UnitType.PIECE
                }
                finalQty = enteredQty * factor
                finalBuy = buyPrice?.let { it / factor }
                finalSell = sellPrice?.let { it / factor }
                srcUnit = selectedUnit.key
                srcCount = enteredQty
            }
            else -> {
                finalUnit = selectedUnit
                finalQty = enteredQty
                finalBuy = buyPrice
                finalSell = sellPrice
                srcUnit = null
                srcCount = null
            }
        }

        val missingPriceOrRatio = finalBuy == null || finalSell == null ||
            (selectedUnit == UnitType.CARTON && (pcsPerCarton == null || pcsPerCarton <= 0)) ||
            ((selectedUnit == UnitType.SACK || selectedUnit == UnitType.BULK_PACK) && (unitSize == null || unitSize <= 0.0))

        val status = if (forceDraft || missingPriceOrRatio) {
            StockStatus.DRAFT_PENDING_PRICE.key
        } else {
            StockStatus.ACTIVE.key
        }

        val existing = if (existingId > 0L) dao.getStockById(existingId) else null
        val resolvedCurrency = IsoCurrencyCatalog.find(
            currencyCodeOverride?.takeIf { it.isNotBlank() } ?: existing?.currency ?: profile.defaultCurrencyCode
        ).code
        val now = System.currentTimeMillis()
        val entity = StockItemEntity(
            id = existingId,
            entryId = existing?.entryId ?: "stk_${UUID.randomUUID()}",
            profileType = profile.businessType.key,
            productName = productName.trim(),
            unitType = finalUnit.key,
            quantity = finalQty.coerceAtLeast(0.0),
            unitSize = unitSize,
            unitSizeUnit = sizeUnit.key,
            pcsPerCarton = if (selectedUnit == UnitType.CARTON || existing?.sourceUnitType == UnitType.CARTON.key) pcsPerCarton else null,
            sourceUnitType = srcUnit ?: existing?.sourceUnitType,
            sourceContainerCount = srcCount ?: existing?.sourceContainerCount,
            currency = resolvedCurrency,
            buyPrice = finalBuy,
            sellPrice = finalSell,
            date = date.ifBlank { FormatUtils.todayIso() },
            status = status,
            notes = notes.trim(),
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        if (existingId > 0L) dao.updateStock(entity) else dao.insertStock(entity)
        enqueueSync(profile.uid, "stock", entity.entryId, "upsert", BackupJsonHelper.stockToJson(entity).toString(), now)
    }

    suspend fun deleteStock(uid: String, item: StockItemEntity) {
        dao.deleteStock(item)
        enqueueSync(uid, "stock", item.entryId, "delete", JSONObject().put("entryId", item.entryId).toString())
    }

    suspend fun recordClosing(
        profile: BusinessProfile,
        stockItem: StockItemEntity?,
        productName: String,
        unitType: String,
        dispatchedQty: Double,
        returnedQty: Double,
        openingQty: Double,
        closingQty: Double,
        effectiveBuyPrice: Double,
        effectiveSellPrice: Double,
        date: String,
        notes: String
    ) {
        val soldQty = when (profile.businessType) {
            BusinessType.DEALER -> (dispatchedQty - returnedQty).coerceAtLeast(0.0)
            BusinessType.SHOP -> (openingQty - closingQty).coerceAtLeast(0.0)
            BusinessType.ONLINE_SELLER -> dispatchedQty.coerceAtLeast(0.0)
        }
        val grossSales = soldQty * effectiveSellPrice
        val cogs = soldQty * effectiveBuyPrice
        val entryCurrency = stockItem?.currency ?: profile.defaultCurrencyCode
        val now = System.currentTimeMillis()
        val entry = SaleClosingEntity(
            entryId = "sal_${UUID.randomUUID()}",
            profileType = profile.businessType.key,
            stockItemId = stockItem?.id,
            stockEntryId = stockItem?.entryId,
            productName = productName.trim(),
            date = date.ifBlank { FormatUtils.todayIso() },
            unitType = unitType,
            pcsPerCarton = stockItem?.pcsPerCarton,
            unitSize = stockItem?.unitSize,
            unitSizeUnit = stockItem?.unitSizeUnit ?: SizeUnit.PCS.key,
            dispatchedQty = dispatchedQty,
            returnedQty = returnedQty,
            openingQty = openingQty,
            closingQty = closingQty,
            soldQty = soldQty,
            effectiveBuyPrice = effectiveBuyPrice,
            effectiveSellPrice = effectiveSellPrice,
            grossSales = grossSales,
            cogs = cogs,
            grossProfit = grossSales - cogs,
            currency = IsoCurrencyCatalog.find(entryCurrency).code,
            source = "closing",
            notes = notes.trim(),
            timestamp = now
        )
        dao.insertSaleClosing(entry)
        enqueueSync(profile.uid, "sales", entry.entryId, "upsert", BackupJsonHelper.saleToJson(entry).toString(), now)

        if (stockItem != null && soldQty > 0) {
            val updatedQty = when (profile.businessType) {
                BusinessType.SHOP -> closingQty.coerceAtLeast(0.0)
                else -> (stockItem.quantity - soldQty).coerceAtLeast(0.0)
            }
            val updatedStock = stockItem.copy(quantity = updatedQty, updatedAt = now)
            dao.updateStock(updatedStock)
            enqueueSync(profile.uid, "stock", updatedStock.entryId, "upsert", BackupJsonHelper.stockToJson(updatedStock).toString(), now)
        }
    }

    suspend fun updateSaleClosing(uid: String, entry: SaleClosingEntity) {
        val gross = entry.soldQty * entry.effectiveSellPrice
        val cogs = entry.soldQty * entry.effectiveBuyPrice
        val now = System.currentTimeMillis()
        val updated = entry.copy(
            grossSales = gross,
            cogs = cogs,
            grossProfit = gross - cogs,
            timestamp = now
        )
        dao.updateSaleClosing(updated)
        enqueueSync(uid, "sales", updated.entryId, "upsert", BackupJsonHelper.saleToJson(updated).toString(), now)
    }

    suspend fun deleteSaleClosing(uid: String, entry: SaleClosingEntity) {
        dao.deleteSaleClosing(entry)
        enqueueSync(uid, "sales", entry.entryId, "delete", JSONObject().put("entryId", entry.entryId).toString())
    }

    suspend fun createOnlineOrder(
        profile: BusinessProfile,
        stockItem: StockItemEntity?,
        customerName: String,
        productName: String,
        qty: Double,
        sellPrice: Double,
        buyPrice: Double,
        deliveryCharge: Double,
        status: OrderStatus,
        date: String,
        notes: String,
        currencyCodeOverride: String? = null
    ) {
        val now = System.currentTimeMillis()
        val ref = "ORD-${(now % 9000 + 1000)}"
        val resolvedCurrency = IsoCurrencyCatalog.find(
            currencyCodeOverride?.takeIf { it.isNotBlank() } ?: stockItem?.currency ?: profile.defaultCurrencyCode
        ).code
        val order = OnlineOrderEntity(
            entryId = "ord_${UUID.randomUUID()}",
            orderRef = ref,
            customerName = customerName.trim().ifBlank { "Customer" },
            stockItemId = stockItem?.id,
            stockEntryId = stockItem?.entryId,
            productName = productName.trim(),
            unitType = stockItem?.unitType ?: UnitType.PIECE.key,
            quantity = qty.coerceAtLeast(1.0),
            unitSellPrice = sellPrice,
            unitBuyPrice = buyPrice,
            deliveryCharge = deliveryCharge,
            status = status.key,
            date = date.ifBlank { FormatUtils.todayIso() },
            currency = resolvedCurrency,
            notes = notes.trim(),
            timestamp = now
        )
        dao.insertOnlineOrder(order)
        enqueueSync(profile.uid, "orders", order.entryId, "upsert", BackupJsonHelper.orderToJson(order).toString(), now)

        if (status == OrderStatus.DELIVERED && stockItem != null) {
            val updatedStock = stockItem.copy(quantity = (stockItem.quantity - qty).coerceAtLeast(0.0), updatedAt = now)
            dao.updateStock(updatedStock)
            enqueueSync(profile.uid, "stock", updatedStock.entryId, "upsert", BackupJsonHelper.stockToJson(updatedStock).toString(), now)
        }
    }

    suspend fun transitionOnlineOrder(
        uid: String,
        order: OnlineOrderEntity,
        newStatus: OrderStatus,
        allStock: List<StockItemEntity>
    ) {
        if (order.status == newStatus.key) return
        val oldStatus = OrderStatus.fromKey(order.status)
        val now = System.currentTimeMillis()
        val updatedOrder = order.copy(status = newStatus.key, timestamp = now)
        dao.updateOnlineOrder(updatedOrder)
        enqueueSync(uid, "orders", updatedOrder.entryId, "upsert", BackupJsonHelper.orderToJson(updatedOrder).toString(), now)

        val matchedStock = order.stockItemId?.let { id -> allStock.firstOrNull { it.id == id } }
            ?: order.stockEntryId?.let { eid -> allStock.firstOrNull { it.entryId == eid } }
            ?: allStock.firstOrNull { it.productName.equals(order.productName, ignoreCase = true) }

        if (newStatus == OrderStatus.DELIVERED && oldStatus != OrderStatus.DELIVERED && matchedStock != null) {
            val updatedStock = matchedStock.copy(quantity = (matchedStock.quantity - order.quantity).coerceAtLeast(0.0), updatedAt = now)
            dao.updateStock(updatedStock)
            enqueueSync(uid, "stock", updatedStock.entryId, "upsert", BackupJsonHelper.stockToJson(updatedStock).toString(), now)
        }
        if (newStatus == OrderStatus.RETURNED_GOOD && oldStatus != OrderStatus.RETURNED_GOOD && matchedStock != null) {
            val updatedStock = matchedStock.copy(quantity = matchedStock.quantity + order.quantity, updatedAt = now)
            dao.updateStock(updatedStock)
            enqueueSync(uid, "stock", updatedStock.entryId, "upsert", BackupJsonHelper.stockToJson(updatedStock).toString(), now)
        }
        if (newStatus == OrderStatus.RETURNED_DAMAGED && oldStatus != OrderStatus.RETURNED_DAMAGED) {
            val lossAmount = order.quantity * order.unitBuyPrice
            if (lossAmount > 0.0) {
                val lossExpense = ExpenseEntity(
                    entryId = "exp_${UUID.randomUUID()}",
                    profileType = BusinessType.ONLINE_SELLER.key,
                    category = ExpenseCategory.DAMAGED_LOSS.key,
                    description = "${order.orderRef} damaged return (${order.productName})",
                    amount = lossAmount,
                    currency = order.currency,
                    date = FormatUtils.todayIso(),
                    timestamp = now
                )
                dao.insertExpense(lossExpense)
                enqueueSync(uid, "expenses", lossExpense.entryId, "upsert", BackupJsonHelper.expenseToJson(lossExpense).toString(), now)
            }
        }
    }

    suspend fun deleteOnlineOrder(uid: String, order: OnlineOrderEntity) {
        dao.deleteOnlineOrder(order)
        enqueueSync(uid, "orders", order.entryId, "delete", JSONObject().put("entryId", order.entryId).toString())
    }

    suspend fun addExpense(
        profile: BusinessProfile,
        category: ExpenseCategory,
        description: String,
        amount: Double,
        date: String,
        currencyCodeOverride: String? = null
    ) {
        val now = System.currentTimeMillis()
        val resolvedCurrency = IsoCurrencyCatalog.find(
            currencyCodeOverride?.takeIf { it.isNotBlank() } ?: profile.defaultCurrencyCode
        ).code
        val expense = ExpenseEntity(
            entryId = "exp_${UUID.randomUUID()}",
            profileType = profile.businessType.key,
            category = category.key,
            description = description.trim().ifBlank { category.labelEn },
            amount = amount.coerceAtLeast(0.0),
            currency = resolvedCurrency,
            date = date.ifBlank { FormatUtils.todayIso() },
            timestamp = now
        )
        dao.insertExpense(expense)
        enqueueSync(profile.uid, "expenses", expense.entryId, "upsert", BackupJsonHelper.expenseToJson(expense).toString(), now)
    }

    suspend fun deleteExpense(uid: String, expense: ExpenseEntity) {
        dao.deleteExpense(expense)
        enqueueSync(uid, "expenses", expense.entryId, "delete", JSONObject().put("entryId", expense.entryId).toString())
    }

    suspend fun saveAbiInsight(type: BusinessType, promptLabel: String, summaryJson: String, responseText: String) {
        dao.insertAbiInsight(
            AbiInsightEntity(
                profileType = type.key,
                promptLabel = promptLabel,
                summaryJson = summaryJson,
                responseText = responseText,
                date = FormatUtils.todayIso()
            )
        )
    }

    suspend fun seedProfileIfNeeded(uid: String, type: BusinessType, currencyCode: String, force: Boolean = false) {
        if (!force && dao.countStockForProfile(type.key) > 0) return
        val safeCode = IsoCurrencyCatalog.find(currencyCode).code
        clearProfileData(uid, type)
        when (type) {
            BusinessType.DEALER -> {
                val stk = MockSeedData.dealerStock(safeCode)
                val sal = MockSeedData.dealerSales(safeCode)
                val exp = MockSeedData.dealerExpenses(safeCode)
                dao.insertStockAll(stk)
                dao.insertSaleClosingAll(sal)
                dao.insertExpensesAll(exp)
                stk.forEach { enqueueSync(uid, "stock", it.entryId, "upsert", BackupJsonHelper.stockToJson(it).toString()) }
                sal.forEach { enqueueSync(uid, "sales", it.entryId, "upsert", BackupJsonHelper.saleToJson(it).toString()) }
                exp.forEach { enqueueSync(uid, "expenses", it.entryId, "upsert", BackupJsonHelper.expenseToJson(it).toString()) }
            }
            BusinessType.SHOP -> {
                val stk = MockSeedData.shopStock(safeCode)
                val sal = MockSeedData.shopSales(safeCode)
                val exp = MockSeedData.shopExpenses(safeCode)
                dao.insertStockAll(stk)
                dao.insertSaleClosingAll(sal)
                dao.insertExpensesAll(exp)
                stk.forEach { enqueueSync(uid, "stock", it.entryId, "upsert", BackupJsonHelper.stockToJson(it).toString()) }
                sal.forEach { enqueueSync(uid, "sales", it.entryId, "upsert", BackupJsonHelper.saleToJson(it).toString()) }
                exp.forEach { enqueueSync(uid, "expenses", it.entryId, "upsert", BackupJsonHelper.expenseToJson(it).toString()) }
            }
            BusinessType.ONLINE_SELLER -> {
                val stk = MockSeedData.onlineStock(safeCode)
                val ord = MockSeedData.onlineOrders(safeCode)
                val exp = MockSeedData.onlineExpenses(safeCode)
                dao.insertStockAll(stk)
                dao.insertOnlineOrdersAll(ord)
                dao.insertExpensesAll(exp)
                stk.forEach { enqueueSync(uid, "stock", it.entryId, "upsert", BackupJsonHelper.stockToJson(it).toString()) }
                ord.forEach { enqueueSync(uid, "orders", it.entryId, "upsert", BackupJsonHelper.orderToJson(it).toString()) }
                exp.forEach { enqueueSync(uid, "expenses", it.entryId, "upsert", BackupJsonHelper.expenseToJson(it).toString()) }
            }
        }
    }

    suspend fun seedAllProfiles(uid: String, currencyCode: String) {
        BusinessType.entries.forEach { seedProfileIfNeeded(uid, it, currencyCode, force = true) }
    }

    suspend fun clearProfileData(uid: String, type: BusinessType) {
        if (uid.isNotBlank()) {
            dao.getAllStock().filter { it.profileType == type.key }.forEach {
                enqueueSync(uid, "stock", it.entryId, "delete", JSONObject().put("entryId", it.entryId).toString())
            }
            dao.getAllSales().filter { it.profileType == type.key }.forEach {
                enqueueSync(uid, "sales", it.entryId, "delete", JSONObject().put("entryId", it.entryId).toString())
            }
            dao.getAllExpenses().filter { it.profileType == type.key }.forEach {
                enqueueSync(uid, "expenses", it.entryId, "delete", JSONObject().put("entryId", it.entryId).toString())
            }
            if (type == BusinessType.ONLINE_SELLER) {
                dao.getAllOrders().forEach {
                    enqueueSync(uid, "orders", it.entryId, "delete", JSONObject().put("entryId", it.entryId).toString())
                }
            }
        }
        dao.clearStockForProfile(type.key)
        dao.clearSalesForProfile(type.key)
        dao.clearExpensesForProfile(type.key)
        if (type == BusinessType.ONLINE_SELLER) {
            dao.clearOnlineOrders()
        }
    }

    /**
     * Exact multi-currency analytics computation:
     * - Never blindly sums entries of different ISO 4217 currencies.
     * - Computes per-currency breakdowns in `byCurrency`.
     * - If `convertToBase == true`, converts foreign entries using user-supplied `exchangeRates`
     *   (tracking any currencies lacking a rate in `missingRateCurrencies` and excluding them from the converted sum).
     * - Otherwise reports totals strictly for `reportingCurrencyCode`.
     */
    fun computeAnalytics(
        type: BusinessType,
        range: TimeRange,
        baseCurrencyCode: String,
        selectedReportingCurrency: String?,
        convertToBase: Boolean,
        exchangeRates: Map<String, Double>,
        stock: List<StockItemEntity>,
        sales: List<SaleClosingEntity>,
        orders: List<OnlineOrderEntity>,
        expenses: List<ExpenseEntity>
    ): AnalyticsSummary {
        val baseCode = IsoCurrencyCatalog.find(baseCurrencyCode).code
        val cutoffDate = dateDaysAgo(range.days - 1)
        val filteredSales = sales.filter { it.date >= cutoffDate }
        val filteredExpenses = expenses.filter { it.date >= cutoffDate }
        val filteredOrders = orders.filter { it.date >= cutoffDate }

        val distinctSet = linkedSetOf<String>()
        distinctSet.add(baseCode)
        stock.forEach { distinctSet.add(IsoCurrencyCatalog.find(it.currency).code) }
        sales.forEach { distinctSet.add(IsoCurrencyCatalog.find(it.currency).code) }
        orders.forEach { distinctSet.add(IsoCurrencyCatalog.find(it.currency).code) }
        expenses.forEach { distinctSet.add(IsoCurrencyCatalog.find(it.currency).code) }
        val distinctCurrencies = distinctSet.toList()

        // Group exact native totals per currency
        val byCurrency = distinctCurrencies.associateWith { code ->
            val cStockVal = stock.filter { it.currency.equals(code, true) }.sumOf { FormatUtils.stockBuyValue(it) }
            val cSales: Double
            val cCogs: Double
            if (type == BusinessType.ONLINE_SELLER) {
                val deliv = filteredOrders.filter { it.status == OrderStatus.DELIVERED.key && it.currency.equals(code, true) }
                cSales = deliv.sumOf { it.quantity * it.unitSellPrice }
                cCogs = deliv.sumOf { it.quantity * it.unitBuyPrice }
            } else {
                val sList = filteredSales.filter { it.currency.equals(code, true) }
                cSales = sList.sumOf { it.grossSales }
                cCogs = sList.sumOf { it.cogs }
            }
            val cExp = filteredExpenses.filter { it.currency.equals(code, true) }.sumOf { it.amount }
            val cGross = cSales - cCogs
            CurrencyBreakdown(
                currencyCode = code,
                totalSales = cSales,
                totalCogs = cCogs,
                grossProfit = cGross,
                totalExpenses = cExp,
                netIncome = cGross - cExp,
                stockValue = cStockVal
            )
        }

        val activeCode = if (convertToBase) {
            baseCode
        } else {
            val candidate = selectedReportingCurrency?.let { IsoCurrencyCatalog.find(it).code }
            if (candidate != null && candidate in distinctCurrencies) candidate else baseCode
        }

        val missingRates = mutableSetOf<String>()
        fun convertOrNull(amount: Double, entryCurrency: String): Double? {
            val code = IsoCurrencyCatalog.find(entryCurrency).code
            if (!convertToBase) {
                return if (code == activeCode) amount else null
            }
            if (code == baseCode) return amount
            val rate = exchangeRates[code]
            return if (rate != null && rate > 0.0) amount * rate else {
                missingRates.add(code)
                null
            }
        }

        val stockValue = stock.sumOf { item ->
            convertOrNull(FormatUtils.stockBuyValue(item), item.currency) ?: 0.0
        }
        val draftCount = stock.count { FormatUtils.isItemIncomplete(it) }
        val lowStockCount = stock.count {
            !FormatUtils.isItemIncomplete(it) &&
                it.quantity <= (if (type == BusinessType.DEALER) 8.0 else 12.0)
        }

        var totalSales = 0.0
        var totalCogs = 0.0
        val unitWiseSold = mutableMapOf<String, Double>()
        val productAgg = mutableMapOf<String, MutableList<Double>>() // [sold, rev, cogs]
        val productUnitLabel = mutableMapOf<String, String>()
        val productCurrency = mutableMapOf<String, String>()

        if (type == BusinessType.ONLINE_SELLER) {
            val delivered = filteredOrders.filter { it.status == OrderStatus.DELIVERED.key }
            delivered.forEach { o ->
                val convRev = convertOrNull(o.quantity * o.unitSellPrice, o.currency)
                val convCogs = convertOrNull(o.quantity * o.unitBuyPrice, o.currency)
                if (convRev != null && convCogs != null) {
                    totalSales += convRev
                    totalCogs += convCogs
                    unitWiseSold[o.unitType] = (unitWiseSold[o.unitType] ?: 0.0) + o.quantity
                    val agg = productAgg.getOrPut(o.productName) { mutableListOf(0.0, 0.0, 0.0) }
                    agg[0] += o.quantity
                    agg[1] += convRev
                    agg[2] += convCogs
                    productUnitLabel[o.productName] = o.unitType
                    productCurrency[o.productName] = activeCode
                }
            }
        } else {
            filteredSales.forEach { s ->
                val convRev = convertOrNull(s.grossSales, s.currency)
                val convCogs = convertOrNull(s.cogs, s.currency)
                if (convRev != null && convCogs != null) {
                    totalSales += convRev
                    totalCogs += convCogs
                    unitWiseSold[s.unitType] = (unitWiseSold[s.unitType] ?: 0.0) + s.soldQty
                    val agg = productAgg.getOrPut(s.productName) { mutableListOf(0.0, 0.0, 0.0) }
                    agg[0] += s.soldQty
                    agg[1] += convRev
                    agg[2] += convCogs
                    productUnitLabel[s.productName] = s.unitType
                    productCurrency[s.productName] = activeCode
                }
            }
        }

        val expenseByCategory = mutableMapOf<ExpenseCategory, Double>()
        var totalExpenses = 0.0
        filteredExpenses.forEach { e ->
            val conv = convertOrNull(e.amount, e.currency)
            if (conv != null) {
                totalExpenses += conv
                val cat = ExpenseCategory.fromKey(e.category)
                expenseByCategory[cat] = (expenseByCategory[cat] ?: 0.0) + conv
            }
        }

        val grossProfit = totalSales - totalCogs
        val netIncome = grossProfit - totalExpenses
        val marginPct = if (totalSales > 0.0) (netIncome / totalSales) * 100.0 else 0.0

        val topProducts = productAgg.map { (name, agg) ->
            val rev = agg[1]
            val cogs = agg[2]
            val prof = rev - cogs
            ProductPerformance(
                productName = name,
                unitLabel = productUnitLabel[name] ?: UnitType.PIECE.key,
                currencyCode = productCurrency[name] ?: activeCode,
                soldQty = agg[0],
                revenue = rev,
                cogs = cogs,
                profit = prof,
                marginPct = if (rev > 0.0) (prof / rev) * 100.0 else 0.0
            )
        }.sortedByDescending { it.revenue }

        val recentSoldNames = productAgg.keys.map { it.lowercase() }.toSet()
        val staleCutoff = dateDaysAgo(13)
        val slowMovingItems = stock.filter { item ->
            !FormatUtils.isItemIncomplete(item) &&
                item.quantity > 0 &&
                (item.date <= staleCutoff || item.productName.lowercase() !in recentSoldNames)
        }

        val chartPoints = buildChartPoints(type, range, sales, orders, expenses) { amt, cur ->
            convertOrNull(amt, cur) ?: 0.0
        }

        return AnalyticsSummary(
            range = range,
            reportingCurrencyCode = activeCode,
            totalSales = totalSales,
            totalCogs = totalCogs,
            grossProfit = grossProfit,
            totalExpenses = totalExpenses,
            netIncome = netIncome,
            marginPct = marginPct,
            stockValue = stockValue,
            draftCount = draftCount,
            lowStockCount = lowStockCount,
            pendingOrderCount = orders.count { it.status == OrderStatus.PENDING.key },
            inTransitOrderCount = orders.count { it.status == OrderStatus.IN_TRANSIT.key },
            deliveredOrderCount = orders.count { it.status == OrderStatus.DELIVERED.key },
            returnedGoodCount = orders.count { it.status == OrderStatus.RETURNED_GOOD.key },
            returnedDamagedCount = orders.count { it.status == OrderStatus.RETURNED_DAMAGED.key },
            chartPoints = chartPoints,
            topProducts = topProducts,
            slowMovingItems = slowMovingItems,
            expenseByCategory = expenseByCategory,
            unitWiseSold = unitWiseSold,
            distinctCurrencies = distinctCurrencies,
            byCurrency = byCurrency,
            convertedWithRates = convertToBase && distinctCurrencies.size > 1,
            missingRateCurrencies = missingRates.toList().sorted()
        )
    }

    private fun buildChartPoints(
        type: BusinessType,
        range: TimeRange,
        sales: List<SaleClosingEntity>,
        orders: List<OnlineOrderEntity>,
        expenses: List<ExpenseEntity>,
        convertAmt: (Double, String) -> Double
    ): List<ChartPoint> {
        val buckets = when (range) {
            TimeRange.DAILY -> listOf(
                dateDaysAgo(3) to "D-3",
                dateDaysAgo(2) to "D-2",
                dateDaysAgo(1) to "Yest",
                dateDaysAgo(0) to "Today"
            )
            TimeRange.WEEKLY -> (6 downTo 0).map { offset ->
                val d = dateDaysAgo(offset)
                d to d.takeLast(2)
            }
            TimeRange.MONTHLY -> listOf(
                dateDaysAgo(29) to "W1",
                dateDaysAgo(22) to "W2",
                dateDaysAgo(15) to "W3",
                dateDaysAgo(8) to "W4"
            )
            TimeRange.YEARLY -> listOf(
                dateDaysAgo(150) to "M-5",
                dateDaysAgo(120) to "M-4",
                dateDaysAgo(90) to "M-3",
                dateDaysAgo(60) to "M-2",
                dateDaysAgo(30) to "Last",
                dateDaysAgo(0) to "Now"
            )
        }

        return buckets.mapIndexed { idx, (startDate, label) ->
            val endDate = if (range == TimeRange.DAILY || range == TimeRange.WEEKLY) {
                startDate
            } else if (idx < buckets.lastIndex) {
                dateBefore(buckets[idx + 1].first)
            } else {
                FormatUtils.todayIso()
            }

            val rev: Double
            val cogs: Double
            if (type == BusinessType.ONLINE_SELLER) {
                val delivered = orders.filter {
                    it.status == OrderStatus.DELIVERED.key && it.date in startDate..endDate
                }
                rev = delivered.sumOf { convertAmt(it.quantity * it.unitSellPrice, it.currency) }
                cogs = delivered.sumOf { convertAmt(it.quantity * it.unitBuyPrice, it.currency) }
            } else {
                val matched = sales.filter { it.date in startDate..endDate }
                rev = matched.sumOf { convertAmt(it.grossSales, it.currency) }
                cogs = matched.sumOf { convertAmt(it.cogs, it.currency) }
            }
            val exp = expenses.filter { it.date in startDate..endDate }
                .sumOf { convertAmt(it.amount, it.currency) }
            ChartPoint(label = label, revenue = rev, cogs = cogs, netIncome = rev - cogs - exp)
        }
    }

    /**
     * Builds the compact, strictly grounded JSON summary sent to Gemini (ABI).
     * Never fabricates missing prices or unit sizes, and never mixes mismatched currencies.
     */
    fun buildAbiSummaryJson(
        profile: BusinessProfile,
        adminConfig: AdminConfig,
        stock: List<StockItemEntity>,
        sales: List<SaleClosingEntity>,
        orders: List<OnlineOrderEntity>,
        expenses: List<ExpenseEntity>,
        summary: AnalyticsSummary
    ): String {
        val root = JSONObject()
        root.put("business_type", profile.businessType.key)
        profile.shopSubtype?.let { root.put("shop_subtype", it.key) }
        root.put("business_name", profile.businessName)
        root.put("base_currency_code", profile.defaultCurrencyCode)
        root.put("reporting_currency_code", summary.reportingCurrencyCode)
        root.put("period", summary.range.key)
        root.put(
            "mindset_weights",
            JSONObject()
                .put("rich_dad_cashflow_pct", adminConfig.abiRichDadWeight)
                .put("psychology_of_money_pct", adminConfig.abiPsychMoneyWeight)
                .put("execution_negotiation_pct", adminConfig.abiExecutionWeight)
        )
        root.put(
            "ledger_totals",
            JSONObject()
                .put("currency_code", summary.reportingCurrencyCode)
                .put("total_sales", summary.totalSales.roundToLong())
                .put("cogs", summary.totalCogs.roundToLong())
                .put("gross_profit", summary.grossProfit.roundToLong())
                .put("total_expenses", summary.totalExpenses.roundToLong())
                .put("net_income", summary.netIncome.roundToLong())
                .put("margin_pct", ((summary.marginPct * 10).roundToLong() / 10.0))
                .put("active_stock_buy_value", summary.stockValue.roundToLong())
                .put("draft_incomplete_count", summary.draftCount)
        )

        if (summary.distinctCurrencies.size > 1) {
            val curBreakdownArr = JSONArray()
            summary.byCurrency.forEach { (code, b) ->
                curBreakdownArr.put(
                    JSONObject()
                        .put("currency_code", code)
                        .put("total_sales", b.totalSales.roundToLong())
                        .put("net_income", b.netIncome.roundToLong())
                        .put("stock_value", b.stockValue.roundToLong())
                )
            }
            root.put("by_currency_totals", curBreakdownArr)
        }

        val stockArr = JSONArray()
        stock.take(12).forEach { s ->
            val obj = JSONObject()
                .put("product", s.productName)
                .put("unit", s.unitType)
                .put("qty", s.quantity)
                .put("currency_code", s.currency)
                .put("status", s.status)
            if (s.unitSize != null) obj.put("unit_size", "${FormatUtils.formatQty(s.unitSize)}${s.unitSizeUnit}")
            if (s.pcsPerCarton != null) obj.put("pcs_per_carton", s.pcsPerCarton)
            if (s.sourceContainerCount != null && s.sourceUnitType != null) {
                obj.put("source_containers", "${FormatUtils.formatQty(s.sourceContainerCount)} ${s.sourceUnitType}")
            }
            if (s.buyPrice != null) obj.put("buy_price", s.buyPrice.roundToLong())
            if (s.sellPrice != null) obj.put("sell_price", s.sellPrice.roundToLong())
            stockArr.put(obj)
        }
        root.put("stock_items", stockArr)

        if (profile.businessType == BusinessType.ONLINE_SELLER) {
            root.put(
                "online_orders",
                JSONObject()
                    .put("pending", orders.count { it.status == OrderStatus.PENDING.key })
                    .put("in_transit", orders.count { it.status == OrderStatus.IN_TRANSIT.key })
                    .put("delivered", orders.count { it.status == OrderStatus.DELIVERED.key })
                    .put("returned_good", orders.count { it.status == OrderStatus.RETURNED_GOOD.key })
                    .put("returned_damaged", orders.count { it.status == OrderStatus.RETURNED_DAMAGED.key })
            )
        } else {
            val recentClosings = JSONArray()
            sales.take(6).forEach { c ->
                recentClosings.put(
                    JSONObject()
                        .put("product", c.productName)
                        .put("date", c.date)
                        .put("unit", c.unitType)
                        .put("currency_code", c.currency)
                        .put("sold_qty", c.soldQty)
                        .put("gross_sales", c.grossSales.roundToLong())
                        .put("gross_profit", c.grossProfit.roundToLong())
                )
            }
            root.put("recent_closings", recentClosings)
        }

        val expObj = JSONObject()
        summary.expenseByCategory.forEach { (cat, amt) ->
            expObj.put(cat.key, amt.roundToLong())
        }
        root.put("expenses_by_category", expObj)

        val slowArr = JSONArray()
        summary.slowMovingItems.take(5).forEach { slowArr.put(it.productName) }
        root.put("slow_moving_products", slowArr)

        return root.toString(2)
    }

    private fun dateDaysAgo(days: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -days)
        return isoFmt.format(cal.time)
    }

    private fun dateBefore(isoDate: String): String = try {
        val parsed = isoFmt.parse(isoDate)
        val cal = Calendar.getInstance()
        if (parsed != null) cal.time = parsed
        cal.add(Calendar.DAY_OF_YEAR, -1)
        isoFmt.format(cal.time)
    } catch (_: Exception) {
        isoDate
    }
}

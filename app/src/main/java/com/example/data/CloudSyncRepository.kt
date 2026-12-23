package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import org.json.JSONObject

data class CloudBackupSnapshot(
    val profile: BusinessProfile?,
    val stockItems: List<StockItemEntity>,
    val salesClosings: List<SaleClosingEntity>,
    val onlineOrders: List<OnlineOrderEntity>,
    val expenses: List<ExpenseEntity>,
    val exchangeRates: Map<String, Double>
)

/**
 * Cloud sync/backup repository backed by the provisioned named Firestore database.
 * Strictly isolated per authenticated Google user UID under /users/{uid}/...
 */
class CloudSyncRepository(
    private val db: FirebaseFirestore
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Google Sign-In required before cloud sync.")

    suspend fun fetchProfile(uid: String): Result<BusinessProfile?> {
        val path = "users/$uid"
        return try {
            val snap = db.collection("users").document(uid).get().await()
            if (!snap.exists()) return Result.success(null)
            val data = snap.data ?: return Result.success(null)
            val profile = BusinessProfile(
                onboardingCompleted = true,
                uid = uid,
                businessType = BusinessType.fromKey(data["businessType"] as? String),
                shopSubtype = ShopSubtype.fromKey(data["shopSubtype"] as? String),
                businessName = (data["businessName"] as? String).orEmpty(),
                ownerName = (data["ownerName"] as? String).orEmpty(),
                defaultCurrencyCode = ((data["defaultCurrencyCode"] as? String) ?: "BDT").uppercase(),
                dailyClosingTime = (data["dailyClosingTime"] as? String) ?: "21:00",
                language = AppLanguage.fromCode(data["language"] as? String)
            )
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun pushProfile(profile: BusinessProfile): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            val existing = ref.get().await()
            val safeName = profile.businessName.trim().ifBlank { "My Business" }.take(120)
            val safeOwner = profile.ownerName.trim().ifBlank { "Owner" }.take(120)
            val safeCode = IsoCurrencyCatalog.find(profile.defaultCurrencyCode).code
            val safeClosing = profile.dailyClosingTime.trim().ifBlank { "21:00" }.take(10)
            val subtypeKey = if (profile.businessType == BusinessType.SHOP) {
                profile.shopSubtype?.key
            } else {
                null
            }

            if (existing.exists()) {
                val updateMap = mutableMapOf<String, Any>(
                    "businessType" to profile.businessType.key,
                    "businessName" to safeName,
                    "ownerName" to safeOwner,
                    "defaultCurrencyCode" to safeCode,
                    "dailyClosingTime" to safeClosing,
                    "language" to profile.language.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (subtypeKey != null) updateMap["shopSubtype"] = subtypeKey
                ref.update(updateMap).await()
            } else {
                val createMap = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "businessType" to profile.businessType.key,
                    "businessName" to safeName,
                    "ownerName" to safeOwner,
                    "defaultCurrencyCode" to safeCode,
                    "dailyClosingTime" to safeClosing,
                    "language" to profile.language.code,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (subtypeKey != null) createMap["shopSubtype"] = subtypeKey
                ref.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun pushQueueItem(item: SyncQueueEntity): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/${item.entityType}/${item.entryId}"
        return try {
            val uid = requireUserId()
            if (uid != item.uid) {
                return Result.failure(IllegalStateException("Queue item UID mismatch"))
            }
            val collectionName = when (item.entityType) {
                "profile" -> return pushProfileFromJson(uid, item.payloadJson)
                "stock" -> "stock"
                "sales" -> "sales"
                "orders" -> "orders"
                "expenses" -> "expenses"
                "exchange_rate" -> return pushExchangeRateFromJson(uid, item.entryId, item.payloadJson)
                else -> return Result.success(Unit)
            }

            val ref = db.collection("users").document(uid).collection(collectionName).document(item.entryId)
            path = ref.path
            if (item.operation == "delete") {
                ref.delete().await()
                return Result.success(Unit)
            }

            val json = JSONObject(item.payloadJson)
            val dataMap = jsonToFirestoreMap(uid, item.entryId, collectionName, json, item.updatedAt)
            val existing = ref.get().await()
            if (existing.exists()) {
                val updateOnly = dataMap.toMutableMap().apply {
                    remove("userId")
                    remove("entryId")
                    remove("createdAt")
                }
                ref.update(updateOnly).await()
            } else {
                ref.set(dataMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun pushProfileFromJson(uid: String, payloadJson: String): Result<Unit> {
        val j = JSONObject(payloadJson)
        val profile = BusinessProfile(
            onboardingCompleted = true,
            uid = uid,
            businessType = BusinessType.fromKey(j.optString("businessType")),
            shopSubtype = ShopSubtype.fromKey(j.optString("shopSubtype").takeIf { it.isNotBlank() }),
            businessName = j.optString("businessName"),
            ownerName = j.optString("ownerName"),
            defaultCurrencyCode = j.optString("defaultCurrencyCode", "BDT"),
            dailyClosingTime = j.optString("dailyClosingTime", "21:00"),
            language = AppLanguage.fromCode(j.optString("language", "en"))
        )
        return pushProfile(profile)
    }

    private suspend fun pushExchangeRateFromJson(uid: String, currencyCode: String, payloadJson: String): Result<Unit> {
        val safeCode = IsoCurrencyCatalog.find(currencyCode).code
        val path = "users/$uid/exchangeRates/$safeCode"
        return try {
            val j = JSONObject(payloadJson)
            val rate = j.optDouble("rateToBase", 1.0)
            val ref = db.collection("users").document(uid).collection("exchangeRates").document(safeCode)
            if (rate <= 0.0) {
                ref.delete().await()
            } else {
                val existing = ref.get().await()
                if (existing.exists()) {
                    ref.update(mapOf("rateToBase" to rate, "updatedAt" to FieldValue.serverTimestamp())).await()
                } else {
                    ref.set(
                        mapOf(
                            "userId" to uid,
                            "currencyCode" to safeCode,
                            "rateToBase" to rate,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun pullFullBackup(uid: String): Result<CloudBackupSnapshot> {
        val basePath = "users/$uid"
        return try {
            val profile = fetchProfile(uid).getOrNull()
            val userDoc = db.collection("users").document(uid)

            val stockDocs = userDoc.collection("stock").get().await().documents
            val salesDocs = userDoc.collection("sales").get().await().documents
            val orderDocs = userDoc.collection("orders").get().await().documents
            val expenseDocs = userDoc.collection("expenses").get().await().documents
            val rateDocs = userDoc.collection("exchangeRates").get().await().documents

            val stock = stockDocs.mapNotNull { docToStock(it) }
            val sales = salesDocs.mapNotNull { docToSale(it) }
            val orders = orderDocs.mapNotNull { docToOrder(it) }
            val expenses = expenseDocs.mapNotNull { docToExpense(it) }
            val rates = rateDocs.mapNotNull { d ->
                val code = d.getString("currencyCode") ?: return@mapNotNull null
                val rate = (d.data?.get("rateToBase") as? Number)?.toDouble() ?: return@mapNotNull null
                code to rate
            }.toMap()

            Result.success(
                CloudBackupSnapshot(
                    profile = profile,
                    stockItems = stock,
                    salesClosings = sales,
                    onlineOrders = orders,
                    expenses = expenses,
                    exchangeRates = rates
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, basePath)
            Result.failure(e)
        }
    }

    private fun jsonToFirestoreMap(
        uid: String,
        entryId: String,
        collection: String,
        j: JSONObject,
        clientUpdatedAt: Long
    ): Map<String, Any> {
        val base = mutableMapOf<String, Any>(
            "userId" to uid,
            "entryId" to entryId,
            "clientUpdatedAt" to clientUpdatedAt,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        when (collection) {
            "stock" -> {
                base["profileType"] = j.optString("profileType", "dealer")
                base["productName"] = j.optString("productName", "Product").take(160)
                base["unitType"] = j.optString("unitType", "Piece").take(40)
                base["quantity"] = j.optDouble("quantity", 0.0).coerceAtLeast(0.0)
                if (!j.isNull("unitSize")) base["unitSize"] = j.optDouble("unitSize", 0.0).coerceAtLeast(0.0)
                base["unitSizeUnit"] = j.optString("unitSizeUnit", "kg").take(20)
                if (!j.isNull("pcsPerCarton")) base["pcsPerCarton"] = j.optInt("pcsPerCarton", 0).coerceAtLeast(0)
                if (!j.isNull("sourceUnitType") && j.optString("sourceUnitType").isNotBlank()) {
                    base["sourceUnitType"] = j.optString("sourceUnitType").take(40)
                }
                if (!j.isNull("sourceContainerCount")) {
                    base["sourceContainerCount"] = j.optDouble("sourceContainerCount", 0.0).coerceAtLeast(0.0)
                }
                base["currencyCode"] = IsoCurrencyCatalog.find(j.optString("currencyCode", "BDT")).code
                if (!j.isNull("buyPrice")) base["buyPrice"] = j.optDouble("buyPrice", 0.0).coerceAtLeast(0.0)
                if (!j.isNull("sellPrice")) base["sellPrice"] = j.optDouble("sellPrice", 0.0).coerceAtLeast(0.0)
                base["date"] = j.optString("date", FormatUtils.todayIso()).take(20)
                base["status"] = if (j.optString("status") == "draft_pending_price") "draft_pending_price" else "active"
                base["notes"] = j.optString("notes", "").take(500)
            }
            "sales" -> {
                base["profileType"] = j.optString("profileType", "dealer")
                if (!j.isNull("stockEntryId") && j.optString("stockEntryId").isNotBlank()) {
                    base["stockEntryId"] = j.optString("stockEntryId").take(128)
                }
                base["productName"] = j.optString("productName", "Product").take(160)
                base["date"] = j.optString("date", FormatUtils.todayIso()).take(20)
                base["unitType"] = j.optString("unitType", "Piece").take(40)
                if (!j.isNull("pcsPerCarton")) base["pcsPerCarton"] = j.optInt("pcsPerCarton", 0).coerceAtLeast(0)
                if (!j.isNull("unitSize")) base["unitSize"] = j.optDouble("unitSize", 0.0).coerceAtLeast(0.0)
                base["unitSizeUnit"] = j.optString("unitSizeUnit", "pcs").take(20)
                base["dispatchedQty"] = j.optDouble("dispatchedQty", 0.0).coerceAtLeast(0.0)
                base["returnedQty"] = j.optDouble("returnedQty", 0.0).coerceAtLeast(0.0)
                base["openingQty"] = j.optDouble("openingQty", 0.0).coerceAtLeast(0.0)
                base["closingQty"] = j.optDouble("closingQty", 0.0).coerceAtLeast(0.0)
                base["soldQty"] = j.optDouble("soldQty", 0.0).coerceAtLeast(0.0)
                base["effectiveBuyPrice"] = j.optDouble("effectiveBuyPrice", 0.0).coerceAtLeast(0.0)
                base["effectiveSellPrice"] = j.optDouble("effectiveSellPrice", 0.0).coerceAtLeast(0.0)
                base["grossSales"] = j.optDouble("grossSales", 0.0)
                base["cogs"] = j.optDouble("cogs", 0.0)
                base["grossProfit"] = j.optDouble("grossProfit", 0.0)
                base["currencyCode"] = IsoCurrencyCatalog.find(j.optString("currencyCode", "BDT")).code
                base["source"] = j.optString("source", "closing").take(40)
                base["notes"] = j.optString("notes", "").take(500)
            }
            "orders" -> {
                base["orderRef"] = j.optString("orderRef", "ORD-000").take(60)
                base["customerName"] = j.optString("customerName", "Customer").take(120)
                if (!j.isNull("stockEntryId") && j.optString("stockEntryId").isNotBlank()) {
                    base["stockEntryId"] = j.optString("stockEntryId").take(128)
                }
                base["productName"] = j.optString("productName", "Product").take(160)
                base["unitType"] = j.optString("unitType", "Piece").take(40)
                base["quantity"] = j.optDouble("quantity", 0.0).coerceAtLeast(0.0)
                base["unitSellPrice"] = j.optDouble("unitSellPrice", 0.0).coerceAtLeast(0.0)
                base["unitBuyPrice"] = j.optDouble("unitBuyPrice", 0.0).coerceAtLeast(0.0)
                base["deliveryCharge"] = j.optDouble("deliveryCharge", 0.0).coerceAtLeast(0.0)
                base["status"] = OrderStatus.fromKey(j.optString("status")).key
                base["date"] = j.optString("date", FormatUtils.todayIso()).take(20)
                base["currencyCode"] = IsoCurrencyCatalog.find(j.optString("currencyCode", "BDT")).code
                base["notes"] = j.optString("notes", "").take(500)
            }
            "expenses" -> {
                base["profileType"] = j.optString("profileType", "dealer")
                base["category"] = j.optString("category", "other").take(40)
                base["description"] = j.optString("description", "Expense").take(240)
                base["amount"] = j.optDouble("amount", 0.0).coerceAtLeast(0.0)
                base["currencyCode"] = IsoCurrencyCatalog.find(j.optString("currencyCode", "BDT")).code
                base["date"] = j.optString("date", FormatUtils.todayIso()).take(20)
            }
        }
        return base
    }

    private fun docToStock(doc: DocumentSnapshot): StockItemEntity? {
        val d = doc.data ?: return null
        val entryId = (d["entryId"] as? String) ?: doc.id
        return StockItemEntity(
            entryId = entryId,
            profileType = (d["profileType"] as? String) ?: BusinessType.DEALER.key,
            productName = (d["productName"] as? String) ?: return null,
            unitType = (d["unitType"] as? String) ?: UnitType.PIECE.key,
            quantity = (d["quantity"] as? Number)?.toDouble() ?: 0.0,
            unitSize = (d["unitSize"] as? Number)?.toDouble(),
            unitSizeUnit = (d["unitSizeUnit"] as? String) ?: SizeUnit.KG.key,
            pcsPerCarton = (d["pcsPerCarton"] as? Number)?.toInt(),
            sourceUnitType = d["sourceUnitType"] as? String,
            sourceContainerCount = (d["sourceContainerCount"] as? Number)?.toDouble(),
            currency = (d["currencyCode"] as? String) ?: "BDT",
            buyPrice = (d["buyPrice"] as? Number)?.toDouble(),
            sellPrice = (d["sellPrice"] as? Number)?.toDouble(),
            date = (d["date"] as? String) ?: FormatUtils.todayIso(),
            status = (d["status"] as? String) ?: StockStatus.ACTIVE.key,
            notes = (d["notes"] as? String).orEmpty(),
            updatedAt = (d["clientUpdatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
        )
    }

    private fun docToSale(doc: DocumentSnapshot): SaleClosingEntity? {
        val d = doc.data ?: return null
        val entryId = (d["entryId"] as? String) ?: doc.id
        return SaleClosingEntity(
            entryId = entryId,
            profileType = (d["profileType"] as? String) ?: BusinessType.DEALER.key,
            stockEntryId = d["stockEntryId"] as? String,
            productName = (d["productName"] as? String) ?: return null,
            date = (d["date"] as? String) ?: FormatUtils.todayIso(),
            unitType = (d["unitType"] as? String) ?: UnitType.PIECE.key,
            pcsPerCarton = (d["pcsPerCarton"] as? Number)?.toInt(),
            unitSize = (d["unitSize"] as? Number)?.toDouble(),
            unitSizeUnit = (d["unitSizeUnit"] as? String) ?: SizeUnit.PCS.key,
            dispatchedQty = (d["dispatchedQty"] as? Number)?.toDouble() ?: 0.0,
            returnedQty = (d["returnedQty"] as? Number)?.toDouble() ?: 0.0,
            openingQty = (d["openingQty"] as? Number)?.toDouble() ?: 0.0,
            closingQty = (d["closingQty"] as? Number)?.toDouble() ?: 0.0,
            soldQty = (d["soldQty"] as? Number)?.toDouble() ?: 0.0,
            effectiveBuyPrice = (d["effectiveBuyPrice"] as? Number)?.toDouble() ?: 0.0,
            effectiveSellPrice = (d["effectiveSellPrice"] as? Number)?.toDouble() ?: 0.0,
            grossSales = (d["grossSales"] as? Number)?.toDouble() ?: 0.0,
            cogs = (d["cogs"] as? Number)?.toDouble() ?: 0.0,
            grossProfit = (d["grossProfit"] as? Number)?.toDouble() ?: 0.0,
            currency = (d["currencyCode"] as? String) ?: "BDT",
            source = (d["source"] as? String) ?: "closing",
            notes = (d["notes"] as? String).orEmpty(),
            timestamp = (d["clientUpdatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
        )
    }

    private fun docToOrder(doc: DocumentSnapshot): OnlineOrderEntity? {
        val d = doc.data ?: return null
        val entryId = (d["entryId"] as? String) ?: doc.id
        return OnlineOrderEntity(
            entryId = entryId,
            orderRef = (d["orderRef"] as? String) ?: "ORD",
            customerName = (d["customerName"] as? String) ?: "Customer",
            stockEntryId = d["stockEntryId"] as? String,
            productName = (d["productName"] as? String) ?: return null,
            unitType = (d["unitType"] as? String) ?: UnitType.PIECE.key,
            quantity = (d["quantity"] as? Number)?.toDouble() ?: 0.0,
            unitSellPrice = (d["unitSellPrice"] as? Number)?.toDouble() ?: 0.0,
            unitBuyPrice = (d["unitBuyPrice"] as? Number)?.toDouble() ?: 0.0,
            deliveryCharge = (d["deliveryCharge"] as? Number)?.toDouble() ?: 0.0,
            status = (d["status"] as? String) ?: OrderStatus.PENDING.key,
            date = (d["date"] as? String) ?: FormatUtils.todayIso(),
            currency = (d["currencyCode"] as? String) ?: "BDT",
            notes = (d["notes"] as? String).orEmpty(),
            timestamp = (d["clientUpdatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
        )
    }

    private fun docToExpense(doc: DocumentSnapshot): ExpenseEntity? {
        val d = doc.data ?: return null
        val entryId = (d["entryId"] as? String) ?: doc.id
        return ExpenseEntity(
            entryId = entryId,
            profileType = (d["profileType"] as? String) ?: BusinessType.DEALER.key,
            category = (d["category"] as? String) ?: ExpenseCategory.OTHER.key,
            description = (d["description"] as? String) ?: "Expense",
            amount = (d["amount"] as? Number)?.toDouble() ?: 0.0,
            currency = (d["currencyCode"] as? String) ?: "BDT",
            date = (d["date"] as? String) ?: FormatUtils.todayIso(),
            timestamp = (d["clientUpdatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
        )
    }
}

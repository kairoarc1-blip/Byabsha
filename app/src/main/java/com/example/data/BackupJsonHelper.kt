package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

object BackupJsonHelper {
    private const val BACKUP_VERSION = 2

    fun exportJson(
        profile: BusinessProfile,
        stock: List<StockItemEntity>,
        sales: List<SaleClosingEntity>,
        orders: List<OnlineOrderEntity>,
        expenses: List<ExpenseEntity>,
        exchangeRates: Map<String, Double>
    ): String {
        val root = JSONObject()
        root.put("backupVersion", BACKUP_VERSION)
        root.put("exportedAt", System.currentTimeMillis())
        root.put(
            "profile",
            JSONObject().apply {
                put("businessType", profile.businessType.key)
                put("shopSubtype", profile.shopSubtype?.key ?: "")
                put("businessName", profile.businessName)
                put("ownerName", profile.ownerName)
                put("defaultCurrencyCode", profile.defaultCurrencyCode)
                put("dailyOpeningTime", profile.dailyOpeningTime)
                put("dailyClosingTime", profile.dailyClosingTime)
                put("language", profile.language.code)
            }
        )

        val ratesObj = JSONObject()
        exchangeRates.forEach { (k, v) -> ratesObj.put(k, v) }
        root.put("exchangeRates", ratesObj)

        root.put("stock", JSONArray().apply { stock.forEach { put(stockToJson(it)) } })
        root.put("sales", JSONArray().apply { sales.forEach { put(saleToJson(it)) } })
        root.put("orders", JSONArray().apply { orders.forEach { put(orderToJson(it)) } })
        root.put("expenses", JSONArray().apply { expenses.forEach { put(expenseToJson(it)) } })
        return root.toString(2)
    }

    fun parseBackupJson(raw: String, uid: String): Result<CloudBackupSnapshot> = try {
        val root = JSONObject(raw)
        val pObj = root.optJSONObject("profile")
        val profile = pObj?.let {
            BusinessProfile(
                onboardingCompleted = true,
                uid = uid,
                businessType = BusinessType.fromKey(it.optString("businessType")),
                shopSubtype = ShopSubtype.fromKey(it.optString("shopSubtype").takeIf { s -> s.isNotBlank() }),
                businessName = it.optString("businessName", "Byabsha"),
                ownerName = it.optString("ownerName", "Owner"),
                defaultCurrencyCode = IsoCurrencyCatalog.find(it.optString("defaultCurrencyCode", "BDT")).code,
                dailyOpeningTime = it.optString("dailyOpeningTime", "09:00"),
                dailyClosingTime = it.optString("dailyClosingTime", "21:00"),
                language = AppLanguage.fromCode(it.optString("language", "en"))
            )
        }

        val ratesMap = mutableMapOf<String, Double>()
        root.optJSONObject("exchangeRates")?.let { r ->
            r.keys().forEach { k ->
                val v = r.optDouble(k, -1.0)
                if (v > 0.0) ratesMap[k.uppercase()] = v
            }
        }

        val stock = mutableListOf<StockItemEntity>()
        root.optJSONArray("stock")?.let { arr ->
            for (i in 0 until arr.length()) {
                val j = arr.getJSONObject(i)
                stock.add(
                    StockItemEntity(
                        entryId = j.optString("entryId").ifBlank { "stk_${UUID.randomUUID()}" },
                        profileType = j.optString("profileType", BusinessType.DEALER.key),
                        productName = j.optString("productName", "Product"),
                        unitType = j.optString("unitType", UnitType.PIECE.key),
                        quantity = j.optDouble("quantity", 0.0),
                        unitSize = if (j.isNull("unitSize")) null else j.optDouble("unitSize"),
                        unitSizeUnit = j.optString("unitSizeUnit", SizeUnit.KG.key),
                        pcsPerCarton = if (j.isNull("pcsPerCarton")) null else j.optInt("pcsPerCarton"),
                        sourceUnitType = j.optString("sourceUnitType").takeIf { it.isNotBlank() && it != "null" },
                        sourceContainerCount = if (j.isNull("sourceContainerCount")) null else j.optDouble("sourceContainerCount"),
                        currency = IsoCurrencyCatalog.find(j.optString("currencyCode", j.optString("currency", "BDT"))).code,
                        buyPrice = if (j.isNull("buyPrice")) null else j.optDouble("buyPrice"),
                        sellPrice = if (j.isNull("sellPrice")) null else j.optDouble("sellPrice"),
                        date = j.optString("date", FormatUtils.todayIso()),
                        status = j.optString("status", StockStatus.ACTIVE.key),
                        notes = j.optString("notes", ""),
                        updatedAt = j.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val sales = mutableListOf<SaleClosingEntity>()
        root.optJSONArray("sales")?.let { arr ->
            for (i in 0 until arr.length()) {
                val j = arr.getJSONObject(i)
                sales.add(
                    SaleClosingEntity(
                        entryId = j.optString("entryId").ifBlank { "sal_${UUID.randomUUID()}" },
                        profileType = j.optString("profileType", BusinessType.DEALER.key),
                        stockEntryId = j.optString("stockEntryId").takeIf { it.isNotBlank() && it != "null" },
                        productName = j.optString("productName", "Product"),
                        date = j.optString("date", FormatUtils.todayIso()),
                        unitType = j.optString("unitType", UnitType.PIECE.key),
                        pcsPerCarton = if (j.isNull("pcsPerCarton")) null else j.optInt("pcsPerCarton"),
                        unitSize = if (j.isNull("unitSize")) null else j.optDouble("unitSize"),
                        unitSizeUnit = j.optString("unitSizeUnit", SizeUnit.PCS.key),
                        dispatchedQty = j.optDouble("dispatchedQty", 0.0),
                        returnedQty = j.optDouble("returnedQty", 0.0),
                        openingQty = j.optDouble("openingQty", 0.0),
                        closingQty = j.optDouble("closingQty", 0.0),
                        soldQty = j.optDouble("soldQty", 0.0),
                        effectiveBuyPrice = j.optDouble("effectiveBuyPrice", 0.0),
                        effectiveSellPrice = j.optDouble("effectiveSellPrice", 0.0),
                        grossSales = j.optDouble("grossSales", 0.0),
                        cogs = j.optDouble("cogs", 0.0),
                        grossProfit = j.optDouble("grossProfit", 0.0),
                        currency = IsoCurrencyCatalog.find(j.optString("currencyCode", j.optString("currency", "BDT"))).code,
                        source = j.optString("source", "closing"),
                        notes = j.optString("notes", ""),
                        timestamp = j.optLong("timestamp", System.currentTimeMillis())
                    )
                )
            }
        }

        val orders = mutableListOf<OnlineOrderEntity>()
        root.optJSONArray("orders")?.let { arr ->
            for (i in 0 until arr.length()) {
                val j = arr.getJSONObject(i)
                orders.add(
                    OnlineOrderEntity(
                        entryId = j.optString("entryId").ifBlank { "ord_${UUID.randomUUID()}" },
                        orderRef = j.optString("orderRef", "ORD"),
                        customerName = j.optString("customerName", "Customer"),
                        stockEntryId = j.optString("stockEntryId").takeIf { it.isNotBlank() && it != "null" },
                        productName = j.optString("productName", "Product"),
                        unitType = j.optString("unitType", UnitType.PIECE.key),
                        quantity = j.optDouble("quantity", 0.0),
                        unitSellPrice = j.optDouble("unitSellPrice", 0.0),
                        unitBuyPrice = j.optDouble("unitBuyPrice", 0.0),
                        deliveryCharge = j.optDouble("deliveryCharge", 0.0),
                        status = j.optString("status", OrderStatus.PENDING.key),
                        date = j.optString("date", FormatUtils.todayIso()),
                        currency = IsoCurrencyCatalog.find(j.optString("currencyCode", j.optString("currency", "BDT"))).code,
                        notes = j.optString("notes", ""),
                        timestamp = j.optLong("timestamp", System.currentTimeMillis())
                    )
                )
            }
        }

        val expenses = mutableListOf<ExpenseEntity>()
        root.optJSONArray("expenses")?.let { arr ->
            for (i in 0 until arr.length()) {
                val j = arr.getJSONObject(i)
                expenses.add(
                    ExpenseEntity(
                        entryId = j.optString("entryId").ifBlank { "exp_${UUID.randomUUID()}" },
                        profileType = j.optString("profileType", BusinessType.DEALER.key),
                        category = j.optString("category", ExpenseCategory.OTHER.key),
                        description = j.optString("description", "Expense"),
                        amount = j.optDouble("amount", 0.0),
                        currency = IsoCurrencyCatalog.find(j.optString("currencyCode", j.optString("currency", "BDT"))).code,
                        date = j.optString("date", FormatUtils.todayIso()),
                        timestamp = j.optLong("timestamp", System.currentTimeMillis())
                    )
                )
            }
        }

        Result.success(CloudBackupSnapshot(profile, stock, sales, orders, expenses, ratesMap))
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun stockToJson(s: StockItemEntity): JSONObject = JSONObject().apply {
        put("entryId", s.entryId)
        put("profileType", s.profileType)
        put("productName", s.productName)
        put("unitType", s.unitType)
        put("quantity", s.quantity)
        put("unitSize", s.unitSize ?: JSONObject.NULL)
        put("unitSizeUnit", s.unitSizeUnit)
        put("pcsPerCarton", s.pcsPerCarton ?: JSONObject.NULL)
        put("sourceUnitType", s.sourceUnitType ?: JSONObject.NULL)
        put("sourceContainerCount", s.sourceContainerCount ?: JSONObject.NULL)
        put("currencyCode", s.currency)
        put("buyPrice", s.buyPrice ?: JSONObject.NULL)
        put("sellPrice", s.sellPrice ?: JSONObject.NULL)
        put("date", s.date)
        put("status", s.status)
        put("notes", s.notes)
        put("updatedAt", s.updatedAt)
    }

    fun saleToJson(s: SaleClosingEntity): JSONObject = JSONObject().apply {
        put("entryId", s.entryId)
        put("profileType", s.profileType)
        put("stockEntryId", s.stockEntryId ?: JSONObject.NULL)
        put("productName", s.productName)
        put("date", s.date)
        put("unitType", s.unitType)
        put("pcsPerCarton", s.pcsPerCarton ?: JSONObject.NULL)
        put("unitSize", s.unitSize ?: JSONObject.NULL)
        put("unitSizeUnit", s.unitSizeUnit)
        put("dispatchedQty", s.dispatchedQty)
        put("returnedQty", s.returnedQty)
        put("openingQty", s.openingQty)
        put("closingQty", s.closingQty)
        put("soldQty", s.soldQty)
        put("effectiveBuyPrice", s.effectiveBuyPrice)
        put("effectiveSellPrice", s.effectiveSellPrice)
        put("grossSales", s.grossSales)
        put("cogs", s.cogs)
        put("grossProfit", s.grossProfit)
        put("currencyCode", s.currency)
        put("source", s.source)
        put("notes", s.notes)
        put("timestamp", s.timestamp)
    }

    fun orderToJson(o: OnlineOrderEntity): JSONObject = JSONObject().apply {
        put("entryId", o.entryId)
        put("orderRef", o.orderRef)
        put("customerName", o.customerName)
        put("stockEntryId", o.stockEntryId ?: JSONObject.NULL)
        put("productName", o.productName)
        put("unitType", o.unitType)
        put("quantity", o.quantity)
        put("unitSellPrice", o.unitSellPrice)
        put("unitBuyPrice", o.unitBuyPrice)
        put("deliveryCharge", o.deliveryCharge)
        put("status", o.status)
        put("date", o.date)
        put("currencyCode", o.currency)
        put("notes", o.notes)
        put("timestamp", o.timestamp)
    }

    fun expenseToJson(e: ExpenseEntity): JSONObject = JSONObject().apply {
        put("entryId", e.entryId)
        put("profileType", e.profileType)
        put("category", e.category)
        put("description", e.description)
        put("amount", e.amount)
        put("currencyCode", e.currency)
        put("date", e.date)
        put("timestamp", e.timestamp)
    }

    fun profileToJson(p: BusinessProfile): JSONObject = JSONObject().apply {
        put("businessType", p.businessType.key)
        put("shopSubtype", p.shopSubtype?.key ?: "")
        put("businessName", p.businessName)
        put("ownerName", p.ownerName)
        put("defaultCurrencyCode", p.defaultCurrencyCode)
        put("dailyClosingTime", p.dailyClosingTime)
        put("language", p.language.code)
    }
}

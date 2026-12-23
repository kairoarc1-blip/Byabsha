package com.example.data

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class BusinessType(
    val key: String,
    val labelEn: String,
    val labelBn: String,
    val subtitleEn: String,
    val subtitleBn: String
) {
    DEALER(
        key = "dealer",
        labelEn = "Dealer / Distributor",
        labelBn = "ডিলার / ডিস্ট্রিবিউটর",
        subtitleEn = "Whole Sack, Carton, Bulk Pack; dispatched vs. returned",
        subtitleBn = "বস্তা, কার্টন ও বাল্ক প্যাক; ডিসপ্যাচ বনাম রিটার্ন"
    ),
    SHOP(
        key = "shop",
        labelEn = "Shop / Pharmacy / Retail",
        labelBn = "দোকান / ফার্মেসি / সুপারমার্কেট",
        subtitleEn = "Per Piece, loose kg/L; auto-breaks Cartons into pcs",
        subtitleBn = "পিস, খোলা কেজি/লিটার; কার্টন অটো-কনভার্ট হয়"
    ),
    ONLINE_SELLER(
        key = "online_seller",
        labelEn = "Online Page Seller",
        labelBn = "অনলাইন পেজ বিক্রেতা",
        subtitleEn = "Delivered vs. Returned orders; courier, packaging & ads",
        subtitleBn = "ডেলিভার্ড বনাম রিটার্ন অর্ডার; কুরিয়ার, প্যাকেজিং ও অ্যাড"
    );

    companion object {
        fun fromKey(key: String?): BusinessType =
            entries.firstOrNull { it.key == key } ?: DEALER
    }
}

enum class ShopSubtype(
    val key: String,
    val labelEn: String,
    val labelBn: String
) {
    PHARMACY("pharmacy", "Pharmacy", "ফার্মেসি"),
    RETAIL_STORE("retail_store", "Retail Store", "খুচরা দোকান"),
    SUPERMARKET("supermarket", "Supermarket", "সুপারমার্কেট");

    companion object {
        fun fromKey(key: String?): ShopSubtype? =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) }
    }
}

enum class AppLanguage(val code: String, val label: String) {
    BN("bn", "বাংলা"),
    EN("en", "EN");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: EN
    }
}

enum class UnitType(
    val key: String,
    val labelEn: String,
    val labelBn: String
) {
    SACK("Sack", "Sack", "বস্তা"),
    CARTON("Carton", "Carton", "কার্টন"),
    BULK_PACK("Bulk Pack", "Bulk Pack", "বাল্ক প্যাক"),
    PIECE("Piece", "Piece", "পিস"),
    KG("kg", "kg", "কেজি"),
    LITER("L", "L", "লিটার");

    companion object {
        fun fromKey(key: String?): UnitType =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: PIECE

        fun isContainerUnit(unit: UnitType): Boolean =
            unit == SACK || unit == CARTON || unit == BULK_PACK
    }
}

enum class SizeUnit(val key: String, val labelEn: String, val labelBn: String) {
    KG("kg", "kg", "কেজি"),
    LITER("L", "L", "লিটার"),
    PCS("pcs", "pcs", "পিস"),
    GRAM("g", "g", "গ্রাম"),
    ML("ml", "ml", "মিলি");

    companion object {
        fun fromKey(key: String?): SizeUnit =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: PCS
    }
}

enum class StockStatus(val key: String) {
    ACTIVE("active"),
    DRAFT_PENDING_PRICE("draft_pending_price");

    companion object {
        fun fromKey(key: String?): StockStatus =
            entries.firstOrNull { it.key == key } ?: ACTIVE
    }
}

enum class OrderStatus(val key: String, val labelEn: String, val labelBn: String) {
    PENDING("pending", "Pending", "পেন্ডিং"),
    IN_TRANSIT("in_transit", "In Transit", "ট্রানজিটে"),
    DELIVERED("delivered", "Delivered", "ডেলিভার্ড"),
    RETURNED_GOOD("returned_good", "Return (Good)", "ভালো রিটার্ন"),
    RETURNED_DAMAGED("returned_damaged", "Return (Damaged)", "ড্যামেজ রিটার্ন");

    companion object {
        fun fromKey(key: String?): OrderStatus =
            entries.firstOrNull { it.key == key } ?: PENDING
    }
}

enum class ExpenseCategory(
    val key: String,
    val labelEn: String,
    val labelBn: String,
    val profiles: List<BusinessType>
) {
    FUEL("fuel", "Fuel", "জ্বালানি / তেল", listOf(BusinessType.DEALER)),
    VAN_LABOR("van_labor", "Van / Labor", "ভ্যান / লেবার", listOf(BusinessType.DEALER)),
    RENT("rent", "Shop Rent", "দোকান ভাড়া", listOf(BusinessType.SHOP, BusinessType.DEALER)),
    ELECTRICITY("electricity", "Electricity", "বিদ্যুৎ বিল", listOf(BusinessType.SHOP, BusinessType.DEALER)),
    WAGES("wages", "Staff Wages", "কর্মচারীর বেতন", listOf(BusinessType.SHOP, BusinessType.DEALER, BusinessType.ONLINE_SELLER)),
    COURIER("courier", "Courier Fee", "কুরিয়ার চার্জ", listOf(BusinessType.ONLINE_SELLER)),
    PACKAGING("packaging", "Packaging", "প্যাকেজিং", listOf(BusinessType.ONLINE_SELLER, BusinessType.DEALER)),
    ADS_BOOST("ads_boost", "Ads / Boosting", "বিজ্ঞাপন / বুস্টিং", listOf(BusinessType.ONLINE_SELLER)),
    DAMAGED_LOSS("damaged_loss", "Damaged Return Loss", "ড্যামেজ রিটার্ন ক্ষতি", listOf(BusinessType.ONLINE_SELLER, BusinessType.DEALER, BusinessType.SHOP)),
    OTHER("other", "Other", "অন্যান্য খরচ", BusinessType.entries);

    companion object {
        fun fromKey(key: String?): ExpenseCategory =
            entries.firstOrNull { it.key == key } ?: OTHER

        fun forProfile(type: BusinessType): List<ExpenseCategory> =
            entries.filter { type in it.profiles }
    }
}

enum class TimeRange(val key: String, val labelEn: String, val labelBn: String, val days: Int) {
    DAILY("daily", "Today", "আজ", 1),
    WEEKLY("weekly", "7 Days", "৭ দিন", 7),
    MONTHLY("monthly", "30 Days", "৩০ দিন", 30),
    YEARLY("yearly", "Year", "বছর", 365)
}

sealed interface SyncState {
    data object Synced : SyncState
    data object Syncing : SyncState
    data class Pending(val count: Int) : SyncState
    data class Offline(val pendingCount: Int) : SyncState
    data class Error(val message: String, val pendingCount: Int) : SyncState
}

data class BusinessProfile(
    val onboardingCompleted: Boolean = false,
    val uid: String = "",
    val businessType: BusinessType = BusinessType.DEALER,
    val shopSubtype: ShopSubtype? = null,
    val businessName: String = "",
    val ownerName: String = "",
    val defaultCurrencyCode: String = "BDT",
    val dailyOpeningTime: String = "09:00",
    val dailyClosingTime: String = "21:00",
    val alarmEnabled: Boolean = true,
    val alarmRingtonePreset: AlarmRingtonePreset = AlarmRingtonePreset.CLASSIC_CHIME,
    val alarmVolume: Float = 0.85f,
    val language: AppLanguage = AppLanguage.EN,
    val darkTheme: Boolean = false,
    val mockSeedEnabled: Boolean = false
) {
    val defaultCurrencyInfo: CurrencyInfo
        get() = IsoCurrencyCatalog.find(defaultCurrencyCode)
}

data class AdminConfig(
    val adminEmail: String = DEFAULT_ADMIN_EMAIL,
    val enableAbi: Boolean = true,
    val enableAnalytics: Boolean = true,
    val enableClosingReminder: Boolean = true,
    val enableMockSeed: Boolean = true,
    val defaultDealerUnit: String = UnitType.SACK.key,
    val defaultShopUnit: String = UnitType.PIECE.key,
    val defaultOnlineUnit: String = UnitType.PIECE.key,
    val noticeText: String = "",
    val abiRichDadWeight: Int = 40,
    val abiPsychMoneyWeight: Int = 35,
    val abiExecutionWeight: Int = 25
) {
    companion object {
        const val DEFAULT_ADMIN_EMAIL = "mssalmanfarsi818@gmail.com"
    }
}

data class CurrencyBreakdown(
    val currencyCode: String,
    val totalSales: Double = 0.0,
    val totalCogs: Double = 0.0,
    val grossProfit: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val netIncome: Double = 0.0,
    val stockValue: Double = 0.0
)

data class ChartPoint(
    val label: String,
    val revenue: Double,
    val netIncome: Double,
    val cogs: Double
)

data class ProductPerformance(
    val productName: String,
    val unitLabel: String,
    val currencyCode: String,
    val soldQty: Double,
    val revenue: Double,
    val cogs: Double,
    val profit: Double,
    val marginPct: Double
)

data class AnalyticsSummary(
    val range: TimeRange,
    val reportingCurrencyCode: String = "BDT",
    val totalSales: Double = 0.0,
    val totalCogs: Double = 0.0,
    val grossProfit: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val netIncome: Double = 0.0,
    val marginPct: Double = 0.0,
    val stockValue: Double = 0.0,
    val draftCount: Int = 0,
    val lowStockCount: Int = 0,
    val pendingOrderCount: Int = 0,
    val inTransitOrderCount: Int = 0,
    val deliveredOrderCount: Int = 0,
    val returnedGoodCount: Int = 0,
    val returnedDamagedCount: Int = 0,
    val chartPoints: List<ChartPoint> = emptyList(),
    val topProducts: List<ProductPerformance> = emptyList(),
    val slowMovingItems: List<StockItemEntity> = emptyList(),
    val expenseByCategory: Map<ExpenseCategory, Double> = emptyMap(),
    val unitWiseSold: Map<String, Double> = emptyMap(),
    val distinctCurrencies: List<String> = emptyList(),
    val byCurrency: Map<String, CurrencyBreakdown> = emptyMap(),
    val convertedWithRates: Boolean = false,
    val missingRateCurrencies: List<String> = emptyList()
)

object FormatUtils {
    private val wholeFormat = DecimalFormat("#,##0")
    private val decimalFormat = DecimalFormat("#,##0.##")

    fun todayIso(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun formatMoney(amount: Double, currencyCode: String, compact: Boolean = false): String {
        val info = IsoCurrencyCatalog.find(currencyCode)
        val absVal = kotlin.math.abs(amount)
        val sign = if (amount < -0.004) "-" else ""
        val numStr = if (compact) {
            when {
                absVal >= 1_000_000 -> "${decimalFormat.format(absVal / 1_000_000.0)}M"
                absVal >= 100_000 -> "${decimalFormat.format(absVal / 1_000.0)}K"
                else -> wholeFormat.format(absVal)
            }
        } else {
            if (info.minorUnit == 0 || absVal % 1.0 == 0.0) {
                wholeFormat.format(absVal)
            } else {
                val pattern = "#,##0." + "0".repeat(info.minorUnit.coerceAtMost(3))
                DecimalFormat(pattern).format(absVal)
            }
        }
        return "$sign${info.symbol}$numStr"
    }

    fun formatQty(value: Double): String =
        if (value % 1.0 == 0.0) wholeFormat.format(value) else decimalFormat.format(value)

    fun formatPercent(value: Double): String = "${decimalFormat.format(value)}%"

    fun stockBreakdownText(item: StockItemEntity, language: AppLanguage): String {
        val unit = UnitType.fromKey(item.unitType)
        val sizeUnit = SizeUnit.fromKey(item.unitSizeUnit)
        val unitLabel = if (language == AppLanguage.BN) unit.labelBn else unit.labelEn
        val sizeLabel = if (language == AppLanguage.BN) sizeUnit.labelBn else sizeUnit.labelEn
        val qtyStr = formatQty(item.quantity)

        if (item.sourceUnitType != null && item.sourceContainerCount != null && item.sourceContainerCount > 0) {
            val srcUnit = UnitType.fromKey(item.sourceUnitType)
            val srcLabel = if (language == AppLanguage.BN) srcUnit.labelBn else srcUnit.labelEn
            val srcCountStr = formatQty(item.sourceContainerCount)
            return if (srcUnit == UnitType.CARTON && (item.pcsPerCarton ?: 0) > 0) {
                val ppc = item.pcsPerCarton ?: 1
                if (language == AppLanguage.BN) {
                    "$qtyStr $unitLabel (উৎস: $srcCountStr $srcLabel × $ppc পিস)"
                } else {
                    "$qtyStr $unitLabel (from $srcCountStr $srcLabel × $ppc pcs)"
                }
            } else if ((item.unitSize ?: 0.0) > 0.0) {
                val sizeStr = formatQty(item.unitSize ?: 0.0)
                if (language == AppLanguage.BN) {
                    "$qtyStr $unitLabel (উৎস: $srcCountStr $srcLabel × $sizeStr $sizeLabel)"
                } else {
                    "$qtyStr $unitLabel (from $srcCountStr $srcLabel × $sizeStr $sizeLabel)"
                }
            } else {
                "$qtyStr $unitLabel ($srcCountStr $srcLabel)"
            }
        }

        return when {
            unit == UnitType.CARTON && (item.pcsPerCarton ?: 0) > 0 -> {
                val totalPcs = item.quantity * (item.pcsPerCarton ?: 1)
                if (language == AppLanguage.BN) {
                    "$qtyStr $unitLabel × ${item.pcsPerCarton} পিস = ${formatQty(totalPcs)} পিস"
                } else {
                    "$qtyStr $unitLabel × ${item.pcsPerCarton} pcs = ${formatQty(totalPcs)} pcs"
                }
            }
            (unit == UnitType.SACK || unit == UnitType.BULK_PACK) && (item.unitSize ?: 0.0) > 0.0 -> {
                val size = item.unitSize ?: 0.0
                val total = item.quantity * size
                "$qtyStr $unitLabel × ${formatQty(size)} $sizeLabel = ${formatQty(total)} $sizeLabel"
            }
            (item.unitSize ?: 0.0) > 0.0 && unit == UnitType.PIECE -> {
                "$qtyStr $unitLabel · ${formatQty(item.unitSize ?: 0.0)} $sizeLabel"
            }
            else -> "$qtyStr $unitLabel"
        }
    }

    fun isItemIncomplete(item: StockItemEntity): Boolean {
        if (item.status == StockStatus.DRAFT_PENDING_PRICE.key) return true
        val unit = UnitType.fromKey(item.unitType)
        if (item.buyPrice == null || item.sellPrice == null) return true
        if (unit == UnitType.CARTON && (item.pcsPerCarton == null || item.pcsPerCarton <= 0)) return true
        if ((unit == UnitType.SACK || unit == UnitType.BULK_PACK) && (item.unitSize == null || item.unitSize <= 0.0)) return true
        return false
    }

    fun stockBuyValue(item: StockItemEntity): Double {
        if (item.status == StockStatus.DRAFT_PENDING_PRICE.key) return 0.0
        val buy = item.buyPrice ?: return 0.0
        return (item.quantity.coerceAtLeast(0.0)) * buy
    }

    /**
     * Parses keyboard-typed closing times such as "21:30", "9:05", "2130", "9:30 pm", "08:15 AM"
     * and normalizes them to 24-hour "HH:mm". Returns null if invalid.
     */
    fun normalizeClosingTime(raw: String): String? {
        val cleaned = raw.trim().uppercase(Locale.US)
        if (cleaned.isEmpty()) return null

        val isPm = cleaned.endsWith("PM")
        val isAm = cleaned.endsWith("AM")
        val digitsPart = cleaned.removeSuffix("PM").removeSuffix("AM").trim()

        val hour: Int
        val minute: Int
        if (digitsPart.contains(":")) {
            val parts = digitsPart.split(":")
            if (parts.size != 2) return null
            hour = parts[0].trim().toIntOrNull() ?: return null
            minute = parts[1].trim().toIntOrNull() ?: return null
        } else if (digitsPart.length in 3..4 && digitsPart.all { it.isDigit() }) {
            val padded = digitsPart.padStart(4, '0')
            hour = padded.substring(0, 2).toIntOrNull() ?: return null
            minute = padded.substring(2, 4).toIntOrNull() ?: return null
        } else if (digitsPart.length in 1..2 && digitsPart.all { it.isDigit() }) {
            hour = digitsPart.toIntOrNull() ?: return null
            minute = 0
        } else {
            return null
        }

        if (minute !in 0..59) return null
        val h24 = when {
            isPm -> {
                if (hour !in 1..12) return null
                if (hour == 12) 12 else hour + 12
            }
            isAm -> {
                if (hour !in 1..12) return null
                if (hour == 12) 0 else hour
            }
            else -> {
                if (hour !in 0..23) return null
                hour
            }
        }
        return String.format(Locale.US, "%02d:%02d", h24, minute)
    }

    /**
     * Converts a 24-hour "HH:mm" (or flexible keyboard time string) into 12-hour AM/PM format,
     * e.g. "09:00" -> "9:00 AM", "21:30" -> "9:30 PM", "00:05" -> "12:05 AM".
     */
    fun formatTime12h(hhMm24: String): String {
        val normalized = normalizeClosingTime(hhMm24) ?: return hhMm24
        val parts = normalized.split(":")
        val h24 = parts.getOrNull(0)?.toIntOrNull() ?: return hhMm24
        val min = parts.getOrNull(1)?.toIntOrNull() ?: return hhMm24
        val period = if (h24 >= 12) "PM" else "AM"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return String.format(Locale.US, "%d:%02d %s", h12, min, period)
    }
}

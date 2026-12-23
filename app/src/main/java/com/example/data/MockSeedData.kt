package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object MockSeedData {
    private val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private fun daysAgo(days: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -days)
        return isoFmt.format(cal.time)
    }

    fun dealerStock(currency: String = "BDT"): List<StockItemEntity> = listOf(
        StockItemEntity(
            profileType = BusinessType.DEALER.key,
            productName = "Miniket Rice (মিনিকেট চাল)",
            unitType = UnitType.SACK.key,
            quantity = 42.0,
            unitSize = 50.0,
            unitSizeUnit = SizeUnit.KG.key,
            currency = currency,
            buyPrice = 3450.0,
            sellPrice = 3720.0,
            date = daysAgo(2),
            status = StockStatus.ACTIVE.key,
            notes = "Grade A wholesale lot"
        ),
        StockItemEntity(
            profileType = BusinessType.DEALER.key,
            productName = "Soybean Oil 5L (সয়াবিন তেল)",
            unitType = UnitType.CARTON.key,
            quantity = 18.0,
            unitSize = 5.0,
            unitSizeUnit = SizeUnit.LITER.key,
            pcsPerCarton = 4,
            currency = currency,
            buyPrice = 3360.0,
            sellPrice = 3580.0,
            date = daysAgo(1),
            status = StockStatus.ACTIVE.key,
            notes = "4 × 5L jars per carton"
        ),
        StockItemEntity(
            profileType = BusinessType.DEALER.key,
            productName = "Cream Biscuit (ক্রিম বিস্কুট)",
            unitType = UnitType.CARTON.key,
            quantity = 28.0,
            pcsPerCarton = 24,
            unitSizeUnit = SizeUnit.PCS.key,
            currency = currency,
            buyPrice = 520.0,
            sellPrice = 610.0,
            date = daysAgo(5),
            status = StockStatus.ACTIVE.key,
            notes = "Fast-moving tea stall SKU"
        ),
        StockItemEntity(
            profileType = BusinessType.DEALER.key,
            productName = "Refined Sugar (চিনি)",
            unitType = UnitType.SACK.key,
            quantity = 6.0,
            unitSize = 50.0,
            unitSizeUnit = SizeUnit.KG.key,
            currency = currency,
            buyPrice = 6100.0,
            sellPrice = 6400.0,
            date = daysAgo(16),
            status = StockStatus.ACTIVE.key,
            notes = "Low stock & slow turnover check"
        ),
        StockItemEntity(
            profileType = BusinessType.DEALER.key,
            productName = "Nut Biscuit (নাট বিস্কুট)",
            unitType = UnitType.SACK.key,
            quantity = 10.0,
            unitSize = null,
            unitSizeUnit = SizeUnit.KG.key,
            currency = currency,
            buyPrice = null,
            sellPrice = null,
            date = daysAgo(0),
            status = StockStatus.DRAFT_PENDING_PRICE.key,
            notes = "Supplier invoice pending"
        ),
        StockItemEntity(
            profileType = BusinessType.DEALER.key,
            productName = "Bulk Tea Leaf (খোলা চা পাতা)",
            unitType = UnitType.BULK_PACK.key,
            quantity = 14.0,
            unitSize = 25.0,
            unitSizeUnit = SizeUnit.KG.key,
            currency = currency,
            buyPrice = 8400.0,
            sellPrice = 9350.0,
            date = daysAgo(18),
            status = StockStatus.ACTIVE.key,
            notes = "Slow-moving lot — negotiate dealer push"
        )
    )

    fun dealerSales(currency: String = "BDT"): List<SaleClosingEntity> = listOf(
        makeDealerClosing("Miniket Rice (মিনিকেট চাল)", daysAgo(0), UnitType.SACK, 50.0, SizeUnit.KG, null, 12.0, 2.0, 3450.0, 3720.0, currency),
        makeDealerClosing("Soybean Oil 5L (সয়াবিন তেল)", daysAgo(0), UnitType.CARTON, 5.0, SizeUnit.LITER, 4, 8.0, 1.0, 3360.0, 3580.0, currency),
        makeDealerClosing("Cream Biscuit (ক্রিম বিস্কুট)", daysAgo(1), UnitType.CARTON, null, SizeUnit.PCS, 24, 15.0, 3.0, 520.0, 610.0, currency),
        makeDealerClosing("Miniket Rice (মিনিকেট চাল)", daysAgo(2), UnitType.SACK, 50.0, SizeUnit.KG, null, 16.0, 1.0, 3450.0, 3710.0, currency),
        makeDealerClosing("Refined Sugar (চিনি)", daysAgo(3), UnitType.SACK, 50.0, SizeUnit.KG, null, 5.0, 0.0, 6100.0, 6420.0, currency),
        makeDealerClosing("Soybean Oil 5L (সয়াবিন তেল)", daysAgo(5), UnitType.CARTON, 5.0, SizeUnit.LITER, 4, 11.0, 2.0, 3360.0, 3570.0, currency),
        makeDealerClosing("Cream Biscuit (ক্রিম বিস্কুট)", daysAgo(9), UnitType.CARTON, null, SizeUnit.PCS, 24, 22.0, 2.0, 520.0, 605.0, currency),
        makeDealerClosing("Bulk Tea Leaf (খোলা চা পাতা)", daysAgo(14), UnitType.BULK_PACK, 25.0, SizeUnit.KG, null, 4.0, 1.0, 8400.0, 9300.0, currency),
        makeDealerClosing("Miniket Rice (মিনিকেট চাল)", daysAgo(24), UnitType.SACK, 50.0, SizeUnit.KG, null, 28.0, 3.0, 3400.0, 3690.0, currency),
        makeDealerClosing("Soybean Oil 5L (সয়াবিন তেল)", daysAgo(45), UnitType.CARTON, 5.0, SizeUnit.LITER, 4, 30.0, 4.0, 3320.0, 3550.0, currency),
        makeDealerClosing("Cream Biscuit (ক্রিম বিস্কুট)", daysAgo(75), UnitType.CARTON, null, SizeUnit.PCS, 24, 48.0, 5.0, 510.0, 600.0, currency)
    )

    fun dealerExpenses(currency: String = "BDT"): List<ExpenseEntity> = listOf(
        ExpenseEntity(profileType = BusinessType.DEALER.key, category = ExpenseCategory.FUEL.key, description = "Route van diesel", amount = 1800.0, currency = currency, date = daysAgo(0)),
        ExpenseEntity(profileType = BusinessType.DEALER.key, category = ExpenseCategory.VAN_LABOR.key, description = "Loading & delivery labor", amount = 1450.0, currency = currency, date = daysAgo(0)),
        ExpenseEntity(profileType = BusinessType.DEALER.key, category = ExpenseCategory.FUEL.key, description = "Depot pickup fuel", amount = 2200.0, currency = currency, date = daysAgo(3)),
        ExpenseEntity(profileType = BusinessType.DEALER.key, category = ExpenseCategory.VAN_LABOR.key, description = "Helper daily wages", amount = 1800.0, currency = currency, date = daysAgo(5)),
        ExpenseEntity(profileType = BusinessType.DEALER.key, category = ExpenseCategory.RENT.key, description = "Godown monthly share", amount = 9500.0, currency = currency, date = daysAgo(12)),
        ExpenseEntity(profileType = BusinessType.DEALER.key, category = ExpenseCategory.ELECTRICITY.key, description = "Warehouse power bill", amount = 2600.0, currency = currency, date = daysAgo(25))
    )

    fun shopStock(currency: String = "BDT"): List<StockItemEntity> = listOf(
        StockItemEntity(
            profileType = BusinessType.SHOP.key,
            productName = "Milk Powder 500g (গুঁড়া দুধ)",
            unitType = UnitType.PIECE.key,
            quantity = 48.0,
            unitSize = 500.0,
            unitSizeUnit = SizeUnit.GRAM.key,
            pcsPerCarton = 12,
            sourceUnitType = UnitType.CARTON.key,
            sourceContainerCount = 4.0,
            currency = currency,
            buyPrice = 370.0,
            sellPrice = 420.0,
            date = daysAgo(1),
            status = StockStatus.ACTIVE.key
        ),
        StockItemEntity(
            profileType = BusinessType.SHOP.key,
            productName = "Energy Biscuit (এনার্জি বিস্কুট)",
            unitType = UnitType.PIECE.key,
            quantity = 96.0,
            pcsPerCarton = 24,
            sourceUnitType = UnitType.CARTON.key,
            sourceContainerCount = 4.0,
            unitSizeUnit = SizeUnit.PCS.key,
            currency = currency,
            buyPrice = 22.0,
            sellPrice = 30.0,
            date = daysAgo(2),
            status = StockStatus.ACTIVE.key
        ),
        StockItemEntity(
            profileType = BusinessType.SHOP.key,
            productName = "Loose Miniket Rice (খোলা চাল)",
            unitType = UnitType.KG.key,
            quantity = 120.0,
            unitSize = 50.0,
            unitSizeUnit = SizeUnit.KG.key,
            sourceUnitType = UnitType.SACK.key,
            sourceContainerCount = 3.0,
            currency = currency,
            buyPrice = 70.0,
            sellPrice = 80.0,
            date = daysAgo(4),
            status = StockStatus.ACTIVE.key
        ),
        StockItemEntity(
            profileType = BusinessType.SHOP.key,
            productName = "Dishwash Liquid 500ml",
            unitType = UnitType.PIECE.key,
            quantity = 9.0,
            unitSize = 500.0,
            unitSizeUnit = SizeUnit.ML.key,
            pcsPerCarton = 12,
            sourceUnitType = UnitType.CARTON.key,
            sourceContainerCount = 1.0,
            currency = currency,
            buyPrice = 110.0,
            sellPrice = 140.0,
            date = daysAgo(19),
            status = StockStatus.ACTIVE.key
        ),
        StockItemEntity(
            profileType = BusinessType.SHOP.key,
            productName = "Herbal Soap Pack (সাবান)",
            unitType = UnitType.PIECE.key,
            quantity = 36.0,
            pcsPerCarton = 12,
            sourceUnitType = UnitType.CARTON.key,
            sourceContainerCount = 3.0,
            unitSizeUnit = SizeUnit.PCS.key,
            currency = currency,
            buyPrice = null,
            sellPrice = null,
            date = daysAgo(0),
            status = StockStatus.DRAFT_PENDING_PRICE.key,
            notes = "Check new MRP sticker"
        )
    )

    fun shopSales(currency: String = "BDT"): List<SaleClosingEntity> = listOf(
        makeShopClosing("Milk Powder 500g (গুঁড়া দুধ)", daysAgo(0), UnitType.PIECE, 60.0, 48.0, 370.0, 420.0, currency),
        makeShopClosing("Energy Biscuit (এনার্জি বিস্কুট)", daysAgo(0), UnitType.PIECE, 120.0, 96.0, 22.0, 30.0, currency),
        makeShopClosing("Loose Miniket Rice (খোলা চাল)", daysAgo(1), UnitType.KG, 150.0, 120.0, 70.0, 80.0, currency),
        makeShopClosing("Milk Powder 500g (গুঁড়া দুধ)", daysAgo(3), UnitType.PIECE, 38.0, 24.0, 370.0, 420.0, currency),
        makeShopClosing("Energy Biscuit (এনার্জি বিস্কুট)", daysAgo(6), UnitType.PIECE, 80.0, 42.0, 22.0, 30.0, currency),
        makeShopClosing("Loose Miniket Rice (খোলা চাল)", daysAgo(11), UnitType.KG, 200.0, 145.0, 69.0, 79.0, currency),
        makeShopClosing("Dishwash Liquid 500ml", daysAgo(18), UnitType.PIECE, 20.0, 12.0, 110.0, 140.0, currency),
        makeShopClosing("Milk Powder 500g (গুঁড়া দুধ)", daysAgo(32), UnitType.PIECE, 70.0, 30.0, 365.0, 415.0, currency)
    )

    fun shopExpenses(currency: String = "BDT"): List<ExpenseEntity> = listOf(
        ExpenseEntity(profileType = BusinessType.SHOP.key, category = ExpenseCategory.ELECTRICITY.key, description = "Shop lighting & fridge", amount = 850.0, currency = currency, date = daysAgo(0)),
        ExpenseEntity(profileType = BusinessType.SHOP.key, category = ExpenseCategory.WAGES.key, description = "Assistant daily wage", amount = 500.0, currency = currency, date = daysAgo(0)),
        ExpenseEntity(profileType = BusinessType.SHOP.key, category = ExpenseCategory.RENT.key, description = "Weekly rent accrual", amount = 3500.0, currency = currency, date = daysAgo(4)),
        ExpenseEntity(profileType = BusinessType.SHOP.key, category = ExpenseCategory.OTHER.key, description = "Carry bags & tissue", amount = 420.0, currency = currency, date = daysAgo(8))
    )

    fun onlineStock(currency: String = "BDT"): List<StockItemEntity> = listOf(
        StockItemEntity(
            profileType = BusinessType.ONLINE_SELLER.key,
            productName = "Cotton Kurti (কটন কুর্তি)",
            unitType = UnitType.PIECE.key,
            quantity = 64.0,
            pcsPerCarton = 12,
            sourceUnitType = UnitType.CARTON.key,
            sourceContainerCount = 6.0,
            unitSizeUnit = SizeUnit.PCS.key,
            currency = currency,
            buyPrice = 680.0,
            sellPrice = 1150.0,
            date = daysAgo(2),
            status = StockStatus.ACTIVE.key
        ),
        StockItemEntity(
            profileType = BusinessType.ONLINE_SELLER.key,
            productName = "Leather Wallet (লেদার ওয়ালেট)",
            unitType = UnitType.PIECE.key,
            quantity = 45.0,
            pcsPerCarton = 20,
            sourceUnitType = UnitType.CARTON.key,
            sourceContainerCount = 3.0,
            unitSizeUnit = SizeUnit.PCS.key,
            currency = currency,
            buyPrice = 420.0,
            sellPrice = 790.0,
            date = daysAgo(4),
            status = StockStatus.ACTIVE.key
        ),
        StockItemEntity(
            profileType = BusinessType.ONLINE_SELLER.key,
            productName = "Organic Honey 500g (খাঁটি মধু)",
            unitType = UnitType.PIECE.key,
            quantity = 10.0,
            unitSize = 500.0,
            unitSizeUnit = SizeUnit.GRAM.key,
            pcsPerCarton = 10,
            sourceUnitType = UnitType.CARTON.key,
            sourceContainerCount = 1.0,
            currency = currency,
            buyPrice = 480.0,
            sellPrice = 850.0,
            date = daysAgo(15),
            status = StockStatus.ACTIVE.key
        ),
        StockItemEntity(
            profileType = BusinessType.ONLINE_SELLER.key,
            productName = "Linen Panjabi (লিনেন পাঞ্জাবি)",
            unitType = UnitType.PIECE.key,
            quantity = 20.0,
            unitSizeUnit = SizeUnit.PCS.key,
            currency = currency,
            buyPrice = null,
            sellPrice = 1650.0,
            date = daysAgo(0),
            status = StockStatus.DRAFT_PENDING_PRICE.key,
            notes = "Confirm factory stitching cost"
        )
    )

    fun onlineOrders(currency: String = "BDT"): List<OnlineOrderEntity> = listOf(
        OnlineOrderEntity(orderRef = "ORD-1041", customerName = "Rafiq Islam", productName = "Cotton Kurti (কটন কুর্তি)", quantity = 2.0, unitSellPrice = 1150.0, unitBuyPrice = 680.0, deliveryCharge = 120.0, status = OrderStatus.DELIVERED.key, date = daysAgo(0), currency = currency),
        OnlineOrderEntity(orderRef = "ORD-1042", customerName = "Tania Ahmed", productName = "Leather Wallet (লেদার ওয়ালেট)", quantity = 1.0, unitSellPrice = 790.0, unitBuyPrice = 420.0, deliveryCharge = 70.0, status = OrderStatus.IN_TRANSIT.key, date = daysAgo(0), currency = currency),
        OnlineOrderEntity(orderRef = "ORD-1043", customerName = "Sajib Hasan", productName = "Organic Honey 500g (খাঁটি মধু)", quantity = 2.0, unitSellPrice = 850.0, unitBuyPrice = 480.0, deliveryCharge = 100.0, status = OrderStatus.PENDING.key, date = daysAgo(0), currency = currency),
        OnlineOrderEntity(orderRef = "ORD-1039", customerName = "Nusrat Jahan", productName = "Cotton Kurti (কটন কুর্তি)", quantity = 3.0, unitSellPrice = 1150.0, unitBuyPrice = 680.0, deliveryCharge = 120.0, status = OrderStatus.DELIVERED.key, date = daysAgo(1), currency = currency),
        OnlineOrderEntity(orderRef = "ORD-1037", customerName = "Kamrul Karim", productName = "Leather Wallet (লেদার ওয়ালেট)", quantity = 1.0, unitSellPrice = 790.0, unitBuyPrice = 420.0, deliveryCharge = 120.0, status = OrderStatus.RETURNED_GOOD.key, date = daysAgo(2), currency = currency, notes = "Size preference — restocked"),
        OnlineOrderEntity(orderRef = "ORD-1034", customerName = "Farhana Akter", productName = "Organic Honey 500g (খাঁটি মধু)", quantity = 1.0, unitSellPrice = 850.0, unitBuyPrice = 480.0, deliveryCharge = 130.0, status = OrderStatus.RETURNED_DAMAGED.key, date = daysAgo(3), currency = currency, notes = "Jar cracked in courier transit"),
        OnlineOrderEntity(orderRef = "ORD-1031", customerName = "Mahbub Alam", productName = "Cotton Kurti (কটন কুর্তি)", quantity = 4.0, unitSellPrice = 1120.0, unitBuyPrice = 680.0, deliveryCharge = 120.0, status = OrderStatus.DELIVERED.key, date = daysAgo(6), currency = currency),
        OnlineOrderEntity(orderRef = "ORD-1025", customerName = "Mitu Roy", productName = "Leather Wallet (লেদার ওয়ালেট)", quantity = 5.0, unitSellPrice = 780.0, unitBuyPrice = 420.0, deliveryCharge = 150.0, status = OrderStatus.DELIVERED.key, date = daysAgo(12), currency = currency),
        OnlineOrderEntity(orderRef = "ORD-1018", customerName = "Arif Chowdhury", productName = "Cotton Kurti (কটন কুর্তি)", quantity = 6.0, unitSellPrice = 1150.0, unitBuyPrice = 680.0, deliveryCharge = 120.0, status = OrderStatus.DELIVERED.key, date = daysAgo(28), currency = currency)
    )

    fun onlineExpenses(currency: String = "BDT"): List<ExpenseEntity> = listOf(
        ExpenseEntity(profileType = BusinessType.ONLINE_SELLER.key, category = ExpenseCategory.ADS_BOOST.key, description = "Meta page boosting (Kurti)", amount = 1850.0, currency = currency, date = daysAgo(0)),
        ExpenseEntity(profileType = BusinessType.ONLINE_SELLER.key, category = ExpenseCategory.COURIER.key, description = "Steadfast & Pathao fees", amount = 540.0, currency = currency, date = daysAgo(0)),
        ExpenseEntity(profileType = BusinessType.ONLINE_SELLER.key, category = ExpenseCategory.PACKAGING.key, description = "Bubble wrap & poly mailers", amount = 760.0, currency = currency, date = daysAgo(2)),
        ExpenseEntity(profileType = BusinessType.ONLINE_SELLER.key, category = ExpenseCategory.DAMAGED_LOSS.key, description = "ORD-1034 damaged honey jar", amount = 480.0, currency = currency, date = daysAgo(3)),
        ExpenseEntity(profileType = BusinessType.ONLINE_SELLER.key, category = ExpenseCategory.ADS_BOOST.key, description = "Retargeting campaign", amount = 2600.0, currency = currency, date = daysAgo(7)),
        ExpenseEntity(profileType = BusinessType.ONLINE_SELLER.key, category = ExpenseCategory.COURIER.key, description = "Monthly COD settlement fees", amount = 1120.0, currency = currency, date = daysAgo(15))
    )

    private fun makeDealerClosing(
        name: String,
        date: String,
        unit: UnitType,
        size: Double?,
        sizeUnit: SizeUnit,
        ppc: Int?,
        dispatched: Double,
        returned: Double,
        buy: Double,
        sell: Double,
        currency: String
    ): SaleClosingEntity {
        val sold = (dispatched - returned).coerceAtLeast(0.0)
        val gross = sold * sell
        val cogs = sold * buy
        return SaleClosingEntity(
            profileType = BusinessType.DEALER.key,
            productName = name,
            date = date,
            unitType = unit.key,
            pcsPerCarton = ppc,
            unitSize = size,
            unitSizeUnit = sizeUnit.key,
            dispatchedQty = dispatched,
            returnedQty = returned,
            soldQty = sold,
            effectiveBuyPrice = buy,
            effectiveSellPrice = sell,
            grossSales = gross,
            cogs = cogs,
            grossProfit = gross - cogs,
            currency = currency,
            source = "closing"
        )
    }

    private fun makeShopClosing(
        name: String,
        date: String,
        unit: UnitType,
        opening: Double,
        closing: Double,
        buy: Double,
        sell: Double,
        currency: String
    ): SaleClosingEntity {
        val sold = (opening - closing).coerceAtLeast(0.0)
        val gross = sold * sell
        val cogs = sold * buy
        return SaleClosingEntity(
            profileType = BusinessType.SHOP.key,
            productName = name,
            date = date,
            unitType = unit.key,
            openingQty = opening,
            closingQty = closing,
            soldQty = sold,
            effectiveBuyPrice = buy,
            effectiveSellPrice = sell,
            grossSales = gross,
            cogs = cogs,
            grossProfit = gross - cogs,
            currency = currency,
            source = "closing"
        )
    }
}

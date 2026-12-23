package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AnalyticsSummary
import com.example.data.AppLanguage
import com.example.data.AppStrings
import com.example.data.BusinessProfile
import com.example.data.BusinessType
import com.example.data.ExpenseCategory
import com.example.data.ExpenseEntity
import com.example.data.FormatUtils
import com.example.data.OnlineOrderEntity
import com.example.data.OrderStatus
import com.example.data.SaleClosingEntity
import com.example.data.StockItemEntity
import com.example.data.TimeRange
import com.example.ui.components.EmptyLedgerState
import com.example.ui.components.StatusPill
import com.example.ui.components.profitColor
import com.example.ui.theme.LossRed
import com.example.ui.theme.LossRedBg
import com.example.ui.theme.NumberStyleMedium
import com.example.ui.theme.NumberStyleSmall
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.ProfitGreenBg
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberBg

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalesClosingScreen(
    profile: BusinessProfile,
    selectedRange: TimeRange,
    summary: AnalyticsSummary,
    stockItems: List<StockItemEntity>,
    salesClosings: List<SaleClosingEntity>,
    onlineOrders: List<OnlineOrderEntity>,
    expenses: List<ExpenseEntity>,
    openClosingTabOnLaunch: Boolean = false,
    onConsumeLaunchFlag: () -> Unit = {},
    onSelectRange: (TimeRange) -> Unit,
    onSaveClosing: (
        stockItem: StockItemEntity?,
        productName: String,
        unitType: String,
        dispatchedQty: Double,
        returnedQty: Double,
        openingQty: Double,
        closingQty: Double,
        buyPrice: Double,
        sellPrice: Double,
        date: String,
        notes: String
    ) -> Unit,
    onUpdateSaleClosing: (SaleClosingEntity) -> Unit,
    onDeleteSaleClosing: (SaleClosingEntity) -> Unit,
    onCreateOrder: (
        stockItem: StockItemEntity?,
        customerName: String,
        productName: String,
        qty: Double,
        sellPrice: Double,
        buyPrice: Double,
        deliveryCharge: Double,
        status: OrderStatus,
        date: String,
        notes: String
    ) -> Unit,
    onTransitionOrder: (OnlineOrderEntity, OrderStatus) -> Unit,
    onDeleteOrder: (OnlineOrderEntity) -> Unit,
    onAddExpense: (ExpenseCategory, String, Double, String) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit,
    onOpenCalculator: () -> Unit = {}
) {
    val s = remember(profile.language) { AppStrings(profile.language) }
    val isOnline = profile.businessType == BusinessType.ONLINE_SELLER
    var activeTab by remember { mutableIntStateOf(if (openClosingTabOnLaunch) 1 else 0) }
    var editingSale by remember { mutableStateOf<SaleClosingEntity?>(null) }
    var showExpenseSheet by remember { mutableStateOf(false) }
    var showOrderSheet by remember { mutableStateOf(false) }

    LaunchedEffect(openClosingTabOnLaunch) {
        if (openClosingTabOnLaunch) {
            activeTab = 1
            onConsumeLaunchFlag()
        }
    }

    val tabTitles = if (isOnline) {
        listOf(s.tabOrders, s.tabClosing, s.tabExpenses)
    } else {
        listOf(s.tabSalesLog, s.tabClosing, s.tabExpenses)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter)
        ) {
            // Top rollup & range filter
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.salesReports,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = onOpenCalculator,
                            modifier = Modifier.testTag("sales_calculator_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Calculate,
                                contentDescription = s.calculatorLabel,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = FormatUtils.formatTime12h(profile.dailyClosingTime),
                            style = NumberStyleSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TimeRange.entries.forEach { range ->
                        FilterChip(
                            selected = selectedRange == range,
                            onClick = { onSelectRange(range) },
                            label = { Text(if (profile.language == AppLanguage.BN) range.labelBn else range.labelEn) }
                        )
                    }
                }
                // Compact P&L Formula Strip
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MiniPnlCell(s.totalSales, FormatUtils.formatMoney(summary.totalSales, summary.reportingCurrencyCode, compact = true), MaterialTheme.colorScheme.primary)
                        MiniPnlCell(s.totalCogs, FormatUtils.formatMoney(summary.totalCogs, summary.reportingCurrencyCode, compact = true), MaterialTheme.colorScheme.onSurfaceVariant)
                        MiniPnlCell(s.totalExpenses, FormatUtils.formatMoney(summary.totalExpenses, summary.reportingCurrencyCode, compact = true), WarningAmber)
                        MiniPnlCell(s.netIncome, FormatUtils.formatMoney(summary.netIncome, summary.reportingCurrencyCode, compact = true), profitColor(summary.netIncome))
                    }
                }
            }

            PrimaryTabRow(selectedTabIndex = activeTab) {
                tabTitles.forEachIndexed { idx, title ->
                    Tab(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        text = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("sales_tab_$idx")
                    )
                }
            }

            when (activeTab) {
                0 -> if (isOnline) {
                    OnlineOrdersTabContent(
                        profile = profile,
                        orders = onlineOrders,
                        onNewOrder = { showOrderSheet = true },
                        onTransition = onTransitionOrder,
                        onDelete = onDeleteOrder
                    )
                } else {
                    SalesLogTabContent(
                        profile = profile,
                        sales = salesClosings,
                        onEdit = { editingSale = it },
                        onDelete = onDeleteSaleClosing
                    )
                }
                1 -> EodClosingTabContent(
                    profile = profile,
                    stockItems = stockItems,
                    onSaveClosing = onSaveClosing
                )
                2 -> ExpensesTabContent(
                    profile = profile,
                    expenses = expenses,
                    onAddClick = { showExpenseSheet = true },
                    onDelete = onDeleteExpense
                )
            }
        }
    }

    if (editingSale != null) {
        EditSaleDialog(
            sale = editingSale!!,
            profile = profile,
            onDismiss = { editingSale = null },
            onSave = { updated ->
                onUpdateSaleClosing(updated)
                editingSale = null
            }
        )
    }

    if (showExpenseSheet) {
        AddExpenseSheet(
            profile = profile,
            onDismiss = { showExpenseSheet = false },
            onSave = { cat, desc, amt, date ->
                onAddExpense(cat, desc, amt, date)
                showExpenseSheet = false
            }
        )
    }

    if (showOrderSheet) {
        NewOrderSheet(
            profile = profile,
            stockItems = stockItems,
            onDismiss = { showOrderSheet = false },
            onSave = { item, customer, product, qty, sell, buy, deliv, status, date, notes ->
                onCreateOrder(item, customer, product, qty, sell, buy, deliv, status, date, notes)
                showOrderSheet = false
            }
        )
    }
}

@Composable
private fun MiniPnlCell(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Text(text = value, style = NumberStyleSmall, fontWeight = FontWeight.Bold, color = color, maxLines = 1)
    }
}

@Composable
private fun SalesLogTabContent(
    profile: BusinessProfile,
    sales: List<SaleClosingEntity>,
    onEdit: (SaleClosingEntity) -> Unit,
    onDelete: (SaleClosingEntity) -> Unit
) {
    val s = remember(profile.language) { AppStrings(profile.language) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (sales.isEmpty()) {
            item {
                EmptyLedgerState(
                    icon = Icons.Rounded.ReceiptLong,
                    title = if (profile.language == AppLanguage.BN) "কোনো বিক্রির লগ নেই" else "No sales logged yet",
                    body = if (profile.language == AppLanguage.BN) "ক্লোজিং ট্যাব থেকে দিনের বিক্রি যোগ করুন।" else "Use the Closing tab to record end-of-day sales."
                )
            }
        } else {
            items(sales, key = { it.id }) { sale ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sale.productName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${sale.date} · ${FormatUtils.formatQty(sale.soldQty)} ${sale.unitType} sold",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row {
                                IconButton(onClick = { onEdit(sale) }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = s.edit, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDelete(sale) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = s.delete, tint = LossRed, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        if (profile.businessType == BusinessType.DEALER) {
                            Text(
                                text = "Dispatch ${FormatUtils.formatQty(sale.dispatchedQty)} − Return ${FormatUtils.formatQty(sale.returnedQty)} = ${FormatUtils.formatQty(sale.soldQty)} ${sale.unitType}",
                                style = NumberStyleSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        } else if (profile.businessType == BusinessType.SHOP) {
                            Text(
                                text = "Open ${FormatUtils.formatQty(sale.openingQty)} − Close ${FormatUtils.formatQty(sale.closingQty)} = ${FormatUtils.formatQty(sale.soldQty)} ${sale.unitType}",
                                style = NumberStyleSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Sales: ${FormatUtils.formatMoney(sale.grossSales, sale.currency)}",
                                style = NumberStyleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "COGS: ${FormatUtils.formatMoney(sale.cogs, sale.currency)}",
                                style = NumberStyleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Profit: ${FormatUtils.formatMoney(sale.grossProfit, sale.currency)}",
                                style = NumberStyleSmall,
                                fontWeight = FontWeight.Bold,
                                color = profitColor(sale.grossProfit)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineOrdersTabContent(
    profile: BusinessProfile,
    orders: List<OnlineOrderEntity>,
    onNewOrder: () -> Unit,
    onTransition: (OnlineOrderEntity, OrderStatus) -> Unit,
    onDelete: (OnlineOrderEntity) -> Unit
) {
    val s = remember(profile.language) { AppStrings(profile.language) }
    var filterStatus by remember { mutableStateOf<OrderStatus?>(null) }
    val filtered = remember(orders, filterStatus) {
        if (filterStatus == null) orders else orders.filter { it.status == filterStatus?.key }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = s.onlyDeliveredNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(selected = filterStatus == null, onClick = { filterStatus = null }, label = { Text(s.filterAll) })
                    OrderStatus.entries.forEach { st ->
                        FilterChip(
                            selected = filterStatus == st,
                            onClick = { filterStatus = st },
                            label = { Text(if (profile.language == AppLanguage.BN) st.labelBn else st.labelEn) }
                        )
                    }
                }
            }
        }
        item {
            Button(
                onClick = onNewOrder,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_online_order_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(s.addOrder)
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyLedgerState(
                    icon = Icons.Rounded.LocalShipping,
                    title = "No orders here",
                    body = "Create an order to track courier transit, deliveries, and returns."
                )
            }
        } else {
            items(filtered, key = { it.id }) { order ->
                val st = OrderStatus.fromKey(order.status)
                val (bg, fg) = when (st) {
                    OrderStatus.DELIVERED -> ProfitGreenBg to ProfitGreen
                    OrderStatus.RETURNED_DAMAGED -> LossRedBg to LossRed
                    OrderStatus.RETURNED_GOOD -> WarningAmberBg to WarningAmber
                    OrderStatus.IN_TRANSIT -> Color(0xFFE0F2FE) to Color(0xFF0369A1)
                    OrderStatus.PENDING -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${order.orderRef} · ${order.customerName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${order.productName} × ${FormatUtils.formatQty(order.quantity)} · ${order.date}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                text = if (profile.language == AppLanguage.BN) st.labelBn else st.labelEn,
                                containerColor = bg,
                                contentColor = fg
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = FormatUtils.formatMoney(order.quantity * order.unitSellPrice, order.currency),
                                style = NumberStyleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { onDelete(order) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = s.delete, tint = LossRed, modifier = Modifier.size(18.dp))
                            }
                        }
                        // Status transition buttons
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OrderStatus.entries.forEach { target ->
                                if (target != st) {
                                    OutlinedButton(
                                        onClick = { onTransition(order, target) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "→ ${if (profile.language == AppLanguage.BN) target.labelBn else target.labelEn}",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EodClosingTabContent(
    profile: BusinessProfile,
    stockItems: List<StockItemEntity>,
    onSaveClosing: (
        stockItem: StockItemEntity?,
        productName: String,
        unitType: String,
        dispatchedQty: Double,
        returnedQty: Double,
        openingQty: Double,
        closingQty: Double,
        buyPrice: Double,
        sellPrice: Double,
        date: String,
        notes: String
    ) -> Unit
) {
    val s = remember(profile.language) { AppStrings(profile.language) }
    val activeStock = remember(stockItems) { stockItems.filter { !FormatUtils.isItemIncomplete(it) } }
    var selectedItem by remember(activeStock) { mutableStateOf(activeStock.firstOrNull()) }
    var dispatchedText by remember { mutableStateOf("") }
    var returnedText by remember { mutableStateOf("0") }
    var openingText by remember(selectedItem) { mutableStateOf(selectedItem?.quantity?.let { FormatUtils.formatQty(it) } ?: "") }
    var closingText by remember { mutableStateOf("") }
    var buyText by remember(selectedItem) { mutableStateOf(selectedItem?.buyPrice?.let { FormatUtils.formatQty(it) } ?: "") }
    var sellText by remember(selectedItem) { mutableStateOf(selectedItem?.sellPrice?.let { FormatUtils.formatQty(it) } ?: "") }
    var notes by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val soldPreview = when (profile.businessType) {
        BusinessType.DEALER -> ((dispatchedText.toDoubleOrNull() ?: 0.0) - (returnedText.toDoubleOrNull() ?: 0.0)).coerceAtLeast(0.0)
        BusinessType.SHOP -> ((openingText.toDoubleOrNull() ?: 0.0) - (closingText.toDoubleOrNull() ?: 0.0)).coerceAtLeast(0.0)
        BusinessType.ONLINE_SELLER -> (dispatchedText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    }
    val estSales = soldPreview * (sellText.toDoubleOrNull() ?: 0.0)
    val estCogs = soldPreview * (buyText.toDoubleOrNull() ?: 0.0)
    val estGross = estSales - estCogs

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.FactCheck, null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "${s.eodClosing} (${if (profile.language == AppLanguage.BN) profile.businessType.labelBn else profile.businessType.labelEn})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (activeStock.isEmpty()) {
                        Text(
                            text = "Add at least one active priced stock item first.",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarningAmber
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            activeStock.forEach { item ->
                                FilterChip(
                                    selected = selectedItem?.id == item.id,
                                    onClick = { selectedItem = item },
                                    label = { Text(item.productName.substringBefore(" (")) }
                                )
                            }
                        }
                    }

                    when (profile.businessType) {
                        BusinessType.DEALER -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = dispatchedText,
                                    onValueChange = { dispatchedText = it; errorMsg = null },
                                    label = { Text(s.dispatchedQty) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("closing_dispatched_input")
                                )
                                OutlinedTextField(
                                    value = returnedText,
                                    onValueChange = { returnedText = it; errorMsg = null },
                                    label = { Text(s.returnedQty) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("closing_returned_input")
                                )
                            }
                        }
                        BusinessType.SHOP -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = openingText,
                                    onValueChange = { openingText = it; errorMsg = null },
                                    label = { Text(s.openingQty) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("closing_opening_input")
                                )
                                OutlinedTextField(
                                    value = closingText,
                                    onValueChange = { closingText = it; errorMsg = null },
                                    label = { Text(s.closingQty) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("closing_closing_input")
                                )
                            }
                        }
                        BusinessType.ONLINE_SELLER -> {
                            OutlinedTextField(
                                value = dispatchedText,
                                onValueChange = { dispatchedText = it; errorMsg = null },
                                label = { Text("Direct Delivered Qty (Manual Adjustment)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = buyText,
                            onValueChange = { buyText = it },
                            label = { Text("Eff. ${s.buyPrice}") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = sellText,
                            onValueChange = { sellText = it },
                            label = { Text("Eff. ${s.sellPrice}") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes / Van / Shift") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Live calculation summary
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${s.soldQty}: ${FormatUtils.formatQty(soldPreview)} ${selectedItem?.unitType ?: ""}",
                                style = NumberStyleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Sales: ${FormatUtils.formatMoney(estSales, selectedItem?.currency ?: profile.defaultCurrencyCode)} · COGS: ${FormatUtils.formatMoney(estCogs, selectedItem?.currency ?: profile.defaultCurrencyCode)} · Gross Profit: ${FormatUtils.formatMoney(estGross, selectedItem?.currency ?: profile.defaultCurrencyCode)}",
                                style = NumberStyleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    if (errorMsg != null) {
                        Text(errorMsg ?: "", color = LossRed, style = MaterialTheme.typography.bodySmall)
                    }

                    Button(
                        onClick = {
                            val item = selectedItem
                            if (item == null) {
                                errorMsg = "Select a product first"
                                return@Button
                            }
                            if (soldPreview <= 0.0) {
                                errorMsg = "Calculated sold qty must be greater than 0"
                                return@Button
                            }
                            onSaveClosing(
                                item,
                                item.productName,
                                item.unitType,
                                dispatchedText.toDoubleOrNull() ?: 0.0,
                                returnedText.toDoubleOrNull() ?: 0.0,
                                openingText.toDoubleOrNull() ?: 0.0,
                                closingText.toDoubleOrNull() ?: 0.0,
                                buyText.toDoubleOrNull() ?: 0.0,
                                sellText.toDoubleOrNull() ?: 0.0,
                                FormatUtils.todayIso(),
                                notes
                            )
                            dispatchedText = ""
                            returnedText = "0"
                            closingText = ""
                            notes = ""
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_closing_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(s.recordClosing, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpensesTabContent(
    profile: BusinessProfile,
    expenses: List<ExpenseEntity>,
    onAddClick: () -> Unit,
    onDelete: (ExpenseEntity) -> Unit
) {
    val s = remember(profile.language) { AppStrings(profile.language) }
    val expByCurrency = remember(expenses) {
        expenses.groupBy { com.example.data.IsoCurrencyCatalog.find(it.currency).code }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val expLabel = if (expByCurrency.isEmpty()) {
                    FormatUtils.formatMoney(0.0, profile.defaultCurrencyCode)
                } else {
                    expByCurrency.entries.joinToString(" · ") { (code, amt) -> FormatUtils.formatMoney(amt, code) }
                }
                Text(
                    text = "${s.totalExpenses}: $expLabel",
                    style = NumberStyleMedium,
                    fontWeight = FontWeight.Bold,
                    color = WarningAmber,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Button(onClick = onAddClick, shape = RoundedCornerShape(12.dp), modifier = Modifier.testTag("add_expense_button")) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(s.addExpense)
                }
            }
        }
        items(expenses, key = { it.id }) { exp ->
            val cat = ExpenseCategory.fromKey(exp.category)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(exp.description, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "${if (profile.language == AppLanguage.BN) cat.labelBn else cat.labelEn} · ${exp.date}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "-${FormatUtils.formatMoney(exp.amount, exp.currency)}",
                        style = NumberStyleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (cat == ExpenseCategory.DAMAGED_LOSS) LossRed else MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = { onDelete(exp) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = s.delete, tint = LossRed, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun EditSaleDialog(
    sale: SaleClosingEntity,
    profile: BusinessProfile,
    onDismiss: () -> Unit,
    onSave: (SaleClosingEntity) -> Unit
) {
    val s = remember(profile.language) { AppStrings(profile.language) }
    var soldText by remember { mutableStateOf(FormatUtils.formatQty(sale.soldQty)) }
    var sellPriceText by remember { mutableStateOf(FormatUtils.formatQty(sale.effectiveSellPrice)) }
    var buyPriceText by remember { mutableStateOf(FormatUtils.formatQty(sale.effectiveBuyPrice)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${s.edit}: ${sale.productName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = soldText,
                    onValueChange = { soldText = it },
                    label = { Text(s.soldQty) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                OutlinedTextField(
                    value = sellPriceText,
                    onValueChange = { sellPriceText = it },
                    label = { Text("Effective ${s.sellPrice}") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                OutlinedTextField(
                    value = buyPriceText,
                    onValueChange = { buyPriceText = it },
                    label = { Text("Effective ${s.buyPrice}") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    sale.copy(
                        soldQty = soldText.toDoubleOrNull() ?: sale.soldQty,
                        effectiveSellPrice = sellPriceText.toDoubleOrNull() ?: sale.effectiveSellPrice,
                        effectiveBuyPrice = buyPriceText.toDoubleOrNull() ?: sale.effectiveBuyPrice
                    )
                )
            }) { Text(s.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddExpenseSheet(
    profile: BusinessProfile,
    onDismiss: () -> Unit,
    onSave: (ExpenseCategory, String, Double, String) -> Unit
) {
    val s = remember(profile.language) { AppStrings(profile.language) }
    val cats = remember(profile.businessType) { ExpenseCategory.forProfile(profile.businessType) }
    var selectedCat by remember { mutableStateOf(cats.first()) }
    var desc by remember { mutableStateOf("") }
    var amtText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf(FormatUtils.todayIso()) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(s.addExpense, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                cats.forEach { cat ->
                    FilterChip(
                        selected = selectedCat == cat,
                        onClick = { selectedCat = cat },
                        label = { Text(if (profile.language == AppLanguage.BN) cat.labelBn else cat.labelEn) }
                    )
                }
            }
            OutlinedTextField(
                value = desc,
                onValueChange = { desc = it },
                label = { Text("Description") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = amtText,
                onValueChange = { amtText = it },
                label = { Text("Amount (${profile.defaultCurrencyInfo.symbol} ${profile.defaultCurrencyCode})") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = dateText,
                onValueChange = { dateText = it },
                label = { Text(s.dateLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    val amt = amtText.toDoubleOrNull() ?: return@Button
                    onSave(selectedCat, desc, amt, dateText)
                },
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text(s.save)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewOrderSheet(
    profile: BusinessProfile,
    stockItems: List<StockItemEntity>,
    onDismiss: () -> Unit,
    onSave: (
        stockItem: StockItemEntity?,
        customer: String,
        product: String,
        qty: Double,
        sell: Double,
        buy: Double,
        delivery: Double,
        status: OrderStatus,
        date: String,
        notes: String
    ) -> Unit
) {
    val active = remember(stockItems) { stockItems.filter { !FormatUtils.isItemIncomplete(it) } }
    var selectedItem by remember { mutableStateOf(active.firstOrNull()) }
    var customer by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("1") }
    var sellText by remember(selectedItem) { mutableStateOf(selectedItem?.sellPrice?.let { FormatUtils.formatQty(it) } ?: "") }
    var buyText by remember(selectedItem) { mutableStateOf(selectedItem?.buyPrice?.let { FormatUtils.formatQty(it) } ?: "") }
    var deliveryText by remember { mutableStateOf("120") }
    var status by remember { mutableStateOf(OrderStatus.PENDING) }
    var notes by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("New Online Order", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                active.forEach { item ->
                    FilterChip(
                        selected = selectedItem?.id == item.id,
                        onClick = { selectedItem = item },
                        label = { Text(item.productName.substringBefore(" (")) }
                    )
                }
            }
            OutlinedTextField(value = customer, onValueChange = { customer = it }, label = { Text("Customer Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(value = qtyText, onValueChange = { qtyText = it }, label = { Text("Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = deliveryText, onValueChange = { deliveryText = it }, label = { Text("Delivery") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(value = buyText, onValueChange = { buyText = it }, label = { Text("Buy/pc") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = sellText, onValueChange = { sellText = it }, label = { Text("Sell/pc") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(OrderStatus.PENDING, OrderStatus.IN_TRANSIT, OrderStatus.DELIVERED).forEach { st ->
                    FilterChip(
                        selected = status == st,
                        onClick = { status = st },
                        label = { Text(if (profile.language == AppLanguage.BN) st.labelBn else st.labelEn) }
                    )
                }
            }
            OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes / Address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    val prod = selectedItem?.productName ?: "Custom Product"
                    val qty = qtyText.toDoubleOrNull() ?: 1.0
                    val sell = sellText.toDoubleOrNull() ?: 0.0
                    val buy = buyText.toDoubleOrNull() ?: 0.0
                    val deliv = deliveryText.toDoubleOrNull() ?: 0.0
                    onSave(selectedItem, customer, prod, qty, sell, buy, deliv, status, FormatUtils.todayIso(), notes)
                },
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Save Order")
            }
        }
    }
}

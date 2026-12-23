package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdminConfig
import com.example.data.AppLanguage
import com.example.data.AppStrings
import com.example.data.BusinessProfile
import com.example.data.BusinessType
import com.example.data.FormatUtils
import com.example.data.IsoCurrencyCatalog
import com.example.data.SizeUnit
import com.example.data.StockItemEntity
import com.example.data.StockStatus
import com.example.data.UnitType
import com.example.ui.components.EmptyLedgerState
import com.example.ui.components.IsoCurrencyPickerSheet
import com.example.ui.components.ProfileBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.LossRed
import com.example.ui.theme.NumberStyleMedium
import com.example.ui.theme.NumberStyleSmall
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.ProfitGreenBg
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberBg

private enum class StockFilter { ALL, ACTIVE, DRAFT, BULK }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockScreen(
    profile: BusinessProfile,
    adminConfig: AdminConfig,
    items: List<StockItemEntity>,
    initialFilterDrafts: Boolean = false,
    openAddOnLaunch: Boolean = false,
    onConsumeLaunchFlags: () -> Unit = {},
    onSaveStock: (
        existingId: Long,
        productName: String,
        unitType: UnitType,
        qty: Double,
        unitSize: Double?,
        sizeUnit: SizeUnit,
        pcsPerCarton: Int?,
        buyPrice: Double?,
        sellPrice: Double?,
        date: String,
        forceDraft: Boolean,
        notes: String,
        currencyCodeOverride: String?
    ) -> Unit,
    onDeleteStock: (StockItemEntity) -> Unit,
    onOpenCalculator: () -> Unit = {}
) {
    val s = remember(profile.language) { AppStrings(profile.language) }
    var searchQuery by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(if (initialFilterDrafts) StockFilter.DRAFT else StockFilter.ALL) }
    var editingItem by remember { mutableStateOf<StockItemEntity?>(null) }
    var showSheet by remember { mutableStateOf(false) }

    LaunchedEffect(initialFilterDrafts, openAddOnLaunch) {
        if (initialFilterDrafts) filter = StockFilter.DRAFT
        if (openAddOnLaunch) {
            editingItem = null
            showSheet = true
        }
        if (initialFilterDrafts || openAddOnLaunch) onConsumeLaunchFlags()
    }

    val filtered = remember(items, searchQuery, filter) {
        items.filter { item ->
            val matchQuery = searchQuery.isBlank() ||
                item.productName.contains(searchQuery, ignoreCase = true) ||
                item.notes.contains(searchQuery, ignoreCase = true)
            val matchFilter = when (filter) {
                StockFilter.ALL -> true
                StockFilter.ACTIVE -> !FormatUtils.isItemIncomplete(item)
                StockFilter.DRAFT -> FormatUtils.isItemIncomplete(item)
                StockFilter.BULK -> {
                    val u = UnitType.fromKey(item.unitType)
                    UnitType.isContainerUnit(u) || item.sourceContainerCount != null
                }
            }
            matchQuery && matchFilter
        }
    }

    val valueByCurrency = remember(items) {
        items.groupBy { IsoCurrencyCatalog.find(it.currency).code }
            .mapValues { (_, list) -> list.sumOf { FormatUtils.stockBuyValue(it) } }
    }
    val draftCount = remember(items) { items.count { FormatUtils.isItemIncomplete(it) } }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = s.stockTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (profile.businessType == BusinessType.DEALER) s.dealerUnitNotice else s.autoConvertNotice,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = onOpenCalculator,
                            modifier = Modifier.testTag("stock_calculator_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Calculate,
                                contentDescription = s.calculatorLabel,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        ProfileBadge(type = profile.businessType, language = profile.language)
                    }
                }
            }

            // Valuation Strip
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = s.stockValue,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            val valuationLabel = if (valueByCurrency.isEmpty()) {
                                FormatUtils.formatMoney(0.0, profile.defaultCurrencyCode)
                            } else {
                                valueByCurrency.entries.joinToString("  ·  ") { (code, total) ->
                                    FormatUtils.formatMoney(total, code)
                                }
                            }
                            Text(
                                text = valuationLabel,
                                style = NumberStyleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        if (draftCount > 0) {
                            StatusPill(
                                text = "$draftCount ${s.filterDraft}",
                                containerColor = WarningAmberBg,
                                contentColor = WarningAmber
                            )
                        } else {
                            StatusPill(
                                text = "${items.size} SKUs",
                                containerColor = ProfitGreenBg,
                                contentColor = ProfitGreen
                            )
                        }
                    }
                }
            }

            // Search & Filter Chips
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(s.search) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = s.search) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stock_search_input")
                )
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = filter == StockFilter.ALL,
                        onClick = { filter = StockFilter.ALL },
                        label = { Text("${s.filterAll} (${items.size})") }
                    )
                    FilterChip(
                        selected = filter == StockFilter.ACTIVE,
                        onClick = { filter = StockFilter.ACTIVE },
                        label = { Text(s.filterActive) }
                    )
                    FilterChip(
                        selected = filter == StockFilter.DRAFT,
                        onClick = { filter = StockFilter.DRAFT },
                        label = { Text("${s.filterDraft} ($draftCount)") },
                        modifier = Modifier.testTag("stock_filter_draft")
                    )
                    FilterChip(
                        selected = filter == StockFilter.BULK,
                        onClick = { filter = StockFilter.BULK },
                        label = { Text(s.filterBulk) }
                    )
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyLedgerState(
                        icon = Icons.Rounded.Inventory2,
                        title = s.emptyStockTitle,
                        body = s.emptyStockBody
                    )
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    val isDraft = FormatUtils.isItemIncomplete(item)
                    val cur = IsoCurrencyCatalog.find(item.currency).code
                    val breakdown = FormatUtils.stockBreakdownText(item, profile.language)
                    val itemBuyVal = FormatUtils.stockBuyValue(item)

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (isDraft) 1.5.dp else 1.dp,
                            color = if (isDraft) WarningAmber.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                editingItem = item
                                showSheet = true
                            }
                            .testTag("stock_card_${item.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.productName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.date} · ${if (item.notes.isNotBlank()) item.notes else item.unitType}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                if (isDraft) {
                                    StatusPill(
                                        text = s.filterDraft,
                                        containerColor = WarningAmberBg,
                                        contentColor = WarningAmber
                                    )
                                } else {
                                    StatusPill(
                                        text = FormatUtils.formatMoney(itemBuyVal, cur),
                                        containerColor = ProfitGreenBg,
                                        contentColor = ProfitGreen
                                    )
                                }
                            }

                            // Sub-unit breakdown badge (always visible!)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SwapHoriz,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = breakdown,
                                        style = NumberStyleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            // Price & action footer
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isDraft) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.WarningAmber,
                                            contentDescription = null,
                                            tint = WarningAmber,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = s.completeDetails,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = WarningAmber
                                        )
                                    }
                                } else {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "${s.buyPrice}: ${FormatUtils.formatMoney(item.buyPrice ?: 0.0, cur)}",
                                            style = NumberStyleSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${s.sellPrice}: ${FormatUtils.formatMoney(item.sellPrice ?: 0.0, cur)}",
                                            style = NumberStyleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            editingItem = item
                                            showSheet = true
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = s.edit,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(onClick = { onDeleteStock(item) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = s.delete,
                                            tint = LossRed,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingItem = null
                showSheet = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_stock_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = s.addStock)
        }
    }

    if (showSheet) {
        val defaultUnitKey = when (profile.businessType) {
            BusinessType.DEALER -> adminConfig.defaultDealerUnit
            BusinessType.SHOP -> adminConfig.defaultShopUnit
            BusinessType.ONLINE_SELLER -> adminConfig.defaultOnlineUnit
        }
        StockEditorSheet(
            profile = profile,
            existing = editingItem,
            defaultUnit = UnitType.fromKey(defaultUnitKey),
            onDismiss = { showSheet = false },
            onSave = { name, unit, qty, size, sizeUnit, ppc, buy, sell, date, forceDraft, notes, currencyOverride ->
                onSaveStock(
                    editingItem?.id ?: 0L,
                    name,
                    unit,
                    qty,
                    size,
                    sizeUnit,
                    ppc,
                    buy,
                    sell,
                    date,
                    forceDraft,
                    notes,
                    currencyOverride
                )
                showSheet = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StockEditorSheet(
    profile: BusinessProfile,
    existing: StockItemEntity?,
    defaultUnit: UnitType,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        unit: UnitType,
        qty: Double,
        size: Double?,
        sizeUnit: SizeUnit,
        ppc: Int?,
        buy: Double?,
        sell: Double?,
        date: String,
        forceDraft: Boolean,
        notes: String,
        currencyOverride: String?
    ) -> Unit
) {
    val s = remember(profile.language) { AppStrings(profile.language) }
    var name by remember { mutableStateOf(existing?.productName ?: "") }
    var selectedUnit by remember {
        mutableStateOf(if (existing != null) UnitType.fromKey(existing.unitType) else defaultUnit)
    }
    var qtyText by remember { mutableStateOf(existing?.quantity?.let { FormatUtils.formatQty(it) } ?: "") }
    var unitSizeText by remember { mutableStateOf(existing?.unitSize?.let { FormatUtils.formatQty(it) } ?: "") }
    var sizeUnit by remember {
        mutableStateOf(if (existing != null) SizeUnit.fromKey(existing.unitSizeUnit) else SizeUnit.KG)
    }
    var pcsPerCartonText by remember { mutableStateOf(existing?.pcsPerCarton?.toString() ?: "") }
    var buyText by remember { mutableStateOf(existing?.buyPrice?.let { FormatUtils.formatQty(it) } ?: "") }
    var sellText by remember { mutableStateOf(existing?.sellPrice?.let { FormatUtils.formatQty(it) } ?: "") }
    var selectedCurrencyCode by remember {
        mutableStateOf(IsoCurrencyCatalog.find(existing?.currency ?: profile.defaultCurrencyCode).code)
    }
    var showCurrencyPicker by remember { mutableStateOf(false) }
    var dateText by remember { mutableStateOf(existing?.date ?: FormatUtils.todayIso()) }
    var forceDraft by remember { mutableStateOf(existing?.status == StockStatus.DRAFT_PENDING_PRICE.key) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }
    val selectedCurrencyInfo = remember(selectedCurrencyCode) { IsoCurrencyCatalog.find(selectedCurrencyCode) }

    val showPcsPerCarton = selectedUnit == UnitType.CARTON
    val showUnitSize = selectedUnit == UnitType.SACK || selectedUnit == UnitType.BULK_PACK || selectedUnit == UnitType.CARTON || selectedUnit == UnitType.PIECE
    val isShopOrOnline = profile.businessType != BusinessType.DEALER
    val enteredQty = qtyText.toDoubleOrNull() ?: 0.0
    val enteredPpc = pcsPerCartonText.toIntOrNull() ?: 0
    val enteredSize = unitSizeText.toDoubleOrNull() ?: 0.0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existing == null) s.addStock else s.edit,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; validationError = null },
                label = { Text(s.productName) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stock_product_name_input")
            )

            Text(text = s.unitType, style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UnitType.entries.forEach { u ->
                    FilterChip(
                        selected = selectedUnit == u,
                        onClick = { selectedUnit = u },
                        label = { Text(if (profile.language == AppLanguage.BN) u.labelBn else u.labelEn) },
                        modifier = Modifier.testTag("unit_chip_${u.key}")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it; validationError = null },
                    label = { Text(s.quantity) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stock_qty_input")
                )
                if (showPcsPerCarton) {
                    OutlinedTextField(
                        value = pcsPerCartonText,
                        onValueChange = { pcsPerCartonText = it; validationError = null },
                        label = { Text(s.pcsPerCarton) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        isError = !forceDraft && enteredPpc <= 0,
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("stock_pcs_per_carton_input")
                    )
                }
            }

            if (showUnitSize) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = unitSizeText,
                        onValueChange = { unitSizeText = it },
                        label = { Text(s.unitSize) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(SizeUnit.KG, SizeUnit.LITER, SizeUnit.PCS, SizeUnit.GRAM).forEach { su ->
                            FilterChip(
                                selected = sizeUnit == su,
                                onClick = { sizeUnit = su },
                                label = { Text(if (profile.language == AppLanguage.BN) su.labelBn else su.labelEn) }
                            )
                        }
                    }
                }
            }

            // Live Auto-Conversion / Breakdown Preview
            if (enteredQty > 0 && ((showPcsPerCarton && enteredPpc > 0) || (UnitType.isContainerUnit(selectedUnit) && enteredSize > 0))) {
                val preview = when {
                    selectedUnit == UnitType.CARTON && enteredPpc > 0 -> {
                        val total = enteredQty * enteredPpc
                        if (isShopOrOnline && existing == null) {
                            "Auto-convert: ${FormatUtils.formatQty(enteredQty)} Cartons × $enteredPpc pcs = ${FormatUtils.formatQty(total)} Pieces"
                        } else {
                            "${FormatUtils.formatQty(enteredQty)} Cartons × $enteredPpc pcs = ${FormatUtils.formatQty(total)} pcs"
                        }
                    }
                    else -> {
                        val total = enteredQty * enteredSize
                        if (isShopOrOnline && existing == null) {
                            "Auto-convert: ${FormatUtils.formatQty(enteredQty)} ${selectedUnit.key} × ${FormatUtils.formatQty(enteredSize)} ${sizeUnit.key} = ${FormatUtils.formatQty(total)} ${sizeUnit.key}"
                        } else {
                            "${FormatUtils.formatQty(enteredQty)} ${selectedUnit.key} × ${FormatUtils.formatQty(enteredSize)} ${sizeUnit.key} = ${FormatUtils.formatQty(total)} ${sizeUnit.key}"
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = preview,
                        style = NumberStyleSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Optional per-entry ISO 4217 currency override
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showCurrencyPicker = true }
                    .testTag("stock_currency_override_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.currencyOverrideLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${selectedCurrencyInfo.symbol} ${selectedCurrencyInfo.code}",
                        style = NumberStyleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = buyText,
                    onValueChange = { buyText = it },
                    label = { Text("${s.buyPrice} (${selectedCurrencyInfo.symbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stock_buy_price_input")
                )
                OutlinedTextField(
                    value = sellText,
                    onValueChange = { sellText = it },
                    label = { Text("${s.sellPrice} (${selectedCurrencyInfo.symbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stock_sell_price_input")
                )
            }

            OutlinedTextField(
                value = dateText,
                onValueChange = { dateText = it },
                label = { Text(s.dateLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(if (profile.language == AppLanguage.BN) "নোট (ঐচ্ছিক)" else "Notes (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = WarningAmberBg,
                border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = s.saveAsDraft,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF78350F),
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = forceDraft,
                        onCheckedChange = { forceDraft = it },
                        modifier = Modifier.testTag("stock_draft_switch")
                    )
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = LossRed
                )
            }

            Button(
                onClick = {
                    if (name.isBlank()) {
                        validationError = "Please enter product name"
                        return@Button
                    }
                    if (enteredQty <= 0.0) {
                        validationError = "Please enter a valid quantity"
                        return@Button
                    }
                    if (!forceDraft && selectedUnit == UnitType.CARTON && enteredPpc <= 0) {
                        validationError = "Pcs per Carton is required for Carton unit (or save as Draft)"
                        return@Button
                    }
                    onSave(
                        name,
                        selectedUnit,
                        enteredQty,
                        unitSizeText.toDoubleOrNull(),
                        sizeUnit,
                        pcsPerCartonText.toIntOrNull(),
                        buyText.toDoubleOrNull(),
                        sellText.toDoubleOrNull(),
                        dateText,
                        forceDraft,
                        notes,
                        selectedCurrencyCode
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_stock_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(s.save, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showCurrencyPicker) {
        IsoCurrencyPickerSheet(
            language = profile.language,
            selectedCode = selectedCurrencyCode,
            onSelect = { info ->
                selectedCurrencyCode = info.code
                showCurrencyPicker = false
            },
            onDismiss = { showCurrencyPicker = false }
        )
    }
}

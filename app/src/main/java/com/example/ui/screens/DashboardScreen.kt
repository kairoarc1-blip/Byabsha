package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ActiveAlarmType
import com.example.data.AdminConfig
import com.example.data.AlarmRingtonePreset
import com.example.data.AlarmSoundPlayer
import com.example.data.AnalyticsSummary
import com.example.data.AppLanguage
import com.example.data.AppStrings
import com.example.data.BusinessProfile
import com.example.data.BusinessType
import com.example.data.FormatUtils
import com.example.data.IsoCurrencyCatalog
import com.example.data.OnlineOrderEntity
import com.example.data.OrderStatus
import com.example.data.SaleClosingEntity
import com.example.data.ShopSubtype
import com.example.data.SyncState
import com.example.ui.components.AlarmTimePickerDialog
import com.example.ui.components.AlarmTimeSelectorCard
import com.example.ui.components.CurrencySwitchPill
import com.example.ui.components.IsoCurrencyPickerSheet
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.ProfileBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.SyncStatusBadge
import com.example.ui.components.businessTypeIcon
import com.example.ui.components.profitColor
import com.example.ui.theme.LossRed
import com.example.ui.theme.LossRedBg
import com.example.ui.theme.NumberStyleSmall
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.ProfitGreenBg
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberBg

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    profile: BusinessProfile,
    adminConfig: AdminConfig,
    summary: AnalyticsSummary,
    syncState: SyncState,
    pendingSyncCount: Int,
    exchangeRates: Map<String, Double>,
    recentSales: List<SaleClosingEntity>,
    recentOrders: List<OnlineOrderEntity>,
    onSelectCurrency: (String) -> Unit,
    onSaveExchangeRate: (String, Double) -> Unit,
    onManualSync: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onSignOut: () -> Unit,
    onToggleLanguage: () -> Unit,
    onSetLanguage: (AppLanguage) -> Unit = { onToggleLanguage() },
    onToggleDarkTheme: () -> Unit,
    onSwitchBusinessType: (BusinessType) -> Unit,
    onToggleMockSeed: (Boolean) -> Unit,
    onSeedCurrentProfile: () -> Unit,
    onClearCurrentProfile: () -> Unit,
    onResetOnboarding: () -> Unit,
    onOpenStockAdd: () -> Unit,
    onOpenClosing: () -> Unit,
    onOpenSales: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenAbi: () -> Unit,
    onOpenDrafts: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onOpenCalculator: () -> Unit,
    onClearAllDemoData: () -> Unit,
    onUpdateProfileDetails: (
        businessName: String,
        ownerName: String,
        dailyOpeningTime: String,
        dailyClosingTime: String,
        currencyCode: String,
        businessType: BusinessType,
        shopSubtype: ShopSubtype?
    ) -> Unit,
    onUpdateAlarmSettings: (enabled: Boolean, preset: AlarmRingtonePreset, volume: Float) -> Unit,
    onTriggerTestAlarm: (ActiveAlarmType) -> Unit = {}
) {
    val context = LocalContext.current
    val s = remember(profile.language) { AppStrings(profile.language) }
    var logoTapCount by remember { mutableIntStateOf(0) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showEditProfileSheet by remember { mutableStateOf(false) }
    var showCurrencyPicker by remember { mutableStateOf(false) }
    var showSignOutWarning by remember { mutableStateOf(false) }
    var showRatePicker by remember { mutableStateOf(false) }
    var rateTargetCode by remember { mutableStateOf("USD") }
    var rateInputText by remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header with discreet 5-tap logo Admin trigger
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        logoTapCount += 1
                                        if (logoTapCount >= 5) {
                                            logoTapCount = 0
                                            onOpenAdminPanel()
                                        }
                                    }
                                    .testTag("dashboard_logo_admin_trigger"),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.byabsha_icon_fg),
                                    contentDescription = "Byabsha Logo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.businessName.ifBlank { "Byabsha" },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                ProfileBadge(
                                    type = profile.businessType,
                                    language = profile.language,
                                    shopSubtype = profile.shopSubtype
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onOpenCalculator,
                                modifier = Modifier.testTag("dashboard_calculator_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Calculate,
                                    contentDescription = s.calculatorLabel,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = { showSettingsSheet = true },
                                modifier = Modifier.testTag("dashboard_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = s.settings,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SyncStatusBadge(
                            syncState = syncState,
                            language = profile.language,
                            onClick = onManualSync
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CurrencySwitchPill(
                                currencyCode = profile.defaultCurrencyCode,
                                onClick = { showCurrencyPicker = true }
                            )
                            LanguageTogglePill(
                                language = profile.language,
                                onToggle = onToggleLanguage
                            )
                        }
                    }
                }
            }

            // Demo data active warning banner so user can wipe sample profit/loss to 0 in one tap
            if (profile.mockSeedEnabled) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = LossRedBg,
                        border = BorderStroke(1.dp, LossRed.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("demo_data_warning_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = LossRed,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = s.demoActiveBanner,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = LossRed,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Button(
                                onClick = onClearAllDemoData,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LossRed,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("clear_all_demo_data_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteSweep,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(s.clearAllDataCta)
                            }
                        }
                    }
                }
            }

            // Admin broadcast notice banner (if configured)
            if (adminConfig.noticeText.isNotBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Campaign,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = adminConfig.noticeText,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }

            // Hero Emerald Summary + Direct ABI CTA
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth(),
                    shadowElevation = 2.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF064E3B),
                                        Color(0xFF0F766E)
                                    )
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusPill(
                                        text = s.offlineBadge,
                                        containerColor = Color.White.copy(alpha = 0.16f),
                                        contentColor = Color(0xFFD1FAE5)
                                    )
                                    Text(
                                        text = "30d",
                                        style = NumberStyleSmall,
                                        color = Color(0xFFA7F3D0)
                                    )
                                }
                                Text(
                                    text = s.netProfitLoss,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFFD1FAE5)
                                )
                                Text(
                                    text = FormatUtils.formatMoney(summary.netIncome, summary.reportingCurrencyCode),
                                    style = MaterialTheme.typography.displaySmall,
                                    color = Color.White
                                )
                                Text(
                                    text = "${s.marginPct}: ${FormatUtils.formatPercent(summary.marginPct)} · ${s.ownerNameHint.takeIf { profile.ownerName.isBlank() } ?: profile.ownerName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFA7F3D0)
                                )
                                if (summary.totalSales == 0.0 && summary.stockValue == 0.0 && summary.totalExpenses == 0.0) {
                                    Text(
                                        text = s.emptyLedgerHint,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFFDE68A),
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }
                            if (adminConfig.enableAbi) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable(onClick = onOpenAbi)
                                            .testTag("header_abi_button"),
                                        shape = RoundedCornerShape(16.dp),
                                        color = Color(0xFFF59E0B)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = "ABI",
                                                tint = Color(0xFF451A03),
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "ABI",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF451A03)
                                            )
                                        }
                                    }
                                    Text(
                                        text = s.onlineOnlyBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFFDE68A)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2x2 KPI Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiMetricCard(
                            title = s.totalSales,
                            value = FormatUtils.formatMoney(summary.totalSales, summary.reportingCurrencyCode, compact = true),
                            subtitle = "${s.grossProfit}: ${FormatUtils.formatMoney(summary.grossProfit, summary.reportingCurrencyCode, compact = true)}",
                            icon = Icons.AutoMirrored.Rounded.TrendingUp,
                            accentColor = ProfitGreen,
                            containerTint = ProfitGreenBg,
                            onClick = onOpenSales,
                            modifier = Modifier.weight(1f),
                            testTag = "kpi_total_sales"
                        )
                        KpiMetricCard(
                            title = s.stockValue,
                            value = FormatUtils.formatMoney(summary.stockValue, summary.reportingCurrencyCode, compact = true),
                            subtitle = s.stockValueHint,
                            icon = Icons.Rounded.Inventory2,
                            accentColor = MaterialTheme.colorScheme.primary,
                            containerTint = MaterialTheme.colorScheme.primaryContainer,
                            onClick = onOpenStockAdd,
                            modifier = Modifier.weight(1f),
                            testTag = "kpi_stock_value"
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val isProfit = summary.netIncome >= 0
                        KpiMetricCard(
                            title = s.netProfitLoss,
                            value = FormatUtils.formatMoney(summary.netIncome, summary.reportingCurrencyCode, compact = true),
                            subtitle = "${s.totalExpenses}: ${FormatUtils.formatMoney(summary.totalExpenses, summary.reportingCurrencyCode, compact = true)}",
                            icon = Icons.Rounded.ReceiptLong,
                            accentColor = profitColor(summary.netIncome),
                            containerTint = if (isProfit) ProfitGreenBg else LossRedBg,
                            onClick = onOpenAnalytics,
                            modifier = Modifier.weight(1f),
                            testTag = "kpi_net_profit"
                        )
                        KpiMetricCard(
                            title = s.pendingAlerts,
                            value = "${summary.draftCount}",
                            subtitle = if (summary.draftCount > 0) "${summary.draftCount} ${s.draftBanner}" else s.pendingAlertsHint,
                            icon = Icons.Rounded.WarningAmber,
                            accentColor = if (summary.draftCount > 0) WarningAmber else ProfitGreen,
                            containerTint = if (summary.draftCount > 0) WarningAmberBg else ProfitGreenBg,
                            onClick = onOpenDrafts,
                            modifier = Modifier.weight(1f),
                            testTag = "kpi_draft_alerts"
                        )
                    }
                }
            }

            // Online Seller Pipeline Mini Summary
            if (profile.businessType == BusinessType.ONLINE_SELLER) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenSales)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (profile.language == AppLanguage.BN) "অর্ডার পাইপলাইন" else "Order Pipeline",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OrderCounterChip("Pending", summary.pendingOrderCount, WarningAmber, WarningAmberBg, Modifier.weight(1f))
                                OrderCounterChip("Transit", summary.inTransitOrderCount, Color(0xFF0284C7), Color(0xFFE0F2FE), Modifier.weight(1f))
                                OrderCounterChip("Delivered", summary.deliveredOrderCount, ProfitGreen, ProfitGreenBg, Modifier.weight(1f))
                                OrderCounterChip("Returns", summary.returnedGoodCount + summary.returnedDamagedCount, LossRed, LossRedBg, Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Quick Actions
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = s.quickActions)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionTile(
                            label = s.addStock,
                            icon = Icons.Rounded.AddBox,
                            tint = MaterialTheme.colorScheme.primary,
                            onClick = onOpenStockAdd,
                            modifier = Modifier.weight(1f),
                            testTag = "qa_add_stock"
                        )
                        QuickActionTile(
                            label = s.eodClosing,
                            icon = Icons.Rounded.FactCheck,
                            tint = MaterialTheme.colorScheme.secondary,
                            onClick = onOpenClosing,
                            modifier = Modifier.weight(1f),
                            testTag = "qa_eod_closing"
                        )
                        QuickActionTile(
                            label = s.salesReports,
                            icon = Icons.Rounded.ReceiptLong,
                            tint = MaterialTheme.colorScheme.tertiary,
                            onClick = onOpenSales,
                            modifier = Modifier.weight(1f),
                            testTag = "qa_sales"
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionTile(
                            label = s.analyticsTitle,
                            icon = Icons.Rounded.Analytics,
                            tint = Color(0xFF0F766E),
                            onClick = onOpenAnalytics,
                            modifier = Modifier.weight(1f),
                            testTag = "qa_analytics"
                        )
                        QuickActionTile(
                            label = s.calculatorLabel,
                            icon = Icons.Rounded.Calculate,
                            tint = Color(0xFF2563EB),
                            onClick = onOpenCalculator,
                            modifier = Modifier.weight(1f),
                            testTag = "qa_calculator"
                        )
                        if (adminConfig.enableAbi) {
                            QuickActionTile(
                                label = s.abiAdvisor,
                                icon = Icons.Rounded.AutoAwesome,
                                tint = Color(0xFFD97706),
                                onClick = onOpenAbi,
                                modifier = Modifier.weight(1f),
                                testTag = "qa_abi"
                            )
                        }
                    }
                }
            }

            // Recent Activity Snapshot
            item {
                SectionHeader(
                    title = s.recentActivity,
                    trailingText = s.salesReports,
                    onTrailingClick = onOpenSales
                )
            }
            if (profile.businessType == BusinessType.ONLINE_SELLER) {
                items(recentOrders.take(4).size) { idx ->
                    val o = recentOrders[idx]
                    val st = OrderStatus.fromKey(o.status)
                    val (bg, fg) = when (st) {
                        OrderStatus.DELIVERED -> ProfitGreenBg to ProfitGreen
                        OrderStatus.RETURNED_DAMAGED -> LossRedBg to LossRed
                        OrderStatus.RETURNED_GOOD -> WarningAmberBg to WarningAmber
                        OrderStatus.IN_TRANSIT -> Color(0xFFE0F2FE) to Color(0xFF0369A1)
                        OrderStatus.PENDING -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${o.orderRef} · ${o.productName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${o.customerName} · ${FormatUtils.formatQty(o.quantity)} ${o.unitType} · ${o.date}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = FormatUtils.formatMoney(o.quantity * o.unitSellPrice, o.currency),
                                    style = NumberStyleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                StatusPill(
                                    text = if (profile.language == AppLanguage.BN) st.labelBn else st.labelEn,
                                    containerColor = bg,
                                    contentColor = fg
                                )
                            }
                        }
                    }
                }
            } else {
                items(recentSales.take(4).size) { idx ->
                    val sale = recentSales[idx]
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sale.productName,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${FormatUtils.formatQty(sale.soldQty)} ${sale.unitType} sold · ${sale.date}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = FormatUtils.formatMoney(sale.grossSales, sale.currency),
                                    style = NumberStyleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "+${FormatUtils.formatMoney(sale.grossProfit, sale.currency)}",
                                    style = NumberStyleSmall,
                                    color = profitColor(sale.grossProfit)
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    // Quick Settings, Cloud Sync & Backup, Exchange Rates, Mock Seed Toggle, Sign Out & Discreet Admin Trigger
    if (showSettingsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = s.settings,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                // Prominent Language Switcher (বাংলা / English) inside Settings
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Translate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (profile.language == AppLanguage.BN) "ভাষা (Language)" else "Language / ভাষা",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AppLanguage.entries.forEach { lang ->
                                val active = profile.language == lang
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSetLanguage(lang) }
                                        .testTag("settings_language_${lang.code}"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = if (active) 2.dp else 1.dp,
                                        color = if (active) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (lang == AppLanguage.BN) "বাংলা" else "English",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (active) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Direct Editable Business Profile Summary Card (change Name, Owner, Closing Time, Currency, Type anytime)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            showSettingsSheet = false
                            showEditProfileSheet = true
                        }
                        .testTag("settings_edit_profile_card")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = profile.businessName.ifBlank { "Byabsha" },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${profile.ownerName} · ${FormatUtils.formatTime12h(profile.dailyOpeningTime)} – ${FormatUtils.formatTime12h(profile.dailyClosingTime)} · ${profile.defaultCurrencyCode}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = s.editProfileCta,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = s.editProfileTitle,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Opening & Closing Alarm Settings Card (Preset, Volume, Test/Stop, Native OS Alarm helper)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        var clockNowText by remember {
                            mutableStateOf(
                                FormatUtils.formatTime12h(SimpleDateFormat("HH:mm", Locale.US).format(Date()))
                            )
                        }
                        var testAudioStatus by remember { mutableStateOf<String?>(null) }

                        LaunchedEffect(Unit) {
                            val fmt = SimpleDateFormat("HH:mm", Locale.US)
                            while (true) {
                                clockNowText = FormatUtils.formatTime12h(fmt.format(Date()))
                                delay(5_000L)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = s.alarmSettingsTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${FormatUtils.formatTime12h(profile.dailyOpeningTime)} · ${FormatUtils.formatTime12h(profile.dailyClosingTime)}",
                                        style = NumberStyleSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (profile.language == AppLanguage.BN) "ফোনের ঘড়ি এখন: $clockNowText"
                                        else "Device clock now: $clockNowText",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Switch(
                                checked = profile.alarmEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdateAlarmSettings(enabled, profile.alarmRingtonePreset, profile.alarmVolume)
                                },
                                modifier = Modifier.testTag("settings_alarm_toggle")
                            )
                        }

                        // Ringtone Preset selector
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AlarmRingtonePreset.entries.forEach { preset ->
                                FilterChip(
                                    selected = profile.alarmRingtonePreset == preset,
                                    onClick = {
                                        onUpdateAlarmSettings(profile.alarmEnabled, preset, profile.alarmVolume)
                                    },
                                    label = {
                                        Text(
                                            text = if (profile.language == AppLanguage.BN) preset.labelBn else preset.labelEn,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Volume Slider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.VolumeUp, null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(s.alarmVolumeLabel, style = MaterialTheme.typography.labelSmall)
                            Slider(
                                value = profile.alarmVolume,
                                onValueChange = { v ->
                                    onUpdateAlarmSettings(profile.alarmEnabled, profile.alarmRingtonePreset, v)
                                },
                                valueRange = 0.1f..1.0f,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Test Sound & Stop buttons (uses Media stream so sound plays even if Alarm stream is muted/emulator)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    testAudioStatus = if (profile.language == AppLanguage.BN) "বাজছে..." else "Playing..."
                                    AlarmSoundPlayer.startLoop(
                                        preset = profile.alarmRingtonePreset,
                                        volume = profile.alarmVolume,
                                        singleBurst = true,
                                        context = context,
                                        preferMediaStream = true,
                                        onStatus = { status ->
                                            testAudioStatus = status
                                            Toast.makeText(context, status, Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                },
                                modifier = Modifier.weight(1f).testTag("settings_alarm_test_button")
                            ) {
                                Icon(Icons.Rounded.NotificationsActive, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.alarmTestButton, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    AlarmSoundPlayer.stop()
                                    testAudioStatus = null
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Stop, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.alarmStopButton, maxLines = 1)
                            }
                        }

                        if (!testAudioStatus.isNullOrBlank()) {
                            Text(
                                text = testAudioStatus ?: "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }

                        // Instant End-to-End Alarm Popup Preview Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    showSettingsSheet = false
                                    onTriggerTestAlarm(ActiveAlarmType.OPENING)
                                },
                                modifier = Modifier.weight(1f).testTag("settings_test_opening_popup")
                            ) {
                                Text(
                                    text = if (profile.language == AppLanguage.BN) "Opening টেস্ট" else "Test Opening",
                                    maxLines = 1
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    showSettingsSheet = false
                                    onTriggerTestAlarm(ActiveAlarmType.CLOSING)
                                },
                                modifier = Modifier.weight(1f).testTag("settings_test_closing_popup")
                            ) {
                                Text(
                                    text = if (profile.language == AppLanguage.BN) "Closing টেস্ট" else "Test Closing",
                                    maxLines = 1
                                )
                            }
                        }

                        // Native OS Alarm & Copy Reminder helpers
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    AlarmSoundPlayer.launchNativeAlarmOrCopy(
                                        context = context,
                                        timeHhMm = profile.dailyOpeningTime,
                                        label = s.alarmOpeningHeadline
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Alarm, null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(FormatUtils.formatTime12h(profile.dailyOpeningTime), maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    AlarmSoundPlayer.launchNativeAlarmOrCopy(
                                        context = context,
                                        timeHhMm = profile.dailyClosingTime,
                                        label = s.alarmClosingHeadline
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Alarm, null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(FormatUtils.formatTime12h(profile.dailyClosingTime), maxLines = 1)
                            }
                        }
                        TextButton(
                            onClick = {
                                val text = "${profile.businessName}: ${s.alarmOpeningHeadline} (${FormatUtils.formatTime12h(profile.dailyOpeningTime)}) · ${s.alarmClosingHeadline} (${FormatUtils.formatTime12h(profile.dailyClosingTime)})"
                                AlarmSoundPlayer.copyReminderToClipboard(context, text)
                            },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.alarmCopyReminder)
                        }
                    }
                }

                // Cloud Sync & JSON Backup Section
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = s.cloudBackupSection,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            SyncStatusBadge(
                                syncState = syncState,
                                language = profile.language,
                                onClick = onManualSync
                            )
                        }
                        Button(
                            onClick = onManualSync,
                            modifier = Modifier.fillMaxWidth().testTag("settings_sync_now_button")
                        ) {
                            Icon(Icons.Rounded.CloudSync, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.syncNow)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    showSettingsSheet = false
                                    onExportBackup()
                                },
                                modifier = Modifier.weight(1f).testTag("export_backup_button")
                            ) {
                                Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Export .json", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    showSettingsSheet = false
                                    onImportBackup()
                                },
                                modifier = Modifier.weight(1f).testTag("import_backup_button")
                            ) {
                                Icon(Icons.Rounded.Upload, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Import .json", maxLines = 1)
                            }
                        }
                    }
                }

                // Manual Exchange Rates Section
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.CurrencyExchange, null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = s.exchangeRatesTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (exchangeRates.isNotEmpty()) {
                            exchangeRates.forEach { (code, rate) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("1 $code =", style = NumberStyleSmall)
                                    Text("$rate ${profile.defaultCurrencyCode}", style = NumberStyleSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { showRatePicker = true },
                                modifier = Modifier.width(96.dp)
                            ) {
                                Text(rateTargetCode, maxLines = 1)
                            }
                            OutlinedTextField(
                                value = rateInputText,
                                onValueChange = { rateInputText = it },
                                label = { Text("to ${profile.defaultCurrencyCode}") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val v = rateInputText.toDoubleOrNull() ?: return@Button
                                    onSaveExchangeRate(rateTargetCode, v)
                                    rateInputText = ""
                                }
                            ) {
                                Text(s.save)
                            }
                        }
                    }
                }

                Text(text = s.switchProfile, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BusinessType.entries.forEach { type ->
                        val active = profile.businessType == type
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSwitchBusinessType(type) }
                                .testTag("switch_profile_${type.key}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = businessTypeIcon(type),
                                    contentDescription = type.labelEn,
                                    tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (profile.language == AppLanguage.BN) type.labelBn.substringBefore(" ") else type.labelEn.substringBefore(" "),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Dark theme toggle
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(
                                imageVector = if (profile.darkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                                contentDescription = null
                            )
                            Text(if (profile.language == AppLanguage.BN) "ডার্ক মোড" else "Dark Theme")
                        }
                        Switch(checked = profile.darkTheme, onCheckedChange = { onToggleDarkTheme() })
                    }
                }

                // Mock seed data toggle for testing all 3 profiles
                if (adminConfig.enableMockSeed) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = s.mockSeedToggle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Switch(
                                    checked = profile.mockSeedEnabled,
                                    onCheckedChange = onToggleMockSeed,
                                    modifier = Modifier.testTag("settings_mock_seed_toggle")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onSeedCurrentProfile,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = if (profile.language == AppLanguage.BN) "সিড রিলোড" else "Reload Seed",
                                        maxLines = 1
                                    )
                                }
                                OutlinedButton(
                                    onClick = onClearCurrentProfile,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = LossRed),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.DeleteSweep, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (profile.language == AppLanguage.BN) "ক্লিয়ার" else "Clear",
                                        maxLines = 1
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    showSettingsSheet = false
                                    onClearAllDemoData()
                                },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = LossRed),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_clear_all_data_button")
                            ) {
                                Icon(Icons.Rounded.DeleteSweep, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.clearAllDataCta)
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        showSettingsSheet = false
                        onResetOnboarding()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurface)
                ) {
                    Text(if (profile.language == AppLanguage.BN) "ব্যবসার তথ্য পুনরায় সেট করুন" else "Edit Business Setup / Onboarding")
                }

                OutlinedButton(
                    onClick = {
                        showSettingsSheet = false
                        if (pendingSyncCount > 0) {
                            showSignOutWarning = true
                        } else {
                            onSignOut()
                        }
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = LossRed),
                    modifier = Modifier.fillMaxWidth().testTag("settings_sign_out_button")
                ) {
                    Icon(Icons.Rounded.Logout, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(s.signOutLabel)
                }

                // Discreet hidden admin shortcut
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            showSettingsSheet = false
                            onOpenAdminPanel()
                        }
                        .padding(vertical = 10.dp)
                        .testTag("settings_admin_shortcut"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = "Admin",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Admin Console · v2.0",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                        )
                    }
                }
            }
        }
    }

    if (showCurrencyPicker) {
        IsoCurrencyPickerSheet(
            language = profile.language,
            selectedCode = profile.defaultCurrencyCode,
            onSelect = { info ->
                onSelectCurrency(info.code)
                showCurrencyPicker = false
            },
            onDismiss = { showCurrencyPicker = false }
        )
    }

    if (showRatePicker) {
        IsoCurrencyPickerSheet(
            language = profile.language,
            selectedCode = rateTargetCode,
            onSelect = { info ->
                rateTargetCode = info.code
                showRatePicker = false
            },
            onDismiss = { showRatePicker = false }
        )
    }

    if (showEditProfileSheet) {
        EditBusinessProfileSheet(
            profile = profile,
            onSave = { name, owner, openingTime, closingTime, currencyCode, type, subtype ->
                onUpdateProfileDetails(name, owner, openingTime, closingTime, currencyCode, type, subtype)
                showEditProfileSheet = false
            },
            onDismiss = { showEditProfileSheet = false }
        )
    }

    if (showSignOutWarning) {
        AlertDialog(
            onDismissRequest = { showSignOutWarning = false },
            title = { Text(s.unsyncedWarningTitle) },
            text = { Text(s.unsyncedWarningBody(pendingSyncCount)) },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutWarning = false
                        onManualSync()
                    }
                ) { Text(s.syncFirst) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showSignOutWarning = false
                        onSignOut()
                    }
                ) { Text(s.signOutAnyway, color = LossRed) }
            }
        )
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun OrderCounterChip(
    label: String,
    count: Int,
    fg: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = bg
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = "$count", style = NumberStyleSmall, fontWeight = FontWeight.Bold, color = fg)
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = fg, maxLines = 1)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditBusinessProfileSheet(
    profile: BusinessProfile,
    onSave: (
        businessName: String,
        ownerName: String,
        dailyOpeningTime: String,
        dailyClosingTime: String,
        currencyCode: String,
        businessType: BusinessType,
        shopSubtype: ShopSubtype?
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val s = remember(profile.language) { AppStrings(profile.language) }
    var name by remember(profile.businessName) { mutableStateOf(profile.businessName) }
    var owner by remember(profile.ownerName) { mutableStateOf(profile.ownerName) }
    var openingTime by remember(profile.dailyOpeningTime) { mutableStateOf(profile.dailyOpeningTime.ifBlank { "09:00" }) }
    var closingTime by remember(profile.dailyClosingTime) { mutableStateOf(profile.dailyClosingTime.ifBlank { "21:00" }) }
    var showOpeningPicker by remember { mutableStateOf(false) }
    var showClosingPicker by remember { mutableStateOf(false) }
    var currencyCode by remember(profile.defaultCurrencyCode) { mutableStateOf(profile.defaultCurrencyCode) }
    var selectedType by remember(profile.businessType) { mutableStateOf(profile.businessType) }
    var shopSubtype by remember(profile.shopSubtype) { mutableStateOf(profile.shopSubtype ?: ShopSubtype.RETAIL_STORE) }
    var showCurrencyPicker by remember { mutableStateOf(false) }

    val timePresets = listOf("19:00", "20:00", "21:00", "22:00", "23:00")
    val currencyInfo = remember(currencyCode) { IsoCurrencyCatalog.find(currencyCode) }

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
                text = s.editProfileTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(s.businessNameLabel) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_profile_business_name")
            )

            OutlinedTextField(
                value = owner,
                onValueChange = { owner = it },
                label = { Text(s.ownerNameLabel) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_profile_owner_name")
            )

            // 12-hour AM/PM mobile alarm dial picker for Opening Time
            AlarmTimeSelectorCard(
                label = s.openingTimeLabel,
                hint = s.openingTimeHint,
                timeHhMm = openingTime,
                accentColor = MaterialTheme.colorScheme.primary,
                onClick = { showOpeningPicker = true },
                testTag = "edit_profile_opening_time"
            )

            // 12-hour AM/PM mobile alarm dial picker for Closing Time + Quick Presets
            AlarmTimeSelectorCard(
                label = s.closingTimeLabel,
                hint = s.closingTimeHint,
                timeHhMm = closingTime,
                accentColor = MaterialTheme.colorScheme.secondary,
                onClick = { showClosingPicker = true },
                testTag = "edit_profile_closing_time"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                timePresets.forEach { preset ->
                    val selected = FormatUtils.normalizeClosingTime(closingTime) == preset
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { closingTime = preset },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = FormatUtils.formatTime12h(preset),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                                else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Currency picker trigger
            OutlinedButton(
                onClick = { showCurrencyPicker = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("${s.currencyLabel}: ${currencyInfo.code} (${currencyInfo.symbol})")
            }

            // Business Type switcher
            Text(
                text = s.switchProfile,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BusinessType.entries.forEach { type ->
                    val active = selectedType == type
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedType = type },
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = businessTypeIcon(type),
                                contentDescription = type.labelEn,
                                tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (profile.language == AppLanguage.BN) type.labelBn.substringBefore(" ") else type.labelEn.substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = selectedType == BusinessType.SHOP) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ShopSubtype.entries.forEach { sub ->
                        FilterChip(
                            selected = shopSubtype == sub,
                            onClick = { shopSubtype = sub },
                            label = {
                                Text(
                                    text = if (profile.language == AppLanguage.BN) sub.labelBn else sub.labelEn,
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val normalizedOpen = FormatUtils.normalizeClosingTime(openingTime) ?: "09:00"
                    val normalizedClose = FormatUtils.normalizeClosingTime(closingTime) ?: "21:00"
                    onSave(
                        name,
                        owner,
                        normalizedOpen,
                        normalizedClose,
                        currencyCode,
                        selectedType,
                        if (selectedType == BusinessType.SHOP) shopSubtype else null
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("edit_profile_save_button")
            ) {
                Text(s.save, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showCurrencyPicker) {
        IsoCurrencyPickerSheet(
            language = profile.language,
            selectedCode = currencyCode,
            onSelect = { info ->
                currencyCode = info.code
                showCurrencyPicker = false
            },
            onDismiss = { showCurrencyPicker = false }
        )
    }

    if (showOpeningPicker) {
        AlarmTimePickerDialog(
            title = s.openingTimeLabel,
            initialTimeHhMm = openingTime,
            language = profile.language,
            onConfirm = { picked ->
                openingTime = picked
                showOpeningPicker = false
            },
            onDismiss = { showOpeningPicker = false }
        )
    }

    if (showClosingPicker) {
        AlarmTimePickerDialog(
            title = s.closingTimeLabel,
            initialTimeHhMm = closingTime,
            language = profile.language,
            onConfirm = { picked ->
                closingTime = picked
                showClosingPicker = false
            },
            onDismiss = { showClosingPicker = false }
        )
    }
}

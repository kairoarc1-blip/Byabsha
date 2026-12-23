package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Inventory
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdminConfig
import com.example.data.AnalyticsSummary
import com.example.data.AppLanguage
import com.example.data.AppStrings
import com.example.data.BusinessProfile
import com.example.data.FormatUtils
import com.example.data.TimeRange
import com.example.ui.components.EmptyLedgerState
import com.example.ui.components.RevenueProfitBarChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.profitColor
import com.example.ui.theme.NumberStyleLarge
import com.example.ui.theme.NumberStyleMedium
import com.example.ui.theme.NumberStyleSmall
import com.example.ui.theme.ProfitGreenBg
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberBg

@Composable
fun AnalyticsScreen(
    profile: BusinessProfile,
    adminConfig: AdminConfig,
    selectedRange: TimeRange,
    summary: AnalyticsSummary,
    convertToBase: Boolean,
    onSelectRange: (TimeRange) -> Unit,
    onSelectReportingCurrency: (String) -> Unit,
    onToggleConvertToBase: (Boolean) -> Unit,
    onOpenAbi: () -> Unit
) {
    val s = remember(profile.language) { AppStrings(profile.language) }

    if (!adminConfig.enableAnalytics) {
        EmptyLedgerState(
            icon = Icons.Rounded.Analytics,
            title = s.analyticsTitle,
            body = "Analytics module is currently paused by Admin settings."
        )
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.analyticsTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (adminConfig.enableAbi) {
                        TextButton(onClick = onOpenAbi) {
                            Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.padding(end = 4.dp))
                            Text("Ask ABI")
                        }
                    }
                }
            }

            // Daily / Weekly / Monthly / Yearly selector
            item {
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
                            label = { Text(if (profile.language == AppLanguage.BN) range.labelBn else range.labelEn) },
                            modifier = Modifier.testTag("analytics_range_${range.key}")
                        )
                    }
                }
            }

            // Multi-Currency Selector & Safe Conversion Notice (only shown when >1 currency exists)
            if (summary.distinctCurrencies.size > 1) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = s.multiCurrencyNotice,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                summary.distinctCurrencies.forEach { code ->
                                    FilterChip(
                                        selected = !convertToBase && summary.reportingCurrencyCode == code,
                                        onClick = { onSelectReportingCurrency(code) },
                                        label = { Text(code) },
                                        modifier = Modifier.testTag("analytics_currency_$code")
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${s.convertToBaseLabel} (${profile.defaultCurrencyCode})",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                                Switch(
                                    checked = convertToBase,
                                    onCheckedChange = onToggleConvertToBase,
                                    modifier = Modifier.testTag("analytics_convert_base_switch")
                                )
                            }
                            if (convertToBase && summary.missingRateCurrencies.isNotEmpty()) {
                                Text(
                                    text = "${s.missingRatesWarning} ${summary.missingRateCurrencies.joinToString(", ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarningAmber,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // Summary Margin KPI Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column {
                                Text("${s.totalSales} (${summary.reportingCurrencyCode})", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = FormatUtils.formatMoney(summary.totalSales, summary.reportingCurrencyCode),
                                    style = NumberStyleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(s.marginPct, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                StatusPill(
                                    text = FormatUtils.formatPercent(summary.marginPct),
                                    containerColor = ProfitGreenBg,
                                    contentColor = profitColor(summary.netIncome)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MetricCol(s.totalCogs, FormatUtils.formatMoney(summary.totalCogs, summary.reportingCurrencyCode))
                            MetricCol(s.grossProfit, FormatUtils.formatMoney(summary.grossProfit, summary.reportingCurrencyCode))
                            MetricCol(s.totalExpenses, FormatUtils.formatMoney(summary.totalExpenses, summary.reportingCurrencyCode))
                            MetricCol(s.netIncome, FormatUtils.formatMoney(summary.netIncome, summary.reportingCurrencyCode), highlight = profitColor(summary.netIncome))
                        }
                    }
                }
            }

            // Dynamic Canvas Bar Chart
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = s.revenueVsProfit,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        RevenueProfitBarChart(
                            points = summary.chartPoints,
                            revenueLabel = s.totalSales,
                            netLabel = s.netIncome
                        )
                    }
                }
            }

            // Top Selling Items
            item { SectionHeader(title = s.topSelling) }
            if (summary.topProducts.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No sales recorded in this period.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                val maxRev = summary.topProducts.maxOf { it.revenue }.coerceAtLeast(1.0)
                items(summary.topProducts) { prod ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = prod.productName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = FormatUtils.formatMoney(prod.revenue, prod.currencyCode),
                                    style = NumberStyleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (prod.revenue / maxRev).toFloat().coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${FormatUtils.formatQty(prod.soldQty)} ${prod.unitLabel} sold",
                                    style = NumberStyleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Profit ${FormatUtils.formatMoney(prod.profit, prod.currencyCode)} (${FormatUtils.formatPercent(prod.marginPct)})",
                                    style = NumberStyleSmall,
                                    color = profitColor(prod.profit)
                                )
                            }
                        }
                    }
                }
            }

            // Unit-wise Sold Quantities
            if (summary.unitWiseSold.isNotEmpty()) {
                item { SectionHeader(title = s.unitWiseSold) }
                item {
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
                            summary.unitWiseSold.forEach { (unit, qty) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = unit, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text(text = FormatUtils.formatQty(qty), style = NumberStyleMedium, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }

            // Expense Breakdown
            if (summary.expenseByCategory.isNotEmpty()) {
                item { SectionHeader(title = s.expenseBreakdown) }
                item {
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
                            summary.expenseByCategory.entries.sortedByDescending { it.value }.forEach { (cat, amt) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (profile.language == AppLanguage.BN) cat.labelBn else cat.labelEn,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = FormatUtils.formatMoney(amt, summary.reportingCurrencyCode),
                                        style = NumberStyleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = WarningAmber
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Slow-Moving Stock Alerts
            item { SectionHeader(title = s.slowMoving) }
            if (summary.slowMovingItems.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ProfitGreenBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Healthy turnover — no slow-moving stock flagged.",
                            style = MaterialTheme.typography.bodySmall,
                            color = profitColor(1.0),
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(summary.slowMovingItems) { item ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = WarningAmberBg,
                        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.productName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${FormatUtils.stockBreakdownText(item, profile.language)} · since ${item.date}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarningAmber
                                )
                            }
                            StatusPill(
                                text = FormatUtils.formatMoney(FormatUtils.stockBuyValue(item), item.currency, compact = true),
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = WarningAmber
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun MetricCol(label: String, value: String, highlight: androidx.compose.ui.graphics.Color? = null) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            style = NumberStyleSmall,
            fontWeight = FontWeight.Bold,
            color = highlight ?: MaterialTheme.colorScheme.onSurface
        )
    }
}

package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.AppStrings
import com.example.data.FormatUtils
import com.example.ui.theme.LossRed
import com.example.ui.theme.NumberStyleLarge
import com.example.ui.theme.NumberStyleMedium
import com.example.ui.theme.NumberStyleSmall
import com.example.ui.theme.ProfitGreen
import java.text.DecimalFormat
import kotlin.math.abs

data class CalcHistoryItem(
    val expression: String,
    val result: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessCalculatorSheet(
    language: AppLanguage,
    currencyCode: String,
    onDismiss: () -> Unit
) {
    val s = remember(language) { AppStrings(language) }
    var activeTab by remember { mutableIntStateOf(0) }
    var expression by remember { mutableStateOf("") }
    var resultText by remember { mutableStateOf("0") }
    var hasError by remember { mutableStateOf(false) }
    val history = remember { mutableStateListOf<CalcHistoryItem>() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                        imageVector = Icons.Rounded.Calculate,
                        contentDescription = s.calculatorLabel,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = s.calculatorLabel,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("calculator_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = s.close)
                }
            }

            PrimaryTabRow(selectedTabIndex = activeTab) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text(s.calcTabStandard) },
                    modifier = Modifier.testTag("calculator_tab_standard")
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text(s.calcTabBusiness) },
                    modifier = Modifier.testTag("calculator_tab_business")
                )
            }

            if (activeTab == 0) {
                StandardCalculatorBody(
                    expression = expression,
                    resultText = resultText,
                    hasError = hasError,
                    history = history,
                    historyLabel = s.calcHistory,
                    onInput = { token ->
                        hasError = false
                        when (token) {
                            "AC" -> {
                                expression = ""
                                resultText = "0"
                            }
                            "DEL" -> {
                                if (expression.isNotEmpty()) {
                                    expression = expression.dropLast(1)
                                    val preview = evaluateExpressionSafe(expression)
                                    resultText = preview ?: if (expression.isEmpty()) "0" else resultText
                                } else {
                                    resultText = "0"
                                }
                            }
                            "=" -> {
                                if (expression.isNotBlank()) {
                                    val eval = evaluateExpressionSafe(expression)
                                    if (eval == null) {
                                        hasError = true
                                        resultText = "Error"
                                    } else {
                                        history.add(0, CalcHistoryItem(expression, eval))
                                        if (history.size > 12) history.removeAt(history.lastIndex)
                                        resultText = eval
                                        expression = eval
                                    }
                                }
                            }
                            "+/-" -> {
                                val num = resultText.toDoubleOrNull()
                                if (num != null && num != 0.0) {
                                    val flipped = formatCalcNumber(-num)
                                    expression = flipped
                                    resultText = flipped
                                }
                            }
                            "%" -> {
                                val eval = evaluateExpressionSafe(expression)
                                val base = eval?.toDoubleOrNull() ?: resultText.toDoubleOrNull()
                                if (base != null) {
                                    val pct = formatCalcNumber(base / 100.0)
                                    expression = pct
                                    resultText = pct
                                }
                            }
                            else -> {
                                val ops = setOf("+", "−", "×", "÷")
                                val lastChar = expression.lastOrNull()?.toString()
                                val nextExpr = when {
                                    token in ops && expression.isEmpty() -> "0$token"
                                    token in ops && lastChar in ops -> expression.dropLast(1) + token
                                    token == "." && lastSegmentHasDot(expression) -> expression
                                    else -> expression + token
                                }
                                expression = nextExpr
                                val preview = evaluateExpressionSafe(nextExpr)
                                if (preview != null) resultText = preview
                            }
                        }
                    },
                    onSelectHistory = { item ->
                        hasError = false
                        expression = item.result
                        resultText = item.result
                    },
                    onClearHistory = { history.clear() }
                )
            } else {
                BusinessMathBody(
                    language = language,
                    currencyCode = currencyCode
                )
            }
        }
    }
}

@Composable
private fun StandardCalculatorBody(
    expression: String,
    resultText: String,
    hasError: Boolean,
    history: List<CalcHistoryItem>,
    historyLabel: String,
    onInput: (String) -> Unit,
    onSelectHistory: (CalcHistoryItem) -> Unit,
    onClearHistory: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Display Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = expression.ifBlank { " " },
                    style = NumberStyleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = resultText,
                    style = NumberStyleLarge.copy(fontSize = 32.sp),
                    color = if (hasError) LossRed else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calculator_display")
                )
            }
        }

        // Compact History Strip
        if (history.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "$historyLabel:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                history.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onSelectHistory(item) }
                    ) {
                        Text(
                            text = "${item.expression} = ${item.result}",
                            style = NumberStyleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            maxLines = 1
                        )
                    }
                }
                TextButton(onClick = onClearHistory) {
                    Text("Clear", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        val rows = listOf(
            listOf("AC", "DEL", "%", "÷"),
            listOf("7", "8", "9", "×"),
            listOf("4", "5", "6", "−"),
            listOf("1", "2", "3", "+"),
            listOf("+/-", "0", ".", "=")
        )

        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { label ->
                    val isEquals = label == "="
                    val isOp = label in setOf("÷", "×", "−", "+")
                    val isAction = label in setOf("AC", "DEL", "%")
                    val bgColor: Color
                    val fgColor: Color
                    when {
                        isEquals -> {
                            bgColor = MaterialTheme.colorScheme.primary
                            fgColor = MaterialTheme.colorScheme.onPrimary
                        }
                        isOp -> {
                            bgColor = MaterialTheme.colorScheme.secondaryContainer
                            fgColor = MaterialTheme.colorScheme.onSecondaryContainer
                        }
                        isAction -> {
                            bgColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                            fgColor = MaterialTheme.colorScheme.onTertiaryContainer
                        }
                        else -> {
                            bgColor = MaterialTheme.colorScheme.surface
                            fgColor = MaterialTheme.colorScheme.onSurface
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = bgColor,
                        border = if (!isEquals && !isOp) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onInput(label) }
                            .testTag("calc_btn_$label")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (label == "DEL") {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                    contentDescription = "Backspace",
                                    tint = fgColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Text(
                                    text = label,
                                    style = NumberStyleMedium.copy(fontSize = 20.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = fgColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BusinessMathBody(
    language: AppLanguage,
    currencyCode: String
) {
    val bn = language == AppLanguage.BN
    var buyText by remember { mutableStateOf("") }
    var sellText by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var discountText by remember { mutableStateOf("") }
    var cartonsText by remember { mutableStateOf("") }
    var ppcText by remember { mutableStateOf("") }
    var cartonPriceText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1) Profit & Margin Calculator
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (bn) "লাভ ও মার্জিন হিসাব" else "Profit & Margin",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = buyText,
                        onValueChange = { buyText = it },
                        label = { Text(if (bn) "ক্রয়মূল্য" else "Buy Price") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = sellText,
                        onValueChange = { sellText = it },
                        label = { Text(if (bn) "বিক্রয়মূল্য" else "Sell Price") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                val buy = buyText.toDoubleOrNull() ?: 0.0
                val sell = sellText.toDoubleOrNull() ?: 0.0
                val profit = sell - buy
                val marginPct = if (sell > 0.0) (profit / sell) * 100.0 else 0.0
                val markupPct = if (buy > 0.0) (profit / buy) * 100.0 else 0.0
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = "${if (bn) "লাভ" else "Profit"}: ${FormatUtils.formatMoney(profit, currencyCode)}",
                        style = NumberStyleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (profit >= 0) ProfitGreen else LossRed
                    )
                    Text(
                        text = "Margin ${FormatUtils.formatPercent(marginPct)} · Markup ${FormatUtils.formatPercent(markupPct)}",
                        style = NumberStyleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 2) Discount Calculator
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (bn) "ডিসকাউন্ট হিসাব" else "Discount Calculator",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text(if (bn) "মূল দাম" else "Original Price") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = discountText,
                        onValueChange = { discountText = it },
                        label = { Text(if (bn) "ছাড় %" else "Discount %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(0.75f)
                    )
                }
                val p = priceText.toDoubleOrNull() ?: 0.0
                val d = discountText.toDoubleOrNull() ?: 0.0
                val saved = p * (d / 100.0)
                val finalPrice = (p - saved).coerceAtLeast(0.0)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = "${if (bn) "চূড়ান্ত দাম" else "Final"}: ${FormatUtils.formatMoney(finalPrice, currencyCode)}",
                        style = NumberStyleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${if (bn) "ছাড়" else "Saved"}: ${FormatUtils.formatMoney(saved, currencyCode)}",
                        style = NumberStyleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 3) Carton -> Piece Breakdown Helper
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (bn) "কার্টন → পিস ও প্রতি পিসের দাম" else "Carton → Piece Converter",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = cartonsText,
                        onValueChange = { cartonsText = it },
                        label = { Text(if (bn) "কার্টন" else "Cartons") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = ppcText,
                        onValueChange = { ppcText = it },
                        label = { Text(if (bn) "পিস/কার্টন" else "Pcs/Carton") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = cartonPriceText,
                    onValueChange = { cartonPriceText = it },
                    label = { Text(if (bn) "প্রতি কার্টনের দাম (ঐচ্ছিক)" else "Price per Carton (Optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                val c = cartonsText.toDoubleOrNull() ?: 0.0
                val ppc = ppcText.toDoubleOrNull() ?: 0.0
                val cp = cartonPriceText.toDoubleOrNull() ?: 0.0
                val totalPcs = c * ppc
                val perPc = if (ppc > 0.0 && cp > 0.0) cp / ppc else 0.0
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    val infoLine = if (perPc > 0.0) {
                        "${FormatUtils.formatQty(totalPcs)} pcs · ${FormatUtils.formatMoney(perPc, currencyCode)}/pc · Total ${FormatUtils.formatMoney(c * cp, currencyCode)}"
                    } else {
                        "${FormatUtils.formatQty(totalPcs)} ${if (bn) "পিস মোট" else "total pcs"}"
                    }
                    Text(
                        text = infoLine,
                        style = NumberStyleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

private fun lastSegmentHasDot(expr: String): Boolean {
    val ops = setOf('+', '−', '×', '÷')
    val lastOpIdx = expr.indexOfLast { it in ops }
    val segment = if (lastOpIdx == -1) expr else expr.substring(lastOpIdx + 1)
    return '.' in segment
}

private fun formatCalcNumber(value: Double): String {
    if (value.isNaN() || value.isInfinite()) return "Error"
    val rounded = if (abs(value - value.toLong()) < 1e-10 && abs(value) < 1e14) {
        value.toLong().toString()
    } else {
        DecimalFormat("0.########").format(value)
    }
    return if (rounded == "-0") "0" else rounded
}

/**
 * Safe recursive-descent arithmetic parser supporting +, −, ×, ÷ with standard precedence.
 * Never throws; returns null on invalid syntax or division by zero.
 */
private fun evaluateExpressionSafe(raw: String): String? {
    val cleaned = raw.trim()
        .replace('×', '*')
        .replace('÷', '/')
        .replace('−', '-')
        .trimEnd('+', '-', '*', '/')
    if (cleaned.isBlank()) return null

    return try {
        val parser = ExprParser(cleaned)
        val result = parser.parseExpression()
        if (!parser.isAtEnd() || result.isNaN() || result.isInfinite()) null
        else formatCalcNumber(result)
    } catch (_: Exception) {
        null
    }
}

private class ExprParser(private val s: String) {
    private var pos = 0

    fun isAtEnd(): Boolean = pos >= s.length

    fun parseExpression(): Double {
        var value = parseTerm()
        while (pos < s.length) {
            when (s[pos]) {
                '+' -> {
                    pos++
                    value += parseTerm()
                }
                '-' -> {
                    pos++
                    value -= parseTerm()
                }
                else -> return value
            }
        }
        return value
    }

    private fun parseTerm(): Double {
        var value = parseFactor()
        while (pos < s.length) {
            when (s[pos]) {
                '*' -> {
                    pos++
                    value *= parseFactor()
                }
                '/' -> {
                    pos++
                    val divisor = parseFactor()
                    if (divisor == 0.0) throw ArithmeticException("Division by zero")
                    value /= divisor
                }
                else -> return value
            }
        }
        return value
    }

    private fun parseFactor(): Double {
        if (pos < s.length && s[pos] == '+') {
            pos++
            return parseFactor()
        }
        if (pos < s.length && s[pos] == '-') {
            pos++
            return -parseFactor()
        }
        val start = pos
        while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) {
            pos++
        }
        if (start == pos) throw IllegalArgumentException("Unexpected char")
        return s.substring(start, pos).toDouble()
    }
}

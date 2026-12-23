package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AdminConfig
import com.example.data.AppLanguage
import com.example.data.AppStrings
import com.example.data.UnitType
import com.example.ui.components.StatusPill
import com.example.ui.theme.LossRed
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.ProfitGreenBg

@Composable
fun AdminPanelScreen(
    language: AppLanguage,
    adminConfig: AdminConfig,
    onSaveConfig: (AdminConfig) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val s = remember(language) { AppStrings(language) }

    var emailInput by remember { mutableStateOf("") }
    var unlocked by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    var enableAbi by remember(adminConfig) { mutableStateOf(adminConfig.enableAbi) }
    var enableAnalytics by remember(adminConfig) { mutableStateOf(adminConfig.enableAnalytics) }
    var enableClosingReminder by remember(adminConfig) { mutableStateOf(adminConfig.enableClosingReminder) }
    var enableMockSeed by remember(adminConfig) { mutableStateOf(adminConfig.enableMockSeed) }
    var dealerUnit by remember(adminConfig) { mutableStateOf(adminConfig.defaultDealerUnit) }
    var shopUnit by remember(adminConfig) { mutableStateOf(adminConfig.defaultShopUnit) }
    var onlineUnit by remember(adminConfig) { mutableStateOf(adminConfig.defaultOnlineUnit) }
    var noticeText by remember(adminConfig) { mutableStateOf(adminConfig.noticeText) }
    var configuredAdminEmail by remember(adminConfig) { mutableStateOf(adminConfig.adminEmail) }
    var richDadW by remember(adminConfig) { mutableFloatStateOf(adminConfig.abiRichDadWeight.toFloat()) }
    var psychW by remember(adminConfig) { mutableFloatStateOf(adminConfig.abiPsychMoneyWeight.toFloat()) }
    var execW by remember(adminConfig) { mutableFloatStateOf(adminConfig.abiExecutionWeight.toFloat()) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Icon(Icons.Rounded.AdminPanelSettings, null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = s.adminTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            // Privacy Guarantee Banner
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ProfitGreenBg,
                border = BorderStroke(1.dp, ProfitGreen.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.PrivacyTip, null, tint = ProfitGreen)
                    Text(
                        text = s.adminPrivacyNote,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = ProfitGreen
                    )
                }
            }

            if (!unlocked) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Locked",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = s.adminGatePrompt,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedTextField(
                            value = emailInput,
                            onValueChange = { emailInput = it; authError = null },
                            label = { Text("Admin Gmail") },
                            placeholder = { Text("admin@gmail.com") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_email_input")
                        )
                        if (authError != null) {
                            Text(text = authError ?: "", color = LossRed, style = MaterialTheme.typography.bodySmall)
                        }
                        Button(
                            onClick = {
                                val normalized = emailInput.trim().lowercase()
                                val expected = adminConfig.adminEmail.trim().lowercase()
                                if (normalized.isNotBlank() && normalized == expected) {
                                    unlocked = true
                                } else {
                                    authError = "Unauthorized email. Enter the configured ADMIN_EMAIL."
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("admin_verify_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Verify & Unlock", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                StatusPill(
                    text = "Verified Admin Session",
                    containerColor = ProfitGreenBg,
                    contentColor = ProfitGreen
                )

                // Feature Flags
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Feature Flags", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        AdminSwitchRow("ABI Gemini Advisor", enableAbi) { enableAbi = it }
                        AdminSwitchRow("Analytics Hub", enableAnalytics) { enableAnalytics = it }
                        AdminSwitchRow("Closing Time Reminder", enableClosingReminder) { enableClosingReminder = it }
                        AdminSwitchRow("Mock Seed Data Controls", enableMockSeed) { enableMockSeed = it }
                    }
                }

                // Default Unit Presets
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Default Unit Presets", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        UnitPresetPicker("Dealer", dealerUnit) { dealerUnit = it }
                        UnitPresetPicker("Retail Shop", shopUnit) { shopUnit = it }
                        UnitPresetPicker("Online Seller", onlineUnit) { onlineUnit = it }
                    }
                }

                // Broadcast Notice & Admin Email
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Notices & Access", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = noticeText,
                            onValueChange = { noticeText = it },
                            label = { Text("Dashboard Notice Banner (optional)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = configuredAdminEmail,
                            onValueChange = { configuredAdminEmail = it },
                            label = { Text("Configured ADMIN_EMAIL") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // ABI Mindset Weights
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("ABI Mindset Weights", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        WeightSlider("Rich Dad Poor Dad (Cash Flow)", richDadW) { richDadW = it }
                        WeightSlider("Psychology of Money (Safety)", psychW) { psychW = it }
                        WeightSlider("Execution & Negotiation", execW) { execW = it }
                    }
                }

                Button(
                    onClick = {
                        val total = (richDadW + psychW + execW).coerceAtLeast(1f)
                        val rd = ((richDadW / total) * 100).toInt()
                        val pm = ((psychW / total) * 100).toInt()
                        val ex = (100 - rd - pm).coerceAtLeast(0)
                        onSaveConfig(
                            AdminConfig(
                                adminEmail = configuredAdminEmail.trim().ifBlank { AdminConfig.DEFAULT_ADMIN_EMAIL },
                                enableAbi = enableAbi,
                                enableAnalytics = enableAnalytics,
                                enableClosingReminder = enableClosingReminder,
                                enableMockSeed = enableMockSeed,
                                defaultDealerUnit = dealerUnit,
                                defaultShopUnit = shopUnit,
                                defaultOnlineUnit = onlineUnit,
                                noticeText = noticeText,
                                abiRichDadWeight = rd,
                                abiPsychMoneyWeight = pm,
                                abiExecutionWeight = ex
                            )
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("admin_save_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.VerifiedUser, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(s.save, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AdminSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun UnitPresetPicker(label: String, currentKey: String, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            UnitType.entries.forEach { u ->
                FilterChip(
                    selected = currentKey == u.key,
                    onClick = { onSelect(u.key) },
                    label = { Text(u.labelEn) }
                )
            }
        }
    }
}

@Composable
private fun WeightSlider(label: String, value: Float, onChange: (Float) -> Unit) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = label, style = MaterialTheme.typography.bodySmall)
            Text(text = "${value.toInt()}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
        Slider(value = value, onValueChange = onChange, valueRange = 0f..100f)
    }
}

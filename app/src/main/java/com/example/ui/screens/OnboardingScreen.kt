package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppLanguage
import com.example.data.AppStrings
import com.example.data.BusinessType
import com.example.data.FormatUtils
import com.example.data.IsoCurrencyCatalog
import com.example.data.ShopSubtype
import com.example.ui.components.AlarmTimePickerDialog
import com.example.ui.components.AlarmTimeSelectorCard
import com.example.ui.components.IsoCurrencyPickerSheet
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.StatusPill
import com.example.ui.components.businessTypeIcon
import com.example.ui.theme.NumberStyleMedium

@Composable
fun OnboardingScreen(
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    initialOwnerName: String = "",
    initialCurrencyCode: String = "BDT",
    onComplete: (
        businessType: BusinessType,
        shopSubtype: ShopSubtype?,
        businessName: String,
        ownerName: String,
        currencyCode: String,
        openingTime: String,
        closingTime: String,
        loadDemoData: Boolean
    ) -> Unit
) {
    val s = remember(language) { AppStrings(language) }
    var step by remember { mutableIntStateOf(2) } // Step 2 = Business Type, Step 3 = Profile Create
    var selectedType by remember { mutableStateOf(BusinessType.DEALER) }
    var shopSubtype by remember { mutableStateOf<ShopSubtype?>(ShopSubtype.RETAIL_STORE) }
    var businessName by remember { mutableStateOf("") }
    var ownerName by remember { mutableStateOf(initialOwnerName) }
    var currencyCode by remember { mutableStateOf(IsoCurrencyCatalog.find(initialCurrencyCode).code) }
    var showCurrencyPicker by remember { mutableStateOf(false) }
    var openingTime by remember { mutableStateOf("09:00") }
    var closingTime by remember { mutableStateOf("21:00") }
    var showOpeningPicker by remember { mutableStateOf(false) }
    var showClosingPicker by remember { mutableStateOf(false) }
    var loadDemoData by remember { mutableStateOf(false) }

    val timeOptions = listOf("19:00", "20:00", "21:00", "22:00", "23:00")
    val currencyInfo = remember(currencyCode) { IsoCurrencyCatalog.find(currencyCode) }

    if (step == 3) {
        BackHandler { step = 2 }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .widthIn(max = 580.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top bar with optional back + Brand + Language Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (step == 3) {
                        IconButton(onClick = { step = 2 }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = s.backLabel
                            )
                        }
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.byabsha_icon_fg),
                            contentDescription = "Byabsha Logo",
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Column {
                        Text(
                            text = "Byabsha",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Step $step of 3",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
                LanguageTogglePill(
                    language = language,
                    onToggle = {
                        onLanguageChange(if (language == AppLanguage.BN) AppLanguage.EN else AppLanguage.BN)
                    }
                )
            }

            // Progress Pill Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(1, 2, 3).forEach { idx ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (idx <= step) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                    )
                }
            }

            if (step == 2) {
                // STEP 2: Business Type Selection (+ optional Shop Subtype)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(
                        text = "STEP 2 · BUSINESS TYPE",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = s.selectBusinessType,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = s.onboardingSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BusinessType.entries.forEach { type ->
                        val selected = selectedType == type
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { selectedType = type }
                                .testTag("onboarding_type_${type.key}"),
                            shape = RoundedCornerShape(18.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.surfaceVariant
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = businessTypeIcon(type),
                                            contentDescription = type.labelEn,
                                            tint = if (selected) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (language == AppLanguage.BN) type.labelBn else type.labelEn,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (language == AppLanguage.BN) type.subtitleBn else type.subtitleEn,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }

                                // Optional Shop Subtype selector when Shop is chosen
                                AnimatedVisibility(visible = type == BusinessType.SHOP && selected) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = s.shopSubtypeLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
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
                                                            text = if (language == AppLanguage.BN) sub.labelBn else sub.labelEn,
                                                            maxLines = 1
                                                        )
                                                    },
                                                    modifier = Modifier.testTag("shop_subtype_${sub.key}")
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = { step = 3 },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("onboarding_next_step_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = s.nextStepCta,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.size(8.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(20.dp))
                }
            } else {
                // STEP 3: Profile Create (Name, Owner, Searchable ISO 4217 Currency, Closing Time)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(
                        text = "STEP 3 · PROFILE SETUP",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = s.onboardingTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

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
                        OutlinedTextField(
                            value = businessName,
                            onValueChange = { businessName = it },
                            label = { Text(s.businessNameLabel) },
                            placeholder = { Text(s.businessNameHint) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_business_name")
                        )
                        OutlinedTextField(
                            value = ownerName,
                            onValueChange = { ownerName = it },
                            label = { Text(s.ownerNameLabel) },
                            placeholder = { Text(s.ownerNameHint) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_owner_name")
                        )
                    }
                }

                // Global ISO 4217 Currency Picker + Closing Time
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = s.currencyLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showCurrencyPicker = true }
                                .testTag("onboarding_currency_picker_button"),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = currencyInfo.symbol,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Column {
                                        Text(
                                            text = "${currencyInfo.code} · ${currencyInfo.minorUnit} decimals",
                                            style = NumberStyleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = currencyInfo.name,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = s.currencyPickerTitle
                                )
                            }
                        }

                        AlarmTimeSelectorCard(
                            label = s.openingTimeLabel,
                            hint = s.openingTimeHint,
                            timeHhMm = openingTime,
                            accentColor = MaterialTheme.colorScheme.primary,
                            onClick = { showOpeningPicker = true },
                            testTag = "onboarding_opening_time_input"
                        )

                        AlarmTimeSelectorCard(
                            label = s.closingTimeLabel,
                            hint = s.closingTimeHint,
                            timeHhMm = closingTime,
                            accentColor = MaterialTheme.colorScheme.secondary,
                            onClick = { showClosingPicker = true },
                            testTag = "onboarding_closing_time_input"
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            timeOptions.forEach { t ->
                                val selected = FormatUtils.normalizeClosingTime(closingTime) == t
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { closingTime = t },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) MaterialTheme.colorScheme.secondaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.secondary
                                        else MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = FormatUtils.formatTime12h(t),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                                            else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Seed Data Starter Toggle
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = s.loadDemoDataLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = loadDemoData,
                            onCheckedChange = { loadDemoData = it },
                            modifier = Modifier.testTag("onboarding_demo_toggle")
                        )
                    }
                }

                Button(
                    onClick = {
                        val normalizedOpen = FormatUtils.normalizeClosingTime(openingTime) ?: "09:00"
                        val normalizedTime = FormatUtils.normalizeClosingTime(closingTime) ?: "21:00"
                        val defaultName = when (selectedType) {
                            BusinessType.DEALER -> if (language == AppLanguage.BN) "রহমান ট্রেডার্স" else "Rahman Traders"
                            BusinessType.SHOP -> if (language == AppLanguage.BN) "আশা স্টোর" else "Asha Store"
                            BusinessType.ONLINE_SELLER -> if (language == AppLanguage.BN) "ঢাকা স্টাইল পেজ" else "Dhaka Style Page"
                        }
                        onComplete(
                            selectedType,
                            if (selectedType == BusinessType.SHOP) shopSubtype else null,
                            businessName.ifBlank { defaultName },
                            ownerName.ifBlank { if (language == AppLanguage.BN) "মালিক" else "Owner" },
                            currencyCode,
                            normalizedOpen,
                            normalizedTime,
                            loadDemoData
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("onboarding_submit_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(
                        text = s.startDashboardCta,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showCurrencyPicker) {
        IsoCurrencyPickerSheet(
            language = language,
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
            language = language,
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
            language = language,
            onConfirm = { picked ->
                closingTime = picked
                showClosingPicker = false
            },
            onDismiss = { showClosingPicker = false }
        )
    }
}

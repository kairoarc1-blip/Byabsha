package com.example

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.signOutGoogle
import com.example.data.ActiveAlarmType
import com.example.data.AlarmScheduler
import com.example.data.AlarmSoundPlayer
import com.example.data.AppLanguage
import com.example.data.AppStrings
import com.example.data.FormatUtils
import com.example.data.PreferencesStore
import com.example.ui.ByabshaViewModel
import com.example.ui.components.AlarmModalDialog
import com.example.ui.components.BusinessCalculatorSheet
import com.example.ui.components.FloatingMustafaBubble
import com.example.ui.screens.AbiAdvisorScreen
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SalesClosingScreen
import com.example.ui.screens.StockScreen
import com.example.ui.theme.ByabshaTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

private enum class AppTab(
    val tag: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("nav_home", Icons.Rounded.Home, Icons.Outlined.Home),
    STOCK("nav_stock", Icons.Rounded.Inventory2, Icons.Outlined.Inventory2),
    SALES("nav_sales", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
    ANALYTICS("nav_analytics", Icons.Rounded.Analytics, Icons.Outlined.Analytics),
    ABI("nav_abi", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome)
}

class MainActivity : ComponentActivity() {
    private val pendingAlarmFromNotification = mutableStateOf<ActiveAlarmType?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before UI or Firebase operations
        configureAppCheck(this, intent)
        AlarmScheduler.ensureNotificationChannel(this)
        extractTriggeredAlarm(intent)

        enableEdgeToEdge()
        setContent {
            val prefs = remember { PreferencesStore(applicationContext) }
            val preAuthProfile by prefs.profileFlow.collectAsStateWithLifecycle(initialValue = com.example.data.BusinessProfile())
            val authScope = rememberCoroutineScope()
            var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
            val notificationAlarm by pendingAlarmFromNotification

            DisposableEffect(Unit) {
                val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                    currentUser = firebaseAuth.currentUser
                }
                Firebase.auth.addAuthStateListener(listener)
                onDispose {
                    Firebase.auth.removeAuthStateListener(listener)
                }
            }

            ByabshaTheme(
                darkTheme = preAuthProfile.darkTheme,
                useBengaliFont = preAuthProfile.language == AppLanguage.BN
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val user = currentUser
                    if (user == null) {
                        AuthScreen(
                            language = preAuthProfile.language,
                            onLanguageChange = { lang ->
                                authScope.launch { prefs.updateLanguage(lang) }
                            },
                            onAuthenticated = {
                                currentUser = Firebase.auth.currentUser
                            }
                        )
                    } else {
                        key(user.uid) {
                            val viewModel: ByabshaViewModel = viewModel(
                                key = user.uid,
                                factory = ByabshaViewModel.Factory(
                                    application = applicationContext as Application,
                                    uid = user.uid
                                )
                            )
                            ByabshaApp(
                                viewModel = viewModel,
                                googleDisplayName = user.displayName.orEmpty(),
                                triggeredAlarmFromNotification = notificationAlarm,
                                onConsumeNotificationAlarm = { pendingAlarmFromNotification.value = null }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractTriggeredAlarm(intent)
    }

    private fun extractTriggeredAlarm(intent: Intent?) {
        val typeName = intent?.getStringExtra(AlarmScheduler.EXTRA_TRIGGERED_ALARM_TYPE) ?: return
        pendingAlarmFromNotification.value = when (typeName) {
            ActiveAlarmType.OPENING.name -> ActiveAlarmType.OPENING
            ActiveAlarmType.CLOSING.name -> ActiveAlarmType.CLOSING
            else -> null
        }
        intent.removeExtra(AlarmScheduler.EXTRA_TRIGGERED_ALARM_TYPE)
    }
}

@Composable
private fun ByabshaApp(
    viewModel: ByabshaViewModel,
    googleDisplayName: String,
    triggeredAlarmFromNotification: ActiveAlarmType? = null,
    onConsumeNotificationAlarm: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val isRestoring by viewModel.isRestoringAccount.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val adminConfig by viewModel.adminConfig.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsStateWithLifecycle()
    val exchangeRates by viewModel.exchangeRates.collectAsStateWithLifecycle()
    val convertToBase by viewModel.convertToBase.collectAsStateWithLifecycle()
    val selectedRange by viewModel.selectedRange.collectAsStateWithLifecycle()
    val stockItems by viewModel.stockItems.collectAsStateWithLifecycle()
    val salesClosings by viewModel.salesClosings.collectAsStateWithLifecycle()
    val onlineOrders by viewModel.onlineOrders.collectAsStateWithLifecycle()
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val dashboardSummary by viewModel.dashboardSummary.collectAsStateWithLifecycle()
    val analyticsSummary by viewModel.analyticsSummary.collectAsStateWithLifecycle()
    val abiSummaryJson by viewModel.currentAbiSummaryJson.collectAsStateWithLifecycle()
    val abiMessages by viewModel.abiMessages.collectAsStateWithLifecycle()
    val abiIsResponding by viewModel.abiIsResponding.collectAsStateWithLifecycle()
    val abiStreamingText by viewModel.abiStreamingText.collectAsStateWithLifecycle()
    val abiHistory by viewModel.abiHistory.collectAsStateWithLifecycle()
    val bubblePosition by viewModel.bubblePosition.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    var showAdminPanel by remember { mutableStateOf(false) }
    var showCalculator by remember { mutableStateOf(false) }
    var openAddStockFlag by remember { mutableStateOf(false) }
    var openDraftFilterFlag by remember { mutableStateOf(false) }
    var openClosingTabFlag by remember { mutableStateOf(false) }

    // Active Opening / Closing Alarm state
    var activeAlarm by remember { mutableStateOf<ActiveAlarmType?>(null) }
    var lastFiredOpeningKey by remember { mutableStateOf("") }
    var lastFiredClosingKey by remember { mutableStateOf("") }
    var snoozedUntilMs by remember { mutableStateOf(0L) }
    var snoozedAlarmType by remember { mutableStateOf<ActiveAlarmType?>(null) }

    var requestedNotifPermission by remember { mutableStateOf(false) }
    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        AlarmScheduler.scheduleDailyAlarms(context, profile)
    }

    // Request POST_NOTIFICATIONS on Android 13+ when alarms are enabled so background alarms can alert.
    LaunchedEffect(profile.onboardingCompleted, profile.alarmEnabled) {
        if (profile.onboardingCompleted && profile.alarmEnabled && !requestedNotifPermission &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestedNotifPermission = true
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Keep Android AlarmManager background alarms synced whenever schedule or settings change.
    LaunchedEffect(
        profile.onboardingCompleted,
        profile.alarmEnabled,
        profile.dailyOpeningTime,
        profile.dailyClosingTime,
        profile.language,
        profile.businessName
    ) {
        AlarmScheduler.scheduleDailyAlarms(context, profile)
    }

    // If user tapped a background alarm notification, open the in-app modal and ring right away.
    LaunchedEffect(triggeredAlarmFromNotification) {
        val fromNotif = triggeredAlarmFromNotification ?: return@LaunchedEffect
        activeAlarm = fromNotif
        AlarmScheduler.cancelNotification(context, fromNotif)
        AlarmSoundPlayer.startLoop(profile.alarmRingtonePreset, profile.alarmVolume, context = context)
        onConsumeNotificationAlarm()
    }

    DisposableEffect(Unit) {
        onDispose { AlarmSoundPlayer.stop() }
    }

    // Active-app Opening & Closing time alarm scheduler (polls every 5s while foregrounded)
    LaunchedEffect(
        profile.onboardingCompleted,
        profile.alarmEnabled,
        profile.dailyOpeningTime,
        profile.dailyClosingTime,
        profile.alarmRingtonePreset,
        profile.alarmVolume
    ) {
        if (!profile.onboardingCompleted || !profile.alarmEnabled) return@LaunchedEffect
        val hhMmFmt = SimpleDateFormat("HH:mm", Locale.US)
        while (true) {
            val nowMs = System.currentTimeMillis()
            val today = FormatUtils.todayIso()
            val currentHhMm = hhMmFmt.format(Date(nowMs))

            if (activeAlarm == null) {
                val snoozeDue = snoozedAlarmType != null && snoozedUntilMs in 1..nowMs
                if (snoozeDue) {
                    val toRing = snoozedAlarmType
                    snoozedAlarmType = null
                    snoozedUntilMs = 0L
                    activeAlarm = toRing
                    AlarmSoundPlayer.startLoop(
                        preset = profile.alarmRingtonePreset,
                        volume = profile.alarmVolume,
                        context = context
                    )
                } else {
                    val openKey = "${today}_OPEN_${profile.dailyOpeningTime}"
                    val closeKey = "${today}_CLOSE_${profile.dailyClosingTime}"
                    if (currentHhMm == profile.dailyOpeningTime && lastFiredOpeningKey != openKey) {
                        lastFiredOpeningKey = openKey
                        activeAlarm = ActiveAlarmType.OPENING
                        AlarmSoundPlayer.startLoop(
                            preset = profile.alarmRingtonePreset,
                            volume = profile.alarmVolume,
                            context = context
                        )
                    } else if (currentHhMm == profile.dailyClosingTime && lastFiredClosingKey != closeKey) {
                        lastFiredClosingKey = closeKey
                        activeAlarm = ActiveAlarmType.CLOSING
                        AlarmSoundPlayer.startLoop(
                            preset = profile.alarmRingtonePreset,
                            volume = profile.alarmVolume,
                            context = context
                        )
                    }
                }
            }
            delay(5_000L)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = viewModel.exportBackupJsonString()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                    snackbarHostState.showSnackbar("Backup exported successfully")
                } catch (e: Exception) {
                    snackbarHostState.showSnackbar("Export failed: ${e.localizedMessage}")
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    if (!raw.isNullOrBlank()) {
                        viewModel.importBackupJsonString(raw)
                    }
                } catch (e: Exception) {
                    snackbarHostState.showSnackbar("Import failed: ${e.localizedMessage}")
                }
            }
        }
    }

    LaunchedEffect(snackbarMsg) {
        snackbarMsg?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSnackbar()
        }
    }

    if (isRestoring) {
        val s = remember(profile.language) { AppStrings(profile.language) }
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                Text(
                    text = s.restoringAccount,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    if (!profile.onboardingCompleted) {
        OnboardingScreen(
            language = profile.language,
            onLanguageChange = viewModel::setLanguage,
            initialOwnerName = profile.ownerName.ifBlank { googleDisplayName },
            initialCurrencyCode = profile.defaultCurrencyCode,
            onComplete = { type, subtype, name, owner, currencyCode, openingTime, closingTime, loadDemo ->
                viewModel.completeOnboarding(
                    businessType = type,
                    shopSubtype = subtype,
                    businessName = name,
                    ownerName = owner,
                    currencyCode = currencyCode,
                    openingTime = openingTime,
                    closingTime = closingTime,
                    language = profile.language,
                    loadDemoData = loadDemo
                )
            }
        )
        return
    }

    val s = remember(profile.language) { AppStrings(profile.language) }
    val tabLabel: (AppTab) -> String = { tab ->
        when (tab) {
            AppTab.HOME -> s.navHome
            AppTab.STOCK -> s.navStock
            AppTab.SALES -> s.navSales
            AppTab.ANALYTICS -> s.navAnalytics
            AppTab.ABI -> s.navAbi
        }
    }

    if (showAdminPanel) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            modifier = Modifier.safeDrawingPadding()
        ) { inner ->
            Box(modifier = Modifier.padding(inner)) {
                AdminPanelScreen(
                    language = profile.language,
                    adminConfig = adminConfig,
                    onSaveConfig = { viewModel.saveAdminConfig(it) },
                    onBack = { showAdminPanel = false }
                )
            }
        }
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabel(tab)
                                    )
                                },
                                label = { Text(tabLabel(tab), maxLines = 1) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        Spacer(Modifier.weight(0.15f))
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabel(tab)
                                    )
                                },
                                label = { Text(tabLabel(tab)) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                    Spacer(Modifier.width(4.dp))
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (currentTab) {
                        AppTab.HOME -> DashboardScreen(
                            profile = profile,
                            adminConfig = adminConfig,
                            summary = dashboardSummary,
                            syncState = syncState,
                            pendingSyncCount = pendingSyncCount,
                            exchangeRates = exchangeRates,
                            recentSales = salesClosings,
                            recentOrders = onlineOrders,
                            onSelectCurrency = viewModel::updateCurrencyCode,
                            onSaveExchangeRate = viewModel::saveExchangeRate,
                            onManualSync = viewModel::triggerManualSync,
                            onExportBackup = {
                                exportLauncher.launch("byabsha_backup_${FormatUtils.todayIso()}.json")
                            },
                            onImportBackup = {
                                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            onSignOut = {
                                viewModel.clearLocalSessionOnSignOut()
                                signOutGoogle(credentialManager, scope) {}
                            },
                            onToggleLanguage = viewModel::toggleLanguage,
                            onSetLanguage = viewModel::setLanguage,
                            onToggleDarkTheme = viewModel::toggleDarkTheme,
                            onSwitchBusinessType = { viewModel.switchBusinessType(it) },
                            onToggleMockSeed = viewModel::toggleMockSeed,
                            onSeedCurrentProfile = viewModel::seedCurrentProfile,
                            onClearCurrentProfile = viewModel::clearCurrentProfileData,
                            onResetOnboarding = viewModel::resetOnboarding,
                            onOpenStockAdd = {
                                openAddStockFlag = true
                                currentTab = AppTab.STOCK
                            },
                            onOpenClosing = {
                                openClosingTabFlag = true
                                currentTab = AppTab.SALES
                            },
                            onOpenSales = { currentTab = AppTab.SALES },
                            onOpenAnalytics = { currentTab = AppTab.ANALYTICS },
                            onOpenAbi = { currentTab = AppTab.ABI },
                            onOpenDrafts = {
                                openDraftFilterFlag = true
                                currentTab = AppTab.STOCK
                            },
                            onOpenAdminPanel = { showAdminPanel = true },
                            onOpenCalculator = { showCalculator = true },
                            onClearAllDemoData = viewModel::clearAllLedgerData,
                            onUpdateProfileDetails = viewModel::updateBusinessProfileDetails,
                            onUpdateAlarmSettings = viewModel::updateAlarmSettings,
                            onTriggerTestAlarm = { alarmType ->
                                activeAlarm = alarmType
                                AlarmSoundPlayer.startLoop(
                                    preset = profile.alarmRingtonePreset,
                                    volume = profile.alarmVolume,
                                    context = context,
                                    preferMediaStream = true
                                )
                            }
                        )
                        AppTab.STOCK -> StockScreen(
                            profile = profile,
                            adminConfig = adminConfig,
                            items = stockItems,
                            initialFilterDrafts = openDraftFilterFlag,
                            openAddOnLaunch = openAddStockFlag,
                            onConsumeLaunchFlags = {
                                openAddStockFlag = false
                                openDraftFilterFlag = false
                            },
                            onSaveStock = viewModel::saveStock,
                            onDeleteStock = viewModel::deleteStock,
                            onOpenCalculator = { showCalculator = true }
                        )
                        AppTab.SALES -> SalesClosingScreen(
                            profile = profile,
                            selectedRange = selectedRange,
                            summary = analyticsSummary,
                            stockItems = stockItems,
                            salesClosings = salesClosings,
                            onlineOrders = onlineOrders,
                            expenses = expenses,
                            openClosingTabOnLaunch = openClosingTabFlag,
                            onConsumeLaunchFlag = { openClosingTabFlag = false },
                            onSelectRange = viewModel::setTimeRange,
                            onSaveClosing = viewModel::saveClosing,
                            onUpdateSaleClosing = viewModel::updateSaleClosing,
                            onDeleteSaleClosing = viewModel::deleteSaleClosing,
                            onCreateOrder = viewModel::createOnlineOrder,
                            onTransitionOrder = viewModel::transitionOnlineOrder,
                            onDeleteOrder = viewModel::deleteOnlineOrder,
                            onAddExpense = { cat, desc, amt, date -> viewModel.addExpense(cat, desc, amt, date) },
                            onDeleteExpense = viewModel::deleteExpense,
                            onOpenCalculator = { showCalculator = true }
                        )
                        AppTab.ANALYTICS -> AnalyticsScreen(
                            profile = profile,
                            adminConfig = adminConfig,
                            selectedRange = selectedRange,
                            summary = analyticsSummary,
                            convertToBase = convertToBase,
                            onSelectRange = viewModel::setTimeRange,
                            onSelectReportingCurrency = viewModel::setReportingCurrency,
                            onToggleConvertToBase = viewModel::setConvertToBase,
                            onOpenAbi = { currentTab = AppTab.ABI }
                        )
                        AppTab.ABI -> AbiAdvisorScreen(
                            profile = profile,
                            adminConfig = adminConfig,
                            summary = analyticsSummary,
                            stockItems = stockItems,
                            summaryJson = abiSummaryJson,
                            messages = abiMessages,
                            isResponding = abiIsResponding,
                            streamingText = abiStreamingText,
                            savedHistory = abiHistory,
                            onSendMessage = viewModel::sendAbiChatMessage,
                            onClearChat = viewModel::clearAbiChat
                        )
                    }
                }
            }
        }

        // Persistent draggable "Mustafa" / "ABI" floating chat bubble across non-ABI screens
        if (adminConfig.enableAbi && currentTab != AppTab.ABI) {
            FloatingMustafaBubble(
                xFraction = bubblePosition.first,
                yFraction = bubblePosition.second,
                onPositionSaved = viewModel::saveBubblePosition,
                onClick = { currentTab = AppTab.ABI }
            )
        }
    }

    if (showCalculator) {
        BusinessCalculatorSheet(
            language = profile.language,
            currencyCode = profile.defaultCurrencyCode,
            onDismiss = { showCalculator = false }
        )
    }

    val ringing = activeAlarm
    if (ringing != null) {
        val scheduled = if (ringing == ActiveAlarmType.OPENING) profile.dailyOpeningTime else profile.dailyClosingTime
        val label = if (ringing == ActiveAlarmType.OPENING) s.alarmOpeningHeadline else s.alarmClosingHeadline
        AlarmModalDialog(
            alarmType = ringing,
            scheduledTime = scheduled,
            language = profile.language,
            onSnooze = {
                AlarmSoundPlayer.stop()
                AlarmScheduler.cancelNotification(context, ringing)
                snoozedAlarmType = ringing
                snoozedUntilMs = System.currentTimeMillis() + 5 * 60_000L
                activeAlarm = null
            },
            onDismiss = {
                AlarmSoundPlayer.stop()
                AlarmScheduler.cancelNotification(context, ringing)
                activeAlarm = null
            },
            onOpenClosing = {
                AlarmSoundPlayer.stop()
                AlarmScheduler.cancelNotification(context, ringing)
                activeAlarm = null
                openClosingTabFlag = true
                currentTab = AppTab.SALES
            },
            onSetNativeAlarm = {
                val openedClock = AlarmSoundPlayer.launchNativeAlarmOrCopy(context, scheduled, label)
                if (!openedClock) {
                    scope.launch { snackbarHostState.showSnackbar("Copied reminder to clipboard") }
                }
            },
            onCopyReminder = {
                AlarmSoundPlayer.copyReminderToClipboard(
                    context,
                    "${profile.businessName}: $label (${FormatUtils.formatTime12h(scheduled)})"
                )
                scope.launch { snackbarHostState.showSnackbar("Reminder copied") }
            }
        )
    }
}

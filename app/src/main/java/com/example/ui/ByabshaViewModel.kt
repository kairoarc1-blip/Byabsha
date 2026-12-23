package com.example.ui

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AbiAiRepository
import com.example.data.AbiAttachment
import com.example.data.AbiChatMessage
import com.example.data.AbiInsightEntity
import com.example.data.AbiLoadedAttachment
import com.example.data.AdminConfig
import com.example.data.AlarmRingtonePreset
import com.example.data.AlarmScheduler
import com.example.data.AnalyticsSummary
import com.example.data.AppLanguage
import com.example.data.FormatUtils
import com.example.data.MAX_ABI_ATTACHMENT_BYTES
import com.example.data.BusinessProfile
import com.example.data.BusinessType
import com.example.data.ByabshaDatabase
import com.example.data.ByabshaRepository
import com.example.data.CloudSyncRepository
import com.example.data.ExpenseCategory
import com.example.data.ExpenseEntity
import com.example.data.IsoCurrencyCatalog
import com.example.data.OnlineOrderEntity
import com.example.data.OrderStatus
import com.example.data.PreferencesStore
import com.example.data.SaleClosingEntity
import com.example.data.ShopSubtype
import com.example.data.SizeUnit
import com.example.data.StockItemEntity
import com.example.data.SyncState
import com.example.data.TimeRange
import com.example.data.UnitType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "ByabshaViewModel"

sealed interface AbiUiState {
    data object Idle : AbiUiState
    data object Loading : AbiUiState
    data class Streaming(val text: String, val summaryJson: String) : AbiUiState
    data class Success(val text: String, val summaryJson: String) : AbiUiState
    data class Error(val message: String) : AbiUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class ByabshaViewModel(
    application: Application,
    val uid: String
) : AndroidViewModel(application) {
    private val db = ByabshaDatabase.getInstance(application)
    private val prefs = PreferencesStore(application)
    private val repository = ByabshaRepository(db.dao(), prefs)
    private val cloudSync = CloudSyncRepository(application)
    private val abiAi = AbiAiRepository()

    private val connectivityManager =
        application.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val _isOnline = MutableStateFlow(checkCurrentlyOnline())
    private val _isSyncing = MutableStateFlow(false)
    private val _lastSyncError = MutableStateFlow<String?>(null)
    private val _isRestoringAccount = MutableStateFlow(true)
    val isRestoringAccount: StateFlow<Boolean> = _isRestoringAccount.asStateFlow()

    val profile: StateFlow<BusinessProfile> = prefs.profileFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, BusinessProfile(uid = uid))

    val bubblePosition: StateFlow<Pair<Float, Float>> = prefs.bubblePositionFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, 1.0f to 0.72f)

    val exchangeRates: StateFlow<Map<String, Double>> = prefs.exchangeRatesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val adminConfig: StateFlow<AdminConfig> = prefs.adminConfigFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AdminConfig())

    val pendingSyncCount: StateFlow<Int> = repository.observePendingSyncCount(uid)
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val syncState: StateFlow<SyncState> = combine(
        _isSyncing,
        _isOnline,
        pendingSyncCount,
        _lastSyncError
    ) { syncing, online, pending, err ->
        when {
            syncing -> SyncState.Syncing
            !online -> SyncState.Offline(pending)
            err != null && pending > 0 -> SyncState.Error(err, pending)
            pending > 0 -> SyncState.Pending(pending)
            else -> SyncState.Synced
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SyncState.Synced)

    private val _selectedRange = MutableStateFlow(TimeRange.MONTHLY)
    val selectedRange: StateFlow<TimeRange> = _selectedRange.asStateFlow()

    private val _selectedReportingCurrency = MutableStateFlow<String?>(null)
    val selectedReportingCurrency: StateFlow<String?> = _selectedReportingCurrency.asStateFlow()

    private val _convertToBase = MutableStateFlow(false)
    val convertToBase: StateFlow<Boolean> = _convertToBase.asStateFlow()

    private val _abiState = MutableStateFlow<AbiUiState>(AbiUiState.Idle)
    val abiState: StateFlow<AbiUiState> = _abiState.asStateFlow()

    private val _abiMessages = MutableStateFlow<List<AbiChatMessage>>(emptyList())
    val abiMessages: StateFlow<List<AbiChatMessage>> = _abiMessages.asStateFlow()

    private val _abiIsResponding = MutableStateFlow(false)
    val abiIsResponding: StateFlow<Boolean> = _abiIsResponding.asStateFlow()

    private val _abiStreamingText = MutableStateFlow("")
    val abiStreamingText: StateFlow<String> = _abiStreamingText.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val stockItems: StateFlow<List<StockItemEntity>> = profile
        .flatMapLatest { repository.observeStock(it.businessType) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val salesClosings: StateFlow<List<SaleClosingEntity>> = profile
        .flatMapLatest { repository.observeSalesClosings(it.businessType) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val onlineOrders: StateFlow<List<OnlineOrderEntity>> = repository.observeOnlineOrders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val expenses: StateFlow<List<ExpenseEntity>> = profile
        .flatMapLatest { repository.observeExpenses(it.businessType) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val abiHistory: StateFlow<List<AbiInsightEntity>> = profile
        .flatMapLatest { repository.observeAbiInsights(it.businessType) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dashboardSummary: StateFlow<AnalyticsSummary> = combine(
        profile,
        exchangeRates,
        convertToBase,
        stockItems,
        salesClosings,
        onlineOrders,
        expenses
    ) { args ->
        val prof = args[0] as BusinessProfile
        @Suppress("UNCHECKED_CAST")
        val rates = args[1] as Map<String, Double>
        val convert = args[2] as Boolean
        @Suppress("UNCHECKED_CAST")
        val stock = args[3] as List<StockItemEntity>
        @Suppress("UNCHECKED_CAST")
        val sales = args[4] as List<SaleClosingEntity>
        @Suppress("UNCHECKED_CAST")
        val orders = args[5] as List<OnlineOrderEntity>
        @Suppress("UNCHECKED_CAST")
        val exps = args[6] as List<ExpenseEntity>
        repository.computeAnalytics(
            type = prof.businessType,
            range = TimeRange.MONTHLY,
            baseCurrencyCode = prof.defaultCurrencyCode,
            selectedReportingCurrency = prof.defaultCurrencyCode,
            convertToBase = convert,
            exchangeRates = rates,
            stock = stock,
            sales = sales,
            orders = orders,
            expenses = exps
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AnalyticsSummary(TimeRange.MONTHLY))

    val analyticsSummary: StateFlow<AnalyticsSummary> = combine(
        profile,
        selectedRange,
        selectedReportingCurrency,
        convertToBase,
        exchangeRates,
        stockItems,
        salesClosings,
        onlineOrders,
        expenses
    ) { args ->
        val prof = args[0] as BusinessProfile
        val range = args[1] as TimeRange
        val selCur = args[2] as String?
        val convert = args[3] as Boolean
        @Suppress("UNCHECKED_CAST")
        val rates = args[4] as Map<String, Double>
        @Suppress("UNCHECKED_CAST")
        val stock = args[5] as List<StockItemEntity>
        @Suppress("UNCHECKED_CAST")
        val sales = args[6] as List<SaleClosingEntity>
        @Suppress("UNCHECKED_CAST")
        val orders = args[7] as List<OnlineOrderEntity>
        @Suppress("UNCHECKED_CAST")
        val exps = args[8] as List<ExpenseEntity>
        repository.computeAnalytics(
            type = prof.businessType,
            range = range,
            baseCurrencyCode = prof.defaultCurrencyCode,
            selectedReportingCurrency = selCur ?: prof.defaultCurrencyCode,
            convertToBase = convert,
            exchangeRates = rates,
            stock = stock,
            sales = sales,
            orders = orders,
            expenses = exps
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AnalyticsSummary(TimeRange.MONTHLY))

    val currentAbiSummaryJson: StateFlow<String> = combine(
        profile,
        adminConfig,
        stockItems,
        salesClosings,
        onlineOrders,
        expenses,
        analyticsSummary
    ) { args ->
        val prof = args[0] as BusinessProfile
        val cfg = args[1] as AdminConfig
        @Suppress("UNCHECKED_CAST")
        val stock = args[2] as List<StockItemEntity>
        @Suppress("UNCHECKED_CAST")
        val sales = args[3] as List<SaleClosingEntity>
        @Suppress("UNCHECKED_CAST")
        val orders = args[4] as List<OnlineOrderEntity>
        @Suppress("UNCHECKED_CAST")
        val exps = args[5] as List<ExpenseEntity>
        val summary = args[6] as AnalyticsSummary
        repository.buildAbiSummaryJson(prof, cfg, stock, sales, orders, exps, summary)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "{}")

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _isOnline.value = true
            _lastSyncError.value = null
            triggerAutoSync()
        }

        override fun onLost(network: Network) {
            _isOnline.value = checkCurrentlyOnline()
        }
    }

    init {
        registerNetworkCallback()
        restoreAccountOnStart()
    }

    private fun registerNetworkCallback() {
        try {
            val req = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            connectivityManager?.registerNetworkCallback(req, networkCallback)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to register network callback: ${e.message}")
        }
    }

    override fun onCleared() {
        super.onCleared()
        try {
            connectivityManager?.unregisterNetworkCallback(networkCallback)
        } catch (_: Exception) {
        }
    }

    private fun checkCurrentlyOnline(): Boolean {
        val cm = connectivityManager ?: return true
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun restoreAccountOnStart() {
        viewModelScope.launch {
            _isRestoringAccount.value = true
            val localProfile = prefs.profileFlow.first()
            // If this same UID already completed onboarding locally, keep offline-first instant launch
            // and flush any pending queue in background.
            if (localProfile.uid == uid && localProfile.onboardingCompleted) {
                _isRestoringAccount.value = false
                if (_isOnline.value) triggerAutoSync()
                return@launch
            }

            // Otherwise check cloud backup for this Google UID (new device or reinstall!)
            if (_isOnline.value) {
                val remoteProfileResult = cloudSync.fetchProfile(uid)
                val remoteProfile = remoteProfileResult.getOrNull()
                if (remoteProfile != null) {
                    val backupResult = cloudSync.pullFullBackup(uid)
                    val snapshot = backupResult.getOrNull()
                    if (snapshot != null) {
                        repository.restoreFromCloud(uid, snapshot)
                        showMsg(
                            if (remoteProfile.language == AppLanguage.BN) "ক্লাউড ব্যাকআপ রিস্টোর হয়েছে"
                            else "Cloud backup restored"
                        )
                    } else {
                        prefs.saveProfile(remoteProfile.copy(uid = uid, onboardingCompleted = true))
                    }
                } else {
                    // New Google account -> proceed cleanly to Step 2 Business Type Selection
                    prefs.saveProfile(
                        BusinessProfile(
                            onboardingCompleted = false,
                            uid = uid,
                            language = localProfile.language,
                            darkTheme = localProfile.darkTheme,
                            defaultCurrencyCode = localProfile.defaultCurrencyCode.ifBlank { "BDT" }
                        )
                    )
                }
            } else {
                // Offline on new session -> keep local if same uid, else prompt onboarding
                if (localProfile.uid != uid) {
                    prefs.saveProfile(
                        BusinessProfile(
                            onboardingCompleted = false,
                            uid = uid,
                            language = localProfile.language,
                            darkTheme = localProfile.darkTheme
                        )
                    )
                }
            }
            _isRestoringAccount.value = false
        }
    }

    fun triggerManualSync() {
        viewModelScope.launch {
            if (!checkCurrentlyOnline()) {
                _isOnline.value = false
                showMsg(if (profile.value.language == AppLanguage.BN) "অফলাইন — ইন্টারনেট ফিরলে সিঙ্ক হবে" else "Offline — changes will sync automatically when connected")
                return@launch
            }
            _isOnline.value = true
            _isSyncing.value = true
            _lastSyncError.value = null
            try {
                when (val result = repository.syncPendingQueue(uid, cloudSync)) {
                    is SyncState.Synced -> showMsg(if (profile.value.language == AppLanguage.BN) "সব ডাটা ক্লাউডে সিঙ্ক হয়েছে" else "All changes synced to cloud")
                    is SyncState.Error -> {
                        _lastSyncError.value = result.message
                        showMsg("Sync paused (${result.pendingCount} pending): ${result.message}")
                    }
                    else -> Unit
                }
            } finally {
                _isSyncing.value = false
            }
        }
    }

    private fun triggerAutoSync() {
        if (_isSyncing.value || !checkCurrentlyOnline()) return
        viewModelScope.launch {
            _isSyncing.value = true
            try {
                val res = repository.syncPendingQueue(uid, cloudSync)
                if (res is SyncState.Error) {
                    _lastSyncError.value = res.message
                } else {
                    _lastSyncError.value = null
                }
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    private fun showMsg(msg: String) {
        _snackbarMessage.value = msg
    }

    fun setTimeRange(range: TimeRange) {
        _selectedRange.value = range
    }

    fun setReportingCurrency(code: String?) {
        _selectedReportingCurrency.value = code?.let { IsoCurrencyCatalog.find(it).code }
        _convertToBase.value = false
    }

    fun setConvertToBase(enabled: Boolean) {
        _convertToBase.value = enabled
    }

    fun saveExchangeRate(currencyCode: String, rateToBase: Double) {
        val code = IsoCurrencyCatalog.find(currencyCode).code
        if (code == profile.value.defaultCurrencyCode) return
        viewModelScope.launch {
            val next = exchangeRates.value.toMutableMap()
            if (rateToBase <= 0.0) next.remove(code) else next[code] = rateToBase
            prefs.saveExchangeRates(next)
            repository.enqueueExchangeRateSync(uid, code, rateToBase)
            triggerAutoSync()
            showMsg("Rate saved: 1 $code = $rateToBase ${profile.value.defaultCurrencyCode}")
        }
    }

    suspend fun exportBackupJsonString(): String =
        repository.exportBackupJson(profile.value.copy(uid = uid), exchangeRates.value)

    fun importBackupJsonString(raw: String) {
        viewModelScope.launch {
            val res = repository.importBackupJson(raw, uid)
            if (res.isSuccess) {
                val count = res.getOrDefault(0)
                triggerAutoSync()
                showMsg(
                    if (profile.value.language == AppLanguage.BN) "$count টি এন্ট্রি ইম্পোর্ট হয়েছে"
                    else "Imported $count record(s) from backup"
                )
            } else {
                showMsg("Import failed: ${res.exceptionOrNull()?.localizedMessage ?: "Invalid JSON"}")
            }
        }
    }

    fun clearLocalSessionOnSignOut() {
        AlarmScheduler.cancelAll(getApplication())
        viewModelScope.launch {
            repository.clearAllLocalUserData(uid)
        }
    }

    fun completeOnboarding(
        businessType: BusinessType,
        shopSubtype: ShopSubtype?,
        businessName: String,
        ownerName: String,
        currencyCode: String,
        openingTime: String,
        closingTime: String,
        language: AppLanguage,
        loadDemoData: Boolean
    ) {
        viewModelScope.launch {
            val safeCode = IsoCurrencyCatalog.find(currencyCode).code
            val normalizedOpen = FormatUtils.normalizeClosingTime(openingTime) ?: "09:00"
            val normalizedClose = FormatUtils.normalizeClosingTime(closingTime) ?: "21:00"
            val newProfile = BusinessProfile(
                onboardingCompleted = true,
                uid = uid,
                businessType = businessType,
                shopSubtype = if (businessType == BusinessType.SHOP) shopSubtype else null,
                businessName = businessName.trim().ifBlank { businessType.labelEn },
                ownerName = ownerName.trim().ifBlank { "Owner" },
                defaultCurrencyCode = safeCode,
                dailyOpeningTime = normalizedOpen,
                dailyClosingTime = normalizedClose,
                alarmEnabled = profile.value.alarmEnabled,
                alarmRingtonePreset = profile.value.alarmRingtonePreset,
                alarmVolume = profile.value.alarmVolume,
                language = language,
                darkTheme = profile.value.darkTheme,
                mockSeedEnabled = loadDemoData
            )
            prefs.saveProfile(newProfile)
            repository.enqueueProfileSync(newProfile)
            if (loadDemoData) {
                repository.seedAllProfiles(uid, safeCode)
            }
            triggerAutoSync()
        }
    }

    fun updateCurrencyCode(currencyCode: String) {
        val code = IsoCurrencyCatalog.find(currencyCode).code
        viewModelScope.launch {
            prefs.updateCurrencyCode(code)
            val updated = profile.value.copy(uid = uid, defaultCurrencyCode = code)
            repository.enqueueProfileSync(updated)
            triggerAutoSync()
        }
    }

    fun saveBubblePosition(xFraction: Float, yFraction: Float) {
        viewModelScope.launch {
            prefs.saveBubblePosition(xFraction, yFraction)
        }
    }

    fun updateAlarmSettings(enabled: Boolean, preset: AlarmRingtonePreset, volume: Float) {
        viewModelScope.launch {
            prefs.updateAlarmSettings(enabled, preset, volume)
        }
    }

    fun updateBusinessProfileDetails(
        businessName: String,
        ownerName: String,
        dailyOpeningTime: String,
        dailyClosingTime: String,
        currencyCode: String,
        businessType: BusinessType,
        shopSubtype: ShopSubtype?
    ) {
        viewModelScope.launch {
            val previousType = profile.value.businessType
            val normalizedOpen = FormatUtils.normalizeClosingTime(dailyOpeningTime)
                ?: profile.value.dailyOpeningTime.ifBlank { "09:00" }
            val normalizedClose = FormatUtils.normalizeClosingTime(dailyClosingTime)
                ?: profile.value.dailyClosingTime.ifBlank { "21:00" }
            val safeCurrency = IsoCurrencyCatalog.find(currencyCode).code
            val updated = profile.value.copy(
                uid = uid,
                businessName = businessName.trim().ifBlank { businessType.labelEn },
                ownerName = ownerName.trim().ifBlank { profile.value.ownerName.ifBlank { "Owner" } },
                dailyOpeningTime = normalizedOpen,
                dailyClosingTime = normalizedClose,
                defaultCurrencyCode = safeCurrency,
                businessType = businessType,
                shopSubtype = if (businessType == BusinessType.SHOP) (shopSubtype ?: profile.value.shopSubtype ?: ShopSubtype.RETAIL_STORE) else null
            )
            prefs.saveProfile(updated)
            repository.enqueueProfileSync(updated)
            if (updated.businessType != previousType) {
                _abiState.value = AbiUiState.Idle
            }
            triggerAutoSync()
            val open12 = FormatUtils.formatTime12h(normalizedOpen)
            val close12 = FormatUtils.formatTime12h(normalizedClose)
            showMsg(
                if (updated.language == AppLanguage.BN) "ব্যবসার তথ্য ও সময়সূচি ($open12 – $close12) সংরক্ষিত হয়েছে"
                else "Profile & schedule ($open12 – $close12) updated"
            )
        }
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (profile.value.language == AppLanguage.BN) AppLanguage.EN else AppLanguage.BN
            prefs.updateLanguage(next)
            if (profile.value.onboardingCompleted) {
                repository.enqueueProfileSync(profile.value.copy(uid = uid, language = next))
                triggerAutoSync()
            }
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { prefs.updateLanguage(language) }
    }

    fun toggleDarkTheme() {
        viewModelScope.launch { prefs.updateDarkTheme(!profile.value.darkTheme) }
    }

    fun switchBusinessType(type: BusinessType, subtype: ShopSubtype? = null) {
        viewModelScope.launch {
            prefs.updateBusinessType(type, subtype)
            val updated = profile.value.copy(
                uid = uid,
                businessType = type,
                shopSubtype = if (type == BusinessType.SHOP) (subtype ?: profile.value.shopSubtype) else null
            )
            repository.enqueueProfileSync(updated)
            _abiState.value = AbiUiState.Idle
            if (profile.value.mockSeedEnabled) {
                repository.seedProfileIfNeeded(uid, type, profile.value.defaultCurrencyCode, force = false)
            }
            triggerAutoSync()
        }
    }

    fun toggleMockSeed(enabled: Boolean) {
        viewModelScope.launch {
            prefs.updateMockSeedEnabled(enabled)
            if (enabled) {
                repository.seedAllProfiles(uid, profile.value.defaultCurrencyCode)
                showMsg(if (profile.value.language == AppLanguage.BN) "৩টি প্রোফাইলের ডেমো ডাটা লোড হয়েছে" else "Sample data loaded for all 3 profiles")
            } else {
                BusinessType.entries.forEach { repository.clearProfileData(uid, it) }
                showMsg(if (profile.value.language == AppLanguage.BN) "ডেমো ডাটা পরিষ্কার করা হয়েছে" else "Ledger data cleared")
            }
            triggerAutoSync()
        }
    }

    fun seedCurrentProfile() {
        viewModelScope.launch {
            repository.seedProfileIfNeeded(uid, profile.value.businessType, profile.value.defaultCurrencyCode, force = true)
            prefs.updateMockSeedEnabled(true)
            triggerAutoSync()
            showMsg(if (profile.value.language == AppLanguage.BN) "নমুনা ডাটা যোগ হয়েছে" else "Seed data added for current profile")
        }
    }

    fun clearCurrentProfileData() {
        viewModelScope.launch {
            repository.clearProfileData(uid, profile.value.businessType)
            triggerAutoSync()
            showMsg(if (profile.value.language == AppLanguage.BN) "বর্তমান প্রোফাইলের ডাটা মুছে ফেলা হয়েছে" else "Current profile data cleared")
        }
    }

    fun clearAllLedgerData() {
        viewModelScope.launch {
            prefs.updateMockSeedEnabled(false)
            BusinessType.entries.forEach { repository.clearProfileData(uid, it) }
            triggerAutoSync()
            showMsg(
                if (profile.value.language == AppLanguage.BN) "সব ডাটা মুছে ০ করা হয়েছে — এখন নতুন করে শুরু করুন"
                else "All ledger data cleared to zero"
            )
        }
    }

    fun resetOnboarding() {
        viewModelScope.launch {
            prefs.saveProfile(profile.value.copy(uid = uid, onboardingCompleted = false))
        }
    }

    fun saveStock(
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
        currencyCodeOverride: String? = null
    ) {
        viewModelScope.launch {
            repository.saveStock(
                profile = profile.value.copy(uid = uid),
                existingId = existingId,
                productName = productName,
                selectedUnit = unitType,
                enteredQty = qty,
                unitSize = unitSize,
                sizeUnit = sizeUnit,
                pcsPerCarton = pcsPerCarton,
                buyPrice = buyPrice,
                sellPrice = sellPrice,
                date = date,
                forceDraft = forceDraft,
                notes = notes,
                currencyCodeOverride = currencyCodeOverride
            )
            triggerAutoSync()
            showMsg(if (profile.value.language == AppLanguage.BN) "স্টক সংরক্ষিত হয়েছে" else "Stock saved")
        }
    }

    fun deleteStock(item: StockItemEntity) {
        viewModelScope.launch {
            repository.deleteStock(uid, item)
            triggerAutoSync()
        }
    }

    fun saveClosing(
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
    ) {
        viewModelScope.launch {
            repository.recordClosing(
                profile = profile.value.copy(uid = uid),
                stockItem = stockItem,
                productName = productName,
                unitType = unitType,
                dispatchedQty = dispatchedQty,
                returnedQty = returnedQty,
                openingQty = openingQty,
                closingQty = closingQty,
                effectiveBuyPrice = buyPrice,
                effectiveSellPrice = sellPrice,
                date = date,
                notes = notes
            )
            triggerAutoSync()
            showMsg(if (profile.value.language == AppLanguage.BN) "ক্লোজিং সম্পন্ন হয়েছে" else "Closing recorded")
        }
    }

    fun updateSaleClosing(entry: SaleClosingEntity) {
        viewModelScope.launch {
            repository.updateSaleClosing(uid, entry)
            triggerAutoSync()
            showMsg(if (profile.value.language == AppLanguage.BN) "বিক্রি এন্ট্রি আপডেট হয়েছে" else "Sale entry updated")
        }
    }

    fun deleteSaleClosing(entry: SaleClosingEntity) {
        viewModelScope.launch {
            repository.deleteSaleClosing(uid, entry)
            triggerAutoSync()
        }
    }

    fun createOnlineOrder(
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
    ) {
        viewModelScope.launch {
            repository.createOnlineOrder(
                profile = profile.value.copy(uid = uid),
                stockItem = stockItem,
                customerName = customerName,
                productName = productName,
                qty = qty,
                sellPrice = sellPrice,
                buyPrice = buyPrice,
                deliveryCharge = deliveryCharge,
                status = status,
                date = date,
                notes = notes
            )
            triggerAutoSync()
            showMsg(if (profile.value.language == AppLanguage.BN) "অর্ডার তৈরি হয়েছে" else "Order created")
        }
    }

    fun transitionOnlineOrder(order: OnlineOrderEntity, newStatus: OrderStatus) {
        viewModelScope.launch {
            repository.transitionOnlineOrder(uid, order, newStatus, stockItems.value)
            triggerAutoSync()
            val msg = when (newStatus) {
                OrderStatus.DELIVERED -> if (profile.value.language == AppLanguage.BN) "ডেলিভার্ড — বিক্রি ও COGS-এ যোগ হয়েছে" else "Delivered — counted in Sales & COGS"
                OrderStatus.RETURNED_GOOD -> if (profile.value.language == AppLanguage.BN) "ভালো রিটার্ন — স্টকে ফেরত যোগ হয়েছে" else "Good return — restocked"
                OrderStatus.RETURNED_DAMAGED -> if (profile.value.language == AppLanguage.BN) "ড্যামেজ রিটার্ন — লস হিসেবে খরচে যোগ হয়েছে" else "Damaged return — loss logged in Expenses"
                else -> "Status updated"
            }
            showMsg(msg)
        }
    }

    fun deleteOnlineOrder(order: OnlineOrderEntity) {
        viewModelScope.launch {
            repository.deleteOnlineOrder(uid, order)
            triggerAutoSync()
        }
    }

    fun addExpense(category: ExpenseCategory, description: String, amount: Double, date: String, currencyCodeOverride: String? = null) {
        viewModelScope.launch {
            repository.addExpense(profile.value.copy(uid = uid), category, description, amount, date, currencyCodeOverride)
            triggerAutoSync()
            showMsg(if (profile.value.language == AppLanguage.BN) "খরচ সংরক্ষিত হয়েছে" else "Expense added")
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.deleteExpense(uid, expense)
            triggerAutoSync()
        }
    }

    fun saveAdminConfig(config: AdminConfig) {
        viewModelScope.launch {
            prefs.saveAdminConfig(config)
            showMsg(if (profile.value.language == AppLanguage.BN) "অ্যাডমিন কনফিগারেশন সংরক্ষিত হয়েছে" else "Admin configuration saved")
        }
    }

    fun sendAbiChatMessage(questionText: String, attachments: List<AbiAttachment>) {
        if (_abiIsResponding.value) return
        val currentProfile = profile.value
        val cfg = adminConfig.value
        if (!cfg.enableAbi) {
            _abiState.value = AbiUiState.Error("ABI is currently disabled by Admin settings.")
            return
        }
        val cleanText = questionText.trim()
        if (cleanText.isEmpty() && attachments.isEmpty()) return

        val summaryJson = currentAbiSummaryJson.value
        val historySnapshot = _abiMessages.value
        val userMsg = AbiChatMessage(
            isUser = true,
            text = cleanText.ifEmpty {
                if (currentProfile.language == AppLanguage.BN) "সংযুক্ত ছবি/ফাইলটি বিশ্লেষণ করুন।"
                else "Please analyze the attached file/image."
            },
            attachments = attachments
        )
        _abiMessages.value = historySnapshot + userMsg
        _abiIsResponding.value = true
        _abiStreamingText.value = ""
        _abiState.value = AbiUiState.Loading

        viewModelScope.launch {
            try {
                // Load attached media/documents safely on IO thread with 20 MB cap
                val loadedAttachments = withContext(Dispatchers.IO) {
                    var totalBytes = 0L
                    attachments.map { att ->
                        val uri = Uri.parse(att.uriString)
                        val bytes = getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                            val buffer = java.io.ByteArrayOutputStream()
                            val chunk = ByteArray(8192)
                            var read: Int
                            while (input.read(chunk).also { read = it } != -1) {
                                totalBytes += read
                                if (totalBytes > MAX_ABI_ATTACHMENT_BYTES) {
                                    throw IllegalArgumentException(
                                        if (currentProfile.language == AppLanguage.BN) "সংযুক্ত ফাইলের মোট সাইজ ২০MB-এর বেশি হতে পারবে না।"
                                        else "Total attachment size exceeds 20 MB limit."
                                    )
                                }
                                buffer.write(chunk, 0, read)
                            }
                            buffer.toByteArray()
                        } ?: throw IllegalStateException("Could not read ${att.displayName}")
                        AbiLoadedAttachment(meta = att, bytes = bytes)
                    }
                }

                var finalText = ""
                abiAi.streamChatMessage(
                    history = historySnapshot,
                    userMessage = cleanText,
                    attachments = loadedAttachments,
                    summaryJson = summaryJson,
                    adminConfig = cfg,
                    language = currentProfile.language
                ).collect { partial ->
                    finalText = partial
                    _abiStreamingText.value = partial
                    _abiState.value = AbiUiState.Streaming(partial, summaryJson)
                }

                if (finalText.isNotBlank()) {
                    _abiMessages.value = _abiMessages.value + AbiChatMessage(
                        isUser = false,
                        text = finalText
                    )
                    _abiState.value = AbiUiState.Success(finalText, summaryJson)
                    repository.saveAbiInsight(
                        currentProfile.businessType,
                        cleanText.take(48).ifBlank { attachments.firstOrNull()?.displayName ?: "Attachment" },
                        summaryJson,
                        finalText
                    )
                } else {
                    val emptyMsg = if (currentProfile.language == AppLanguage.BN)
                        "ABI থেকে খালি উত্তর এসেছে। আবার চেষ্টা করুন।"
                    else "ABI returned an empty response. Please try again."
                    _abiMessages.value = _abiMessages.value + AbiChatMessage(isUser = false, text = emptyMsg, isError = true)
                    _abiState.value = AbiUiState.Error(emptyMsg)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "ABI request timed out", e)
                val msg = if (currentProfile.language == AppLanguage.BN)
                    "সময় শেষ হয়ে গেছে। ইন্টারনেট সংযোগ পরীক্ষা করে আবার চেষ্টা করুন।"
                else "ABI timed out. Check your internet connection and retry."
                _abiMessages.value = _abiMessages.value + AbiChatMessage(isUser = false, text = msg, isError = true)
                _abiState.value = AbiUiState.Error(msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "ABI chat failed", e)
                val msg = e.localizedMessage ?: if (currentProfile.language == AppLanguage.BN)
                    "এই মুহূর্তে ABI-এর সাথে সংযোগ হচ্ছে না।"
                else "Unable to reach ABI right now. Please check connectivity."
                _abiMessages.value = _abiMessages.value + AbiChatMessage(isUser = false, text = msg, isError = true)
                _abiState.value = AbiUiState.Error(msg)
            } finally {
                _abiIsResponding.value = false
                _abiStreamingText.value = ""
            }
        }
    }

    fun clearAbiChat() {
        _abiMessages.value = emptyList()
        _abiStreamingText.value = ""
        _abiIsResponding.value = false
        _abiState.value = AbiUiState.Idle
    }

    fun resetAbiState() {
        _abiState.value = AbiUiState.Idle
    }

    class Factory(
        private val application: Application,
        private val uid: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ByabshaViewModel(application, uid) as T
        }
    }
}

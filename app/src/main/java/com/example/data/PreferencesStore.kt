package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.byabshaDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "byabsha_prefs"
)

class PreferencesStore(private val context: Context) {
    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val USER_UID = stringPreferencesKey("user_uid")
        val BUSINESS_TYPE = stringPreferencesKey("business_type")
        val SHOP_SUBTYPE = stringPreferencesKey("shop_subtype")
        val BUSINESS_NAME = stringPreferencesKey("business_name")
        val OWNER_NAME = stringPreferencesKey("owner_name")
        val DEFAULT_CURRENCY_CODE = stringPreferencesKey("default_currency")
        val DAILY_OPENING_TIME = stringPreferencesKey("daily_opening_time")
        val DAILY_CLOSING_TIME = stringPreferencesKey("daily_closing_time")
        val ALARM_ENABLED = booleanPreferencesKey("alarm_enabled")
        val ALARM_RINGTONE_PRESET = stringPreferencesKey("alarm_ringtone_preset")
        val ALARM_VOLUME = floatPreferencesKey("alarm_volume")
        val BUBBLE_X_FRACTION = floatPreferencesKey("mustafa_bubble_x")
        val BUBBLE_Y_FRACTION = floatPreferencesKey("mustafa_bubble_y")
        val LANGUAGE = stringPreferencesKey("language")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val MOCK_SEED_ENABLED = booleanPreferencesKey("mock_seed_enabled")
        val EXCHANGE_RATES_JSON = stringPreferencesKey("exchange_rates_json")

        // Hidden Admin Config
        val ADMIN_EMAIL = stringPreferencesKey("admin_email")
        val ADMIN_ENABLE_ABI = booleanPreferencesKey("admin_enable_abi")
        val ADMIN_ENABLE_ANALYTICS = booleanPreferencesKey("admin_enable_analytics")
        val ADMIN_ENABLE_CLOSING_REMINDER = booleanPreferencesKey("admin_enable_closing_reminder")
        val ADMIN_ENABLE_MOCK_SEED = booleanPreferencesKey("admin_enable_mock_seed")
        val ADMIN_DEFAULT_DEALER_UNIT = stringPreferencesKey("admin_default_dealer_unit")
        val ADMIN_DEFAULT_SHOP_UNIT = stringPreferencesKey("admin_default_shop_unit")
        val ADMIN_DEFAULT_ONLINE_UNIT = stringPreferencesKey("admin_default_online_unit")
        val ADMIN_NOTICE_TEXT = stringPreferencesKey("admin_notice_text")
        val ADMIN_RICH_DAD_WEIGHT = intPreferencesKey("admin_rich_dad_weight")
        val ADMIN_PSYCH_MONEY_WEIGHT = intPreferencesKey("admin_psych_money_weight")
        val ADMIN_EXECUTION_WEIGHT = intPreferencesKey("admin_execution_weight")
    }

    val profileFlow: Flow<BusinessProfile> = context.byabshaDataStore.data.map { p ->
        BusinessProfile(
            onboardingCompleted = p[Keys.ONBOARDING_COMPLETED] ?: false,
            uid = p[Keys.USER_UID].orEmpty(),
            businessType = BusinessType.fromKey(p[Keys.BUSINESS_TYPE]),
            shopSubtype = ShopSubtype.fromKey(p[Keys.SHOP_SUBTYPE]),
            businessName = p[Keys.BUSINESS_NAME].orEmpty(),
            ownerName = p[Keys.OWNER_NAME].orEmpty(),
            defaultCurrencyCode = IsoCurrencyCatalog.find(p[Keys.DEFAULT_CURRENCY_CODE]).code,
            dailyOpeningTime = p[Keys.DAILY_OPENING_TIME] ?: "09:00",
            dailyClosingTime = p[Keys.DAILY_CLOSING_TIME] ?: "21:00",
            alarmEnabled = p[Keys.ALARM_ENABLED] ?: true,
            alarmRingtonePreset = AlarmRingtonePreset.fromKey(p[Keys.ALARM_RINGTONE_PRESET]),
            alarmVolume = (p[Keys.ALARM_VOLUME] ?: 0.85f).coerceIn(0.05f, 1.0f),
            language = AppLanguage.fromCode(p[Keys.LANGUAGE]),
            darkTheme = p[Keys.DARK_THEME] ?: false,
            mockSeedEnabled = p[Keys.MOCK_SEED_ENABLED] ?: false
        )
    }

    val bubblePositionFlow: Flow<Pair<Float, Float>> = context.byabshaDataStore.data.map { p ->
        val x = (p[Keys.BUBBLE_X_FRACTION] ?: 1.0f).coerceIn(0f, 1f)
        val y = (p[Keys.BUBBLE_Y_FRACTION] ?: 0.72f).coerceIn(0f, 1f)
        x to y
    }

    val exchangeRatesFlow: Flow<Map<String, Double>> = context.byabshaDataStore.data.map { p ->
        parseRates(p[Keys.EXCHANGE_RATES_JSON])
    }

    val adminConfigFlow: Flow<AdminConfig> = context.byabshaDataStore.data.map { p ->
        AdminConfig(
            adminEmail = p[Keys.ADMIN_EMAIL] ?: AdminConfig.DEFAULT_ADMIN_EMAIL,
            enableAbi = p[Keys.ADMIN_ENABLE_ABI] ?: true,
            enableAnalytics = p[Keys.ADMIN_ENABLE_ANALYTICS] ?: true,
            enableClosingReminder = p[Keys.ADMIN_ENABLE_CLOSING_REMINDER] ?: true,
            enableMockSeed = p[Keys.ADMIN_ENABLE_MOCK_SEED] ?: true,
            defaultDealerUnit = p[Keys.ADMIN_DEFAULT_DEALER_UNIT] ?: UnitType.SACK.key,
            defaultShopUnit = p[Keys.ADMIN_DEFAULT_SHOP_UNIT] ?: UnitType.PIECE.key,
            defaultOnlineUnit = p[Keys.ADMIN_DEFAULT_ONLINE_UNIT] ?: UnitType.PIECE.key,
            noticeText = p[Keys.ADMIN_NOTICE_TEXT].orEmpty(),
            abiRichDadWeight = p[Keys.ADMIN_RICH_DAD_WEIGHT] ?: 40,
            abiPsychMoneyWeight = p[Keys.ADMIN_PSYCH_MONEY_WEIGHT] ?: 35,
            abiExecutionWeight = p[Keys.ADMIN_EXECUTION_WEIGHT] ?: 25
        )
    }

    suspend fun saveProfile(profile: BusinessProfile) {
        context.byabshaDataStore.edit { p ->
            p[Keys.ONBOARDING_COMPLETED] = profile.onboardingCompleted
            p[Keys.USER_UID] = profile.uid
            p[Keys.BUSINESS_TYPE] = profile.businessType.key
            p[Keys.SHOP_SUBTYPE] = profile.shopSubtype?.key.orEmpty()
            p[Keys.BUSINESS_NAME] = profile.businessName
            p[Keys.OWNER_NAME] = profile.ownerName
            p[Keys.DEFAULT_CURRENCY_CODE] = IsoCurrencyCatalog.find(profile.defaultCurrencyCode).code
            p[Keys.DAILY_OPENING_TIME] = profile.dailyOpeningTime
            p[Keys.DAILY_CLOSING_TIME] = profile.dailyClosingTime
            p[Keys.ALARM_ENABLED] = profile.alarmEnabled
            p[Keys.ALARM_RINGTONE_PRESET] = profile.alarmRingtonePreset.key
            p[Keys.ALARM_VOLUME] = profile.alarmVolume.coerceIn(0.05f, 1.0f)
            p[Keys.LANGUAGE] = profile.language.code
            p[Keys.DARK_THEME] = profile.darkTheme
            p[Keys.MOCK_SEED_ENABLED] = profile.mockSeedEnabled
        }
    }

    suspend fun saveBubblePosition(xFraction: Float, yFraction: Float) {
        context.byabshaDataStore.edit { p ->
            p[Keys.BUBBLE_X_FRACTION] = xFraction.coerceIn(0f, 1f)
            p[Keys.BUBBLE_Y_FRACTION] = yFraction.coerceIn(0f, 1f)
        }
    }

    suspend fun updateAlarmSettings(enabled: Boolean, preset: AlarmRingtonePreset, volume: Float) {
        context.byabshaDataStore.edit { p ->
            p[Keys.ALARM_ENABLED] = enabled
            p[Keys.ALARM_RINGTONE_PRESET] = preset.key
            p[Keys.ALARM_VOLUME] = volume.coerceIn(0.05f, 1.0f)
        }
    }

    suspend fun updateCurrencyCode(currencyCode: String) {
        val code = IsoCurrencyCatalog.find(currencyCode).code
        context.byabshaDataStore.edit { it[Keys.DEFAULT_CURRENCY_CODE] = code }
    }

    suspend fun updateLanguage(language: AppLanguage) {
        context.byabshaDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun updateBusinessType(type: BusinessType, subtype: ShopSubtype? = null) {
        context.byabshaDataStore.edit {
            it[Keys.BUSINESS_TYPE] = type.key
            if (subtype != null) it[Keys.SHOP_SUBTYPE] = subtype.key
        }
    }

    suspend fun updateDarkTheme(enabled: Boolean) {
        context.byabshaDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun updateMockSeedEnabled(enabled: Boolean) {
        context.byabshaDataStore.edit { it[Keys.MOCK_SEED_ENABLED] = enabled }
    }

    suspend fun saveExchangeRates(rates: Map<String, Double>) {
        val json = JSONObject()
        rates.forEach { (k, v) -> if (v > 0.0) json.put(k.uppercase(), v) }
        context.byabshaDataStore.edit { it[Keys.EXCHANGE_RATES_JSON] = json.toString() }
    }

    suspend fun clearSessionProfile() {
        context.byabshaDataStore.edit { p ->
            p[Keys.ONBOARDING_COMPLETED] = false
            p[Keys.USER_UID] = ""
        }
    }

    suspend fun saveAdminConfig(config: AdminConfig) {
        context.byabshaDataStore.edit { p ->
            p[Keys.ADMIN_EMAIL] = config.adminEmail.trim()
            p[Keys.ADMIN_ENABLE_ABI] = config.enableAbi
            p[Keys.ADMIN_ENABLE_ANALYTICS] = config.enableAnalytics
            p[Keys.ADMIN_ENABLE_CLOSING_REMINDER] = config.enableClosingReminder
            p[Keys.ADMIN_ENABLE_MOCK_SEED] = config.enableMockSeed
            p[Keys.ADMIN_DEFAULT_DEALER_UNIT] = config.defaultDealerUnit
            p[Keys.ADMIN_DEFAULT_SHOP_UNIT] = config.defaultShopUnit
            p[Keys.ADMIN_DEFAULT_ONLINE_UNIT] = config.defaultOnlineUnit
            p[Keys.ADMIN_NOTICE_TEXT] = config.noticeText.trim()
            p[Keys.ADMIN_RICH_DAD_WEIGHT] = config.abiRichDadWeight
            p[Keys.ADMIN_PSYCH_MONEY_WEIGHT] = config.abiPsychMoneyWeight
            p[Keys.ADMIN_EXECUTION_WEIGHT] = config.abiExecutionWeight
        }
    }

    private fun parseRates(raw: String?): Map<String, Double> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val j = JSONObject(raw)
            val map = mutableMapOf<String, Double>()
            j.keys().forEach { k ->
                val v = j.optDouble(k, -1.0)
                if (v > 0.0) map[k.uppercase()] = v
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }
}

package com.tide.data.repo

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.tide.domain.model.PopupStyle
import com.tide.domain.model.Settings
import com.tide.domain.repo.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val store: DataStore<Preferences>,
) : SettingsRepository {

    private object K {
        val sms = booleanPreferencesKey("smsEnabled")
        val notif = booleanPreferencesKey("notificationAccessEnabled")
        val popup = stringPreferencesKey("popupStyle")
        val lock = booleanPreferencesKey("appLock")
        val keepText = booleanPreferencesKey("keepOriginalText")
        val threshold = intPreferencesKey("autoSaveThreshold")
        val rollover = booleanPreferencesKey("rolloverEnabled")
        val dayBudget = longPreferencesKey("dayBudgetPaise")
        val monthBudget = longPreferencesKey("monthBudgetPaise")
        val wakeStart = intPreferencesKey("wakeStartHour")
        val wakeEnd = intPreferencesKey("wakeEndHour")
        val onboarded = booleanPreferencesKey("onboardingDone")
        val backup = booleanPreferencesKey("backupEnabled")
        val bubble = booleanPreferencesKey("bubbleEnabled")
        val shake = booleanPreferencesKey("shakeEnabled")
        val shakeLevel = intPreferencesKey("shakeSensitivity")
        val trackFrom = longPreferencesKey("trackFromMillis")
        val carry = booleanPreferencesKey("carryForwardEnabled")
        val carryStart = longPreferencesKey("carryStartMillis")
        val backTap = booleanPreferencesKey("backTapEnabled")
        val backTapLevel = intPreferencesKey("backTapSensitivity")
        val loginDone = booleanPreferencesKey("loginDone")
        val accountName = stringPreferencesKey("accountName")
        val accountEmail = stringPreferencesKey("accountEmail")
        val profileDone = booleanPreferencesKey("profileDone")
        val birthDate = stringPreferencesKey("birthDate")
        val phone = stringPreferencesKey("phone")
        val city = stringPreferencesKey("city")
        val income = longPreferencesKey("monthlyIncomePaise")
        val pwSalt = stringPreferencesKey("passwordSalt")
        val pwHash = stringPreferencesKey("passwordHash")
        val googleLinked = booleanPreferencesKey("googleLinked")
        val session = booleanPreferencesKey("sessionActive")
    }

    override val settings: Flow<Settings> = store.data.map { it.toSettings() }

    override suspend fun update(transform: (Settings) -> Settings) {
        store.edit { prefs ->
            val next = transform(prefs.toSettings())
            prefs[K.sms] = next.smsEnabled
            prefs[K.notif] = next.notificationAccessEnabled
            prefs[K.popup] = next.popupStyle.name
            prefs[K.lock] = next.appLock
            prefs[K.keepText] = next.keepOriginalText
            prefs[K.threshold] = next.autoSaveThreshold.coerceIn(50, 100)
            prefs[K.rollover] = next.rolloverEnabled
            prefs[K.dayBudget] = next.dayBudgetPaise
            prefs[K.monthBudget] = next.monthBudgetPaise
            prefs[K.wakeStart] = next.wakeStartHour
            prefs[K.wakeEnd] = next.wakeEndHour
            prefs[K.onboarded] = next.onboardingDone
            prefs[K.backup] = next.backupEnabled
            prefs[K.bubble] = next.bubbleEnabled
            prefs[K.shake] = next.shakeEnabled
            prefs[K.shakeLevel] = next.shakeSensitivity.coerceIn(0, 2)
            prefs[K.trackFrom] = next.trackFromMillis
            prefs[K.carry] = next.carryForwardEnabled
            prefs[K.carryStart] = next.carryStartMillis
            prefs[K.backTap] = next.backTapEnabled
            prefs[K.backTapLevel] = next.backTapSensitivity.coerceIn(0, 2)
            prefs[K.loginDone] = next.loginDone
            prefs[K.accountName] = next.accountName
            prefs[K.accountEmail] = next.accountEmail
            prefs[K.profileDone] = next.profileDone
            prefs[K.birthDate] = next.birthDate
            prefs[K.phone] = next.phone
            prefs[K.city] = next.city
            prefs[K.income] = next.monthlyIncomePaise
            prefs[K.pwSalt] = next.passwordSalt
            prefs[K.pwHash] = next.passwordHash
            prefs[K.googleLinked] = next.googleLinked
            prefs[K.session] = next.sessionActive
        }
    }

    /** Convenience for non-UI code that needs the current value once. */
    suspend fun current(): Settings = settings.first()

    private fun Preferences.toSettings(): Settings {
        val d = Settings()
        return Settings(
            smsEnabled = this[K.sms] ?: d.smsEnabled,
            notificationAccessEnabled = this[K.notif] ?: d.notificationAccessEnabled,
            popupStyle = this[K.popup]?.let { name -> PopupStyle.values().firstOrNull { it.name == name } } ?: d.popupStyle,
            appLock = this[K.lock] ?: d.appLock,
            keepOriginalText = this[K.keepText] ?: d.keepOriginalText,
            autoSaveThreshold = this[K.threshold] ?: d.autoSaveThreshold,
            rolloverEnabled = this[K.rollover] ?: d.rolloverEnabled,
            dayBudgetPaise = this[K.dayBudget] ?: d.dayBudgetPaise,
            monthBudgetPaise = this[K.monthBudget] ?: d.monthBudgetPaise,
            wakeStartHour = this[K.wakeStart] ?: d.wakeStartHour,
            wakeEndHour = this[K.wakeEnd] ?: d.wakeEndHour,
            onboardingDone = this[K.onboarded] ?: d.onboardingDone,
            backupEnabled = this[K.backup] ?: d.backupEnabled,
            bubbleEnabled = this[K.bubble] ?: d.bubbleEnabled,
            shakeEnabled = this[K.shake] ?: d.shakeEnabled,
            shakeSensitivity = this[K.shakeLevel] ?: d.shakeSensitivity,
            trackFromMillis = this[K.trackFrom] ?: d.trackFromMillis,
            carryForwardEnabled = this[K.carry] ?: d.carryForwardEnabled,
            carryStartMillis = this[K.carryStart] ?: d.carryStartMillis,
            backTapEnabled = this[K.backTap] ?: d.backTapEnabled,
            backTapSensitivity = this[K.backTapLevel] ?: d.backTapSensitivity,
            loginDone = this[K.loginDone] ?: d.loginDone,
            accountName = this[K.accountName] ?: d.accountName,
            accountEmail = this[K.accountEmail] ?: d.accountEmail,
            profileDone = this[K.profileDone] ?: d.profileDone,
            birthDate = this[K.birthDate] ?: d.birthDate,
            phone = this[K.phone] ?: d.phone,
            city = this[K.city] ?: d.city,
            monthlyIncomePaise = this[K.income] ?: d.monthlyIncomePaise,
            passwordSalt = this[K.pwSalt] ?: d.passwordSalt,
            passwordHash = this[K.pwHash] ?: d.passwordHash,
            // Accounts made before email sign-in existed were Google accounts and were signed in.
            googleLinked = this[K.googleLinked] ?: ((this[K.accountEmail] ?: "").isNotBlank() && (this[K.pwHash] ?: "").isBlank()),
            sessionActive = this[K.session] ?: (this[K.accountEmail] ?: "").isNotBlank(),
        )
    }
}

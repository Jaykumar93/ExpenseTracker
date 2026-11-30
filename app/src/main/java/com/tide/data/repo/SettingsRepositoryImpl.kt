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
        )
    }
}

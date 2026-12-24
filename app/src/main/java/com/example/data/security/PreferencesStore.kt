package com.example.data.security

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.CurrencyCode
import com.example.data.model.UserPreferences
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.ledgerPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "cardledger_prefs"
)

class PreferencesStore(context: Context) {
  private val dataStore = context.applicationContext.ledgerPrefsDataStore

  private object Keys {
    val BIOMETRIC_LOCK_ENABLED = booleanPreferencesKey("biometric_lock_enabled")
    val AUTO_LOCK_ON_BACKGROUND = booleanPreferencesKey("auto_lock_on_background")
    val HIDE_BALANCES_DEFAULT = booleanPreferencesKey("hide_balances_default")
    val CURRENCY_CODE = stringPreferencesKey("currency_code")
  }

  val preferencesFlow: Flow<UserPreferences> = dataStore.data
    .catch { e ->
      if (e is IOException) emit(emptyPreferences()) else throw e
    }
    .map { prefs ->
      UserPreferences(
        biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK_ENABLED] ?: true,
        autoLockOnBackground = prefs[Keys.AUTO_LOCK_ON_BACKGROUND] ?: true,
        hideBalancesByDefault = prefs[Keys.HIDE_BALANCES_DEFAULT] ?: false,
        currencyCode = CurrencyCode.fromRaw(prefs[Keys.CURRENCY_CODE]),
      )
    }

  suspend fun setBiometricLockEnabled(enabled: Boolean) {
    dataStore.edit { it[Keys.BIOMETRIC_LOCK_ENABLED] = enabled }
  }

  suspend fun setAutoLockOnBackground(enabled: Boolean) {
    dataStore.edit { it[Keys.AUTO_LOCK_ON_BACKGROUND] = enabled }
  }

  suspend fun setHideBalancesByDefault(hidden: Boolean) {
    dataStore.edit { it[Keys.HIDE_BALANCES_DEFAULT] = hidden }
  }

  suspend fun setCurrencyCode(code: CurrencyCode) {
    dataStore.edit { it[Keys.CURRENCY_CODE] = code.code }
  }
}

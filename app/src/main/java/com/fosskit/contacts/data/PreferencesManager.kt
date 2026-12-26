package com.fosskit.contacts.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "fosskit_contacts_prefs")

enum class AppThemeMode(val label: String) {
    OLED("Pure Black (OLED)"),
    DARK("Dark"),
    LIGHT("Light")
}

enum class AccentPalette(val label: String, val hex: Long) {
    MONOCHROME("Monochrome", 0xFFFFFFFF),
    OCEAN_BLUE("Ocean Blue", 0xFF3B82F6),
    EMERALD("Emerald", 0xFF10B981),
    VIOLET("Violet", 0xFF8B5CF6),
    AMBER("Amber", 0xFFF59E0B),
    CRIMSON("Crimson", 0xFFEF4444)
}

enum class SortOrder(val label: String) {
    FIRST_NAME("First name"),
    LAST_NAME("Last name")
}

data class UserPreferences(
    val themeMode: AppThemeMode = AppThemeMode.OLED,
    val accentPalette: AccentPalette = AccentPalette.MONOCHROME,
    val sortOrder: SortOrder = SortOrder.FIRST_NAME,
    val showPhoneNumbersInList: Boolean = true,
    val deduplicateContacts: Boolean = true
)

class PreferencesManager(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
        val SORT_ORDER = stringPreferencesKey("sort_order")
        val SHOW_PHONE_NUMBERS = booleanPreferencesKey("show_phone_numbers")
        val DEDUPLICATE_CONTACTS = booleanPreferencesKey("deduplicate_contacts")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
                ?: AppThemeMode.OLED,
            accentPalette = prefs[Keys.ACCENT_PALETTE]?.let { runCatching { AccentPalette.valueOf(it) }.getOrNull() }
                ?: AccentPalette.MONOCHROME,
            sortOrder = prefs[Keys.SORT_ORDER]?.let { runCatching { SortOrder.valueOf(it) }.getOrNull() }
                ?: SortOrder.FIRST_NAME,
            showPhoneNumbersInList = prefs[Keys.SHOW_PHONE_NUMBERS] ?: true,
            deduplicateContacts = prefs[Keys.DEDUPLICATE_CONTACTS] ?: true
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentPalette(palette: AccentPalette) {
        context.dataStore.edit { it[Keys.ACCENT_PALETTE] = palette.name }
    }

    suspend fun setSortOrder(order: SortOrder) {
        context.dataStore.edit { it[Keys.SORT_ORDER] = order.name }
    }

    suspend fun setShowPhoneNumbers(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_PHONE_NUMBERS] = show }
    }

    suspend fun setDeduplicateContacts(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DEDUPLICATE_CONTACTS] = enabled }
    }
}
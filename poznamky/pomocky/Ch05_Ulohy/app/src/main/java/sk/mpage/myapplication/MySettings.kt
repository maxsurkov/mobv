package sk.mpage.myapplication

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// v samostatnom subore (napr. Settings.kt)
// mimo akychkolvek Composable funkcii (na vrchu suboru).
val Context.dataStore by preferencesDataStore(name = "settings")

object MyKeys {
    val NAME = stringPreferencesKey("my_name")
    val DARK_MODE = booleanPreferencesKey("dark_mode")
}

// Citanie dat ako Flow
val Context.nameFlow: Flow<String>
    get() = dataStore.data.map { it[MyKeys.NAME] ?: "" }

val Context.darkModeFlow: Flow<Boolean>
    get() = dataStore.data.map { it[MyKeys.DARK_MODE] ?: false }

// Zápis dát (suspend funkcia)
suspend fun Context.saveName(name: String) {
    dataStore.edit { it[MyKeys.NAME] = name }
}

suspend fun Context.setDarkMode(isDark: Boolean) {
    dataStore.edit { it[MyKeys.DARK_MODE] = isDark }
}
package sk.mpage.myapplication

import android.content.Context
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
}

// Citanie dat ako Flow
val Context.nameFlow: Flow<String>
    get() = dataStore.data.map { it[MyKeys.NAME] ?: "" }

// Zápis dát (suspend funkcia)
suspend fun Context.saveName(name: String) {
    dataStore.edit { it[MyKeys.NAME] = name }
}
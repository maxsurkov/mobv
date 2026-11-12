package com.example.zadaniemobv.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

private val Context.profileStore by preferencesDataStore(name = "profile")
data class Profile(val name: String = "", val avatar: Int = 0, val lastOpened: Long = 0)
interface ProfileStore {
    val profile: Flow<Profile>
    suspend fun save(name: String, avatar: Int)
    suspend fun markOpened(now: Long)
}
class ProfileRepository(context: Context) : ProfileStore {
    private val store = context.applicationContext.profileStore
    private val nameKey = stringPreferencesKey("name")
    private val avatarKey = intPreferencesKey("avatar")
    private val openedKey = longPreferencesKey("last_opened")
    private val reminderKey = stringPreferencesKey("last_reminder_date")
    override val profile = store.data.map { Profile(it[nameKey] ?: "", it[avatarKey] ?: 0, it[openedKey] ?: 0) }
    override suspend fun save(name: String, avatar: Int) {
        require(name.trim().isNotEmpty() && name.trim().length <= 40 && avatar in 0..5)
        store.edit { it[nameKey] = name.trim(); it[avatarKey] = avatar }
    }
    override suspend fun markOpened(now: Long) { store.edit { it[openedKey] = now } }
    suspend fun remindedOn(date: LocalDate) = store.data.first()[reminderKey] == date.toString()
    suspend fun markReminded(date: LocalDate) { store.edit { it[reminderKey] = date.toString() } }
}

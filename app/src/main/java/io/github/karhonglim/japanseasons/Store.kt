package io.github.karhonglim.japanseasons

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("trip")

data class Trip(val saved: Set<String> = emptySet(), val remind: Boolean = false, val lead: Int = 14, val sent: Set<String> = emptySet())

/** The trip list and reminder settings. They stay on the phone. */
class Store(private val context: Context) {
    val trip = context.dataStore.data.map(::read)

    suspend fun toggle(place: String) { context.dataStore.edit { val s = it[SAVED].orEmpty(); it[SAVED] = if (place in s) s - place else s + place } }
    suspend fun setRemind(on: Boolean) { context.dataStore.edit { it[REMIND] = on } }
    suspend fun setLead(days: Int) { context.dataStore.edit { it[LEAD] = days } }
    suspend fun markSent(keys: Collection<String>) { context.dataStore.edit { it[SENT] = it[SENT].orEmpty() + keys } }

    private fun read(p: Preferences) = Trip(p[SAVED].orEmpty(), p[REMIND] ?: false, p[LEAD] ?: 14, p[SENT].orEmpty())

    private companion object {
        val SAVED = stringSetPreferencesKey("saved")
        val REMIND = booleanPreferencesKey("remind")
        val LEAD = intPreferencesKey("lead")
        val SENT = stringSetPreferencesKey("sent")
    }
}

package io.github.karhonglim.japanseasons

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

/** The next season at a place: "Cherry blossom, in about 3 months" or "Snow country, usually on now". */
fun nextUp(catalog: Catalog, p: Place, today: java.time.LocalDate): String? {
    val all = catalog.momentsOf(p.id)
    all.firstOrNull { today in it.window }?.let { return "${it.name}, usually on now" }
    return all.minByOrNull { it.window.daysUntilStart(today) }?.let { "${it.name}, ${inDays(it.window.daysUntilStart(today))}" }
}

/** Saved places, soonest season first. A season that is on now counts as day 0. */
fun tripOrder(catalog: Catalog, saved: Set<String>, today: java.time.LocalDate): List<Place> =
    saved.mapNotNull(catalog::place).sortedWith(compareBy({ p ->
        catalog.momentsOf(p.id).minOfOrNull { if (today in it.window) 0 else it.window.daysUntilStart(today) } ?: Int.MAX_VALUE
    }, { it.name }))

@Composable
fun TripScreen(catalog: Catalog, trip: Trip, onPlace: (String) -> Unit, onToggle: (String) -> Unit, onRemind: (Boolean) -> Unit, onLead: (Int) -> Unit, onMap: () -> Unit) {
    val context = LocalContext.current; val today = LocalToday.current
    val places = tripOrder(catalog, trip.saved, today)
    var allowed by remember { mutableStateOf(Reminders.allowed(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { allowed = Reminders.allowed(context) }
    fun set(on: Boolean) { onRemind(on); if (on) Reminders.schedule(context) else Reminders.cancel(context) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed = Reminders.allowed(context) }

    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(bottom = 28.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(start = Edge, end = 8.dp, top = 22.dp, bottom = 10.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text("Trip list", Modifier.semantics { heading() }, style = MaterialTheme.typography.displayLarge)
                if (places.isNotEmpty()) IconButton({ context.shareTrip(places) }) { Icon(painterResource(R.drawable.ic_share), "Share trip list") }
            }
        }
        if (places.isEmpty()) item {
            Column(Modifier.padding(horizontal = Edge)) {
                Text("Save the places you want to see, and get a reminder when their season is about to start.", style = MaterialTheme.typography.bodyLarge)
                Button(onMap, Modifier.padding(top = 18.dp)) { Text("Find places on the map") }
            }
        } else {
            item {
                Column(Modifier.padding(bottom = 10.dp)) {
                    Row(Modifier.fillMaxWidth().toggleable(trip.remind, role = Role.Switch) { on ->
                        set(on)
                        if (on && !allowed && Build.VERSION.SDK_INT >= 33) ask.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }.padding(horizontal = Edge, vertical = 12.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text("Remind me before a season starts", Modifier.weight(1f).padding(end = 12.dp), style = MaterialTheme.typography.titleMedium)
                        Switch(trip.remind, null)
                    }
                    if (trip.remind) {
                        Row(Modifier.padding(horizontal = Edge), Arrangement.spacedBy(8.dp)) {
                            listOf(7 to "1 week", 14 to "2 weeks", 30 to "1 month").forEach { (d, t) -> FilterChip(trip.lead == d, { onLead(d) }, { Text(t) }) }
                        }
                        if (!allowed) Column(Modifier.padding(horizontal = Edge)) {
                            Text("Notifications are off for this app, so reminders can’t show.", Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyMedium)
                            TextButton({ context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)) }, contentPadding = PaddingValues(0.dp)) { Text("Turn on notifications") }
                        }
                    }
                }
            }
            item { HorizontalDivider(Modifier.padding(horizontal = Edge).padding(bottom = 6.dp)) }
            items(places, key = { it.id }) { p -> PlaceRow(catalog, p, true, nextUp(catalog, p, today) ?: p.whenToGo, { onPlace(p.id) }, { onToggle(p.id) }) }
        }
    }
}

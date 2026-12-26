package io.github.karhonglim.japanseasons

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Pick a month: what is in season, and the photos taken in it. */
@Composable
fun SeasonsScreen(catalog: Catalog, month: Int, onMonth: (Int) -> Unit, onMoment: (String) -> Unit, onPhoto: (String) -> Unit, onAbout: () -> Unit) {
    val today = LocalToday.current
    val moments = catalog.moments.filter { it.window.touches(month) }.sortedByDescending { today in it.window && month == today.monthValue }
    val photos = catalog.photosIn(month)
    LazyVerticalGrid(GridCells.Adaptive(150.dp), Modifier.testTag("seasons").fillMaxSize().statusBarsPadding(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(bottom = 28.dp)) {
        val wide: (androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope.() -> GridItemSpan) = { GridItemSpan(maxLineSpan) }
        item(span = wide) {
            Row(Modifier.fillMaxWidth().padding(start = Edge, end = Edge, top = 22.dp), Arrangement.SpaceBetween, Alignment.Bottom) {
                Text(MONTHS[month - 1], Modifier.semantics { heading() }, style = MaterialTheme.typography.displayLarge)
                Text(Season.of(month).kanji, Modifier.semantics { contentDescription = Season.of(month).label }, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.displayLarge)
            }
        }
        item(span = wide) { MonthStrip(month, onMonth) }
        item(span = wide) { Heading("In season", Modifier.padding(start = Edge, top = 14.dp, bottom = 2.dp)) }
        if (moments.isEmpty()) item(span = wide) {
            val next = catalog.moments.minBy { ((it.window.from.monthValue - month) + 12) % 12 }
            Column(Modifier.padding(horizontal = Edge)) {
                Text("A quiet month between the big seasons. ${next.name} comes next, usually ${next.whenText}.", style = MaterialTheme.typography.bodyLarge)
                TextButton({ onMoment(next.key) }, contentPadding = PaddingValues(0.dp)) { Text("See ${next.name.lowercase()}") }
            }
        }
        items(moments, key = { it.key }, span = { GridItemSpan(maxLineSpan) }) { m ->
            Row(Modifier.fillMaxWidth().clickable(onClickLabel = "Open ${m.name}") { onMoment(m.key) }.padding(horizontal = Edge, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                PhotoImage(catalog.photosOf(m).first(), Modifier.width(112.dp).aspectRatio(.75f).clip(RoundedCornerShape(4.dp)), description = null)
                Column(Modifier.padding(start = 16.dp).weight(1f)) {
                    if (today in m.window && month == today.monthValue) Row(verticalAlignment = Alignment.CenterVertically) {
                        Dot(); Text("Usually on now", Modifier.padding(start = 7.dp), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                    }
                    Text(m.name, style = MaterialTheme.typography.headlineSmall)
                    Text(m.whenText.replaceFirstChar(Char::uppercase), Modifier.padding(top = 2.dp, bottom = 10.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    YearLine(m.window, m.whenText, today)
                }
            }
        }
        item(span = wide) { Heading("Photographed in ${MONTHS[month - 1]}", Modifier.padding(start = Edge, top = 22.dp, bottom = 8.dp)) }
        items(photos, key = { it.id }) { p ->
            val place = catalog.place(p.place)
            Column(Modifier.clickable(onClickLabel = "Open photo") { onPhoto(p.id) }) {
                PhotoImage(p, Modifier.fillMaxWidth().aspectRatio(.75f), description = p.describe(null))
                Text(place?.short ?: "Japan", Modifier.padding(start = 10.dp, end = 8.dp, top = 6.dp, bottom = 10.dp), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium)
            }
        }
        item(span = wide) {
            Column(Modifier.padding(horizontal = Edge, vertical = 18.dp)) {
                Text("Photos by Lim Kar Hong", style = MaterialTheme.typography.titleMedium)
                TextButton(onAbout, contentPadding = PaddingValues(0.dp)) { Text("About this app and its dates") }
            }
        }
    }
}

@Composable
private fun MonthStrip(month: Int, onMonth: (Int) -> Unit) {
    val state = rememberLazyListState((month - 3).coerceIn(0, 11))
    LaunchedEffect(month) { state.animateScrollToItem((month - 3).coerceAtLeast(0)) }
    LazyRow(state = state, contentPadding = PaddingValues(horizontal = 12.dp)) {
        itemsIndexed(MONTHS) { i, name ->
            val on = i + 1 == month
            Column(Modifier.selectable(on, role = Role.Tab) { onMonth(i + 1) }.semantics { contentDescription = name }.padding(horizontal = 11.dp).height(52.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                Text(name.take(3), color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, style = MaterialTheme.typography.labelLarge)
                if (on) Dot(Modifier.padding(top = 5.dp).height(5.dp).width(5.dp)) else Spacer(Modifier.height(10.dp))
            }
        }
    }
}

/** One moment of the year, such as cherry blossom: when it comes and where. */
@Composable
fun MomentScreen(catalog: Catalog, m: Moment, saved: Set<String>, onBack: () -> Unit, onToggle: (String) -> Unit, onPlace: (String) -> Unit, onPhoto: (String) -> Unit) {
    val today = LocalToday.current
    val photos = catalog.photosOf(m)
    LazyColumn(Modifier.fillMaxSize().navigationBarsPadding(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item { BackBar(onBack) }
        item {
            Column(Modifier.padding(horizontal = Edge).padding(bottom = 18.dp)) {
                Text(m.name, Modifier.semantics { heading() }, style = MaterialTheme.typography.displayLarge)
                Text("Usually ${m.whenText}" + if (today in m.window) ", so now." else ". It starts ${inDays(m.window.daysUntilStart(today))}.", Modifier.padding(top = 8.dp, bottom = 14.dp), style = MaterialTheme.typography.titleMedium)
                YearLine(m.window, m.whenText, today)
                Text(m.line, Modifier.padding(top = 14.dp).widthIn(max = 560.dp), style = MaterialTheme.typography.bodyLarge)
                Text("The dates are typical and move a week or two each year. Check the forecast before you travel.", Modifier.padding(top = 8.dp).widthIn(max = 560.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            }
        }
        item { PhotoStrip(catalog, photos, onPhoto) }
        item { Heading("Where", Modifier.padding(start = Edge, top = 26.dp, bottom = 6.dp)) }
        items(catalog.placesOf(m), key = { it.id }) { p ->
            PlaceRow(catalog, p, p.id in saved, p.whenToGo, { onPlace(p.id) }, { onToggle(p.id) }, photos.first { it.place == p.id })
        }
    }
}

@Composable
private fun PhotoStrip(catalog: Catalog, photos: List<Photo>, onPhoto: (String) -> Unit) =
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(horizontal = Edge)) {
        items(photos, key = { it.id }) { p ->
            PhotoImage(p, Modifier.height(320.dp).aspectRatio(.75f).clip(RoundedCornerShape(4.dp)).clickable(onClickLabel = "Open photo") { onPhoto(p.id) }, full = true, description = p.describe(catalog.place(p.place)))
        }
    }

@Composable
fun PlaceScreen(catalog: Catalog, p: Place, saved: Boolean, onBack: () -> Unit, onToggle: () -> Unit, onMoment: (String) -> Unit, onPhoto: (String) -> Unit) {
    val context = LocalContext.current; val today = LocalToday.current
    val photos = catalog.photosOf(p.id); val moments = catalog.momentsOf(p.id)
    LazyColumn(Modifier.fillMaxSize().navigationBarsPadding(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item { BackBar(onBack) { SaveButton(p, saved, onToggle) } }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = Edge).padding(bottom = 18.dp), Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text(p.short, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
                    Text(p.rest, Modifier.padding(top = 4.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.titleMedium)
                }
                catalog.areaOf(p)?.let { Text(it.kanji, Modifier.padding(start = 16.dp).semantics { contentDescription = it.name }, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.headlineMedium) }
            }
        }
        item { PhotoStrip(catalog, photos, onPhoto) }
        item {
            Column(Modifier.padding(horizontal = Edge).widthIn(max = 600.dp)) {
                Row(Modifier.padding(top = 20.dp), Arrangement.spacedBy(10.dp)) {
                    Button(onToggle) { Text(if (saved) "Saved to trip" else "Save to trip") }
                    OutlinedButton({ context.directions(p) }) { Text("Directions") }
                }
                Fact("When to go", p.whenToGo); Fact("How to get there", p.how); Fact("Good to know", p.know)
                if (p.whenToGo == null) Text("There are no visit notes for this place yet.", Modifier.padding(top = 22.dp), style = MaterialTheme.typography.bodyLarge)
                if (moments.isNotEmpty()) Heading("In season here", Modifier.padding(top = 28.dp))
                moments.forEach { m ->
                    Column(Modifier.fillMaxWidth().clickable(onClickLabel = "Open ${m.name}") { onMoment(m.key) }.padding(vertical = 12.dp)) {
                        Text(m.name, style = MaterialTheme.typography.titleMedium)
                        Text("Usually ${m.whenText}", Modifier.padding(bottom = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                        YearLine(m.window, m.whenText, today)
                    }
                }
                if (p.sources.isNotEmpty()) {
                    Text("Checked ${MONTHS[p.checked!!.substringAfter('-').toInt() - 1]} ${p.checked.substringBefore('-')}. Opening days and transport change, so look again before you go.", Modifier.padding(top = 24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    p.sources.forEach { url -> TextButton({ context.openSource(url) }, contentPadding = PaddingValues(0.dp)) { Text(url.substringAfter("://").removePrefix("www.").substringBefore('/')) } }
                }
            }
        }
    }
}

@Composable
private fun Fact(title: String, text: String?) {
    if (text == null) return
    Heading(title, Modifier.padding(top = 24.dp, bottom = 4.dp))
    Text(text, style = MaterialTheme.typography.bodyLarge)
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding()) {
        BackBar(onBack)
        Column(Modifier.padding(horizontal = Edge).padding(bottom = 32.dp).widthIn(max = 600.dp)) {
            Text("I’m Kar Hong.", Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
            Text("I photograph Japan through its seasons. New photos go up on Instagram first.", Modifier.padding(top = 10.dp, bottom = 16.dp), style = MaterialTheme.typography.bodyLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button({ context.followOnInstagram() }) { Text("Follow") }
                OutlinedButton({ context.openSite() }) { Text("Website") }
            }
            Fact("About the dates", "Seasons show the weeks that are typical, not a forecast. Blossom and leaves move a week or two from year to year, and come later further north and higher up.")
            Fact("Your data", "The app works offline and collects nothing. Your trip list and reminder settings are kept on this phone, and in your own Android backup if you use one.")
            Fact("Map and lettering", "Map outline: Natural Earth. Lettering: Shippori Mincho B1 and M PLUS 2, under the SIL Open Font License.")
            Text("Version ${BuildConfig.VERSION_NAME}", Modifier.padding(top = 24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
        }
    }
}

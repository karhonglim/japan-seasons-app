package io.github.karhonglim.japanseasons

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Canvas
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.MonthDay

val Edge = 20.dp
val MONTHS = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")

@Composable
fun BackBar(onBack: () -> Unit, actions: @Composable () -> Unit = {}) =
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp).height(56.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        IconButton(onBack) { Icon(painterResource(R.drawable.ic_back), "Back") }
        Row { actions() }
    }

@Composable
fun SaveButton(place: Place, saved: Boolean, onToggle: () -> Unit) = IconButton(onToggle) {
    Icon(painterResource(if (saved) R.drawable.ic_saved else R.drawable.tab_trip),
        if (saved) "Remove ${place.short} from trip list" else "Save ${place.short} to trip list", tint = MaterialTheme.colorScheme.primary)
}

@Composable
fun Heading(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)

/** The year as a line, with the weeks of a moment drawn thick and today as a dot. */
@Composable
fun YearLine(window: Window, whenText: String, today: LocalDate, modifier: Modifier = Modifier) {
    val line = MaterialTheme.colorScheme.outlineVariant; val on = MaterialTheme.colorScheme.primary; val ink = MaterialTheme.colorScheme.onSurface
    Column(modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = "Usually $whenText" }) {
        Canvas(Modifier.fillMaxWidth().height(14.dp)) {
            fun x(d: MonthDay) = size.width * (d.atYear(2024).dayOfYear - 1) / 366f
            val y = size.height / 2; val w = 6.dp.toPx(); val r = w / 2
            fun bar(a: Float, b: Float) = drawLine(on, Offset(a + r, y), Offset((b - r).coerceAtLeast(a + r + 1), y), w, StrokeCap.Round)
            drawLine(line, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            for (i in 0..12) { val t = size.width * i / 12f; drawLine(line, Offset(t, y - 4.dp.toPx()), Offset(t, y + 4.dp.toPx()), 1.dp.toPx()) }
            if (window.from > window.to) { bar(x(window.from), size.width); bar(0f, x(window.to)) } else bar(x(window.from), x(window.to))
            drawCircle(ink, 4.5.dp.toPx(), Offset(x(MonthDay.from(today)), y))
        }
        Row(Modifier.fillMaxWidth()) {
            MONTHS.forEach { Text(it.take(1), Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
        }
    }
}

/** One place in a list: photo, name, when to go, and the bookmark. */
@Composable
fun PlaceRow(catalog: Catalog, place: Place, saved: Boolean, note: String?, onOpen: () -> Unit, onToggle: () -> Unit, photo: Photo? = catalog.photosOf(place.id).firstOrNull()) =
    Row(Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(start = Edge, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        photo?.let { PhotoImage(it, Modifier.size(76.dp, 96.dp).clip(RoundedCornerShape(4.dp)), description = null) }
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(place.short, style = MaterialTheme.typography.titleMedium)
            Text(place.rest, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
            note?.let { Text(it, Modifier.padding(top = 4.dp), maxLines = 3, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium) }
        }
        SaveButton(place, saved, onToggle)
    }

@Composable
fun Dot(modifier: Modifier = Modifier) = Box(modifier.size(7.dp).background(MaterialTheme.colorScheme.primary, CircleShape))

package io.github.karhonglim.japanseasons

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import java.time.format.DateTimeFormatter
import java.util.Locale

private val day = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)

/** A photo as large as the screen allows, on black. Swipe for the next one. */
@Composable
fun PhotoScreen(catalog: Catalog, photos: List<Photo>, startId: String, saved: Set<String>, onBack: () -> Unit, onToggle: (String) -> Unit, onPlace: (String) -> Unit) {
    if (photos.isEmpty()) return
    val pager = rememberPagerState(photos.indexOfFirst { it.id == startId }.coerceAtLeast(0)) { photos.size }
    val photo = photos[pager.currentPage]; val place = catalog.place(photo.place)
    val window = LocalActivity.current?.window
    if (window != null) DisposableEffect(window) {   // white system icons while the screen is black
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        val before = bars.isAppearanceLightStatusBars to bars.isAppearanceLightNavigationBars
        bars.isAppearanceLightStatusBars = false; bars.isAppearanceLightNavigationBars = false
        onDispose { bars.isAppearanceLightStatusBars = before.first; bars.isAppearanceLightNavigationBars = before.second }
    }
    val context = LocalContext.current; val quiet = Color(0xFFB9BEC8)
    MaterialTheme(MaterialTheme.colorScheme.copy(primary = Color.White, onSurface = Color.White), typography = MaterialTheme.typography) {
        Column(Modifier.fillMaxSize().background(Color(0xFF0B0C10)).statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                IconButton(onBack) { Icon(painterResource(R.drawable.ic_close), "Close photo", tint = Color.White) }
                Text("lim.karhong", color = Color.White, style = MaterialTheme.typography.labelLarge)
                TextButton({ context.followOnInstagram() }) { Text("Follow") }
            }
            HorizontalPager(pager, Modifier.weight(1f), key = { photos[it].id }) { i ->
                PhotoImage(photos[i], Modifier.fillMaxSize(), full = true, scale = ContentScale.Fit, description = photos[i].describe(catalog.place(photos[i].place)))
            }
            Row(Modifier.fillMaxWidth().padding(start = Edge, end = 8.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(place?.name ?: "Japan", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    Text(listOfNotNull(photo.date?.format(day), "${pager.currentPage + 1} of ${photos.size}").joinToString(", "), color = quiet, style = MaterialTheme.typography.labelMedium)
                }
                place?.let { SaveButton(it, it.id in saved) { onToggle(it.id) } }
            }
            Box(Modifier.fillMaxWidth().height(92.dp).padding(horizontal = Edge, vertical = 6.dp)) {
                Column {
                    if (photo.caption.isNotEmpty()) Text(photo.caption, color = Color.White, maxLines = 3, style = MaterialTheme.typography.bodyMedium)
                    if (photo.shot.isNotEmpty()) Text(photo.shot, Modifier.padding(top = 4.dp), color = quiet, style = MaterialTheme.typography.labelMedium)
                }
            }
            Box(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 8.dp)) { place?.let { TextButton({ onPlace(it.id) }) { Text("When and how to visit") } } }
        }
    }
}

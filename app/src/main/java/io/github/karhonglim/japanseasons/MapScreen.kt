package io.github.karhonglim.japanseasons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.roundToInt

/** Longitude and latitude to the units the outline of Japan is drawn in (the site's projection). */
object Projection {
    private const val K = 40.0
    private val C = cos(Math.toRadians(36.0))
    fun x(lon: Double) = ((lon - 122) * K * C).toFloat()
    fun y(lat: Double) = ((46 - lat) * K).toFloat()
}

class Pin(val place: Place) { val at = Offset(Projection.x(place.lon!!), Projection.y(place.lat!!)) }
class Cluster(val pins: List<Pin>) { val at = pins.first().at }

/** Pins closer than [gap] map units share one photo. The place with the most photos stands for the group. */
fun cluster(pins: List<Pin>, gap: Float): List<Cluster> {
    val groups = mutableListOf<MutableList<Pin>>()
    for (p in pins) (groups.filter { (it[0].at - p.at).getDistance() < gap }.minByOrNull { (it[0].at - p.at).getDistance() } ?: mutableListOf<Pin>().also(groups::add)).add(p)
    return groups.map(::Cluster)
}

@Composable
fun MapScreen(catalog: Catalog, saved: Set<String>, onPlace: (String) -> Unit) {
    var filter by rememberSaveable { mutableStateOf<Season?>(null) }
    var selected by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
    val sea = MaterialTheme.colorScheme.background; val land = MaterialTheme.colorScheme.primaryContainer; val shore = MaterialTheme.colorScheme.outline
    val outline = remember { PathParser().parsePathString(catalog.land).toPath() }
    fun photosOf(p: Place) = catalog.photosOf(p.id).filter { filter == null || Season.of(it.month) == filter }
    val pins = remember(filter) { catalog.places.filter { it.lat != null && photosOf(it).isNotEmpty() }.sortedByDescending { photosOf(it).size }.map(::Pin) }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp), Arrangement.SpaceBetween) {
            (listOf<Season?>(null) + Season.entries).forEach { s ->
                val on = s == filter
                Text(s?.label ?: "All", Modifier.selectable(on, role = Role.Tab) { filter = s; selected = emptyList() }.padding(horizontal = 12.dp, vertical = 16.dp),
                    color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 1, style = MaterialTheme.typography.labelLarge)
            }
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
            val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat()
            val density = LocalDensity.current.density
            // from the Goto side of Kyushu to eastern Hokkaido, with room for the round photos
            val left = Projection.x(129.2); val right = Projection.x(144.2); val top = Projection.y(45.4); val bottom = Projection.y(31.2)
            val fit = minOf(w / (right - left), h / (bottom - top))
            var zoom by rememberSaveable { mutableFloatStateOf(1f) }
            var cx by rememberSaveable { mutableFloatStateOf((left + right) / 2) }
            var cy by rememberSaveable { mutableFloatStateOf((top + bottom) / 2) }
            val scale = fit * zoom
            fun screen(p: Offset) = Offset(w / 2 + (p.x - cx) * scale, h / 2 + (p.y - cy) * scale)
            fun move(x: Float, y: Float) { cx = x.coerceIn(left, right); cy = y.coerceIn(top, bottom) }
            fun zoomBy(f: Float) { zoom = (zoom * f).coerceIn(1f, 40f); selected = emptyList() }

            Canvas(Modifier.fillMaxSize().background(sea).pointerInput(fit) {
                detectTransformGestures { centroid, pan, by, _ ->
                    val before = fit * zoom
                    val fx = cx + (centroid.x - w / 2) / before; val fy = cy + (centroid.y - h / 2) / before
                    zoom = (zoom * by).coerceIn(1f, 40f)
                    val after = fit * zoom
                    move(fx - (centroid.x + pan.x - w / 2) / after, fy - (centroid.y + pan.y - h / 2) / after)
                }
            }) {
                withTransform({ translate(w / 2 - cx * scale, h / 2 - cy * scale); scale(scale, scale, Offset.Zero) }) {
                    drawPath(outline, land)
                    drawPath(outline, shore, style = androidx.compose.ui.graphics.drawscope.Stroke(.8f * density / scale))
                }
            }
            val step = 1.25f.let { q -> var s = fit; while (s * q < scale) s *= q; s }   // regroup in steps, so photos don't flicker while pinching
            val clusters = remember(pins, step) { cluster(pins, 50 * density / step) }
            val size = 46.dp; val half = size.value * density / 2
            clusters.forEach { c ->
                val at = screen(c.at)
                if (at.x < -half || at.y < -half || at.x > w + half || at.y > h + half) return@forEach
                val first = c.pins.first().place; val on = first.id in selected
                Box(Modifier.offset { IntOffset((at.x - half).roundToInt(), (at.y - half).roundToInt()) }.size(size)
                    .clickable(role = Role.Button) { selected = c.pins.map { it.place.id } }
                    .semantics { contentDescription = first.short + if (c.pins.size > 1) " and ${c.pins.size - 1} more places" else "" }) {
                    PhotoImage(photosOf(first).first(), Modifier.fillMaxSize().clip(CircleShape).border(if (on) 3.5.dp else 2.dp, if (on) MaterialTheme.colorScheme.primary else Color.White, CircleShape), description = null)
                    if (c.pins.size > 1) Text("${c.pins.size}", Modifier.align(Alignment.BottomEnd).offset(6.dp, 2.dp).background(MaterialTheme.colorScheme.onSurface, CircleShape).padding(horizontal = 6.dp, vertical = 1.dp), color = MaterialTheme.colorScheme.surface, style = MaterialTheme.typography.labelMedium)
                }
            }
            Column(Modifier.align(Alignment.TopStart).padding(10.dp).background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(24.dp))) {
                IconButton({ zoomBy(1.8f) }) { Icon(painterResource(R.drawable.ic_plus), "Zoom in") }
                IconButton({ zoomBy(1 / 1.8f) }) { Icon(painterResource(R.drawable.ic_minus), "Zoom out") }
            }
        }
        val shown = selected.mapNotNull(catalog::place)
        if (shown.isEmpty()) Text("${pins.size} places. Tap a photo to see what is there.", Modifier.padding(horizontal = Edge, vertical = 14.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        else LazyRow(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(horizontal = Edge)) {
            items(shown, key = { it.id }) { p ->
                Column(Modifier.width(124.dp).clickable(onClickLabel = "Open ${p.short}") { onPlace(p.id) }) {
                    PhotoImage(photosOf(p).firstOrNull() ?: catalog.photosOf(p.id).first(), Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(4.dp)), description = null)
                    Text(p.short, Modifier.padding(top = 6.dp), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
                    Text(if (p.id in saved) "Saved" else p.pref, color = if (p.id in saved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

package io.github.karhonglim.japanseasons

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch
import java.time.LocalDate

val LocalToday = compositionLocalOf<LocalDate> { LocalDate.now() }

private enum class Tab(val route: String, val label: String, val icon: Int) {
    SEASONS("seasons", "Seasons", R.drawable.tab_seasons), MAP("map", "Map", R.drawable.tab_map), TRIP("trip", "Trip", R.drawable.tab_trip)
}

@Composable
fun AppUi(catalog: Catalog, store: Store, openTrip: Boolean = false, onTripOpened: () -> Unit = {}) {
    val nav = rememberNavController()
    val scope = rememberCoroutineScope()
    val trip by store.trip.collectAsStateWithLifecycle(Trip())
    val today = LocalToday.current
    var month by rememberSaveable { mutableIntStateOf(today.monthValue) }
    val route = nav.currentBackStackEntryAsState().value?.destination?.route
    val toggle: (String) -> Unit = { scope.launch { store.toggle(it) } }

    // the first route is there only after the first frame: a tap on a reminder can come before it
    LaunchedEffect(openTrip, route != null) { if (openTrip && route != null) { nav.tab(Tab.TRIP.route); onTripOpened() } }

    SeasonTheme(Season.of(month)) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0),
            bottomBar = {
                if (route == null || Tab.entries.any { it.route == route }) NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                    Tab.entries.forEach { t ->
                        NavigationBarItem(route == t.route, { nav.tab(t.route) }, { Icon(painterResource(t.icon), null) }, label = { Text(t.label) })
                    }
                }
            },
        ) { pad ->
            Box(Modifier.fillMaxSize().padding(pad).consumeWindowInsets(pad)) {
                NavHost(nav, Tab.SEASONS.route) {
                    composable("seasons") { SeasonsScreen(catalog, month, { month = it }, { nav.navigate("moment/$it") }, { nav.navigate("photo/month-$month/$it") }, { nav.navigate("about") }) }
                    composable("map") { MapScreen(catalog, trip.saved) { nav.navigate("place/$it") } }
                    composable("trip") {
                        TripScreen(catalog, trip, { nav.navigate("place/$it") }, toggle, { on -> scope.launch { store.setRemind(on) } }, { d -> scope.launch { store.setLead(d) } }) { nav.tab("map") }
                    }
                    composable("moment/{key}") { e ->
                        val key = e.arguments?.getString("key")
                        catalog.moments.firstOrNull { it.key == key }?.let { m ->
                            MomentScreen(catalog, m, trip.saved, { nav.popBackStack() }, toggle, { nav.navigate("place/$it") }, { nav.navigate("photo/moment-$key/$it") })
                        }
                    }
                    composable("place/{id}") { e ->
                        catalog.place(e.arguments?.getString("id"))?.let { p ->
                            PlaceScreen(catalog, p, p.id in trip.saved, { nav.popBackStack() }, { toggle(p.id) }, { nav.navigate("moment/$it") }, { nav.navigate("photo/place-${p.id}/$it") })
                        }
                    }
                    composable("photo/{set}/{id}") { e ->
                        val set = e.arguments?.getString("set").orEmpty(); val id = e.arguments?.getString("id").orEmpty()
                        PhotoScreen(catalog, catalog.photoSet(set), id, trip.saved, { nav.popBackStack() }, toggle) { nav.navigate("place/$it") { launchSingleTop = true } }
                    }
                    composable("about") { AboutScreen { nav.popBackStack() } }
                }
            }
        }
    }
}

/** The photos a full-screen photo can be swiped through: "month-4", "moment-sakura" or "place-himeji-castle-hyogo". */
fun Catalog.photoSet(key: String): List<Photo> {
    val v = key.substringAfter('-')
    return when (key.substringBefore('-')) {
        "month" -> photosIn(v.toInt())
        "moment" -> moments.firstOrNull { it.key == v }?.let(::photosOf).orEmpty()
        else -> photosOf(v)
    }
}

private fun NavHostController.tab(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

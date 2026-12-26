package io.github.karhonglim.japanseasons

import android.content.Context
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

const val PHONE = "w411dp-h891dp-420dpi"

/** Walks through the app as a visitor would, and takes a picture of each screen (app/screens). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class ScreensTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val catalog = Catalog.get(context)
    private val store = Store(context)

    @Before fun loadAtOnce() { Images.io = Dispatchers.Unconfined }
    @After fun emptyTrip() = runBlocking { store.trip.first().saved.forEach { store.toggle(it) }; store.setRemind(false); store.setLead(14) }

    private fun start(day: String = "2026-12-27", trip: Boolean = false) =
        rule.setContent { CompositionLocalProvider(LocalToday provides LocalDate.parse(day)) { AppUi(catalog, store, trip) } }
    private fun shot(name: String) { rule.waitForIdle(); rule.onRoot().captureRoboImage("screens/$name.png") }
    private fun text(t: String) = rule.onNodeWithText(t)
    private fun icon(t: String) = rule.onNodeWithContentDescription(t)
    private fun lastLink() = shadowOf(rule.activity).nextStartedActivity
    private fun save(vararg names: String) = runBlocking { names.forEach { n -> store.toggle(catalog.places.first { it.short == n }.id) } }

    @Test fun opensOnThisMonth() {
        start(); text("December").assertIsDisplayed(); text("Snow country").assertIsDisplayed(); shot("01-seasons-winter")
        rule.onNodeWithTag("seasons").performScrollToNode(hasText("Photographed in December")); shot("02-seasons-photos")
    }

    @Test fun pickingAMonthChangesTheSeason() {
        start("2027-04-02"); rule.onAllNodesWithText("April")[0].assertIsDisplayed(); text("Cherry blossom").assertIsDisplayed()
        rule.onAllNodesWithText("Usually on now").assertCountEquals(1); shot("03-seasons-spring")
        icon("June").performClick(); text("Hydrangeas").assertIsDisplayed(); shot("04-seasons-summer")
    }

    @Test fun aQuietMonthSaysWhatComesNext() { start("2027-09-10"); text("See red kochia").assertIsDisplayed(); shot("05-seasons-quiet") }

    @Test fun autumn() { start("2027-11-10"); text("Autumn leaves").assertIsDisplayed(); shot("06-seasons-autumn") }

    @Test fun fromASeasonToAPlaceToTheTripList() {
        start("2027-03-28"); text("Cherry blossom").performClick(); text("Where").assertExists(); shot("07-moment")
        val p = catalog.placesOf(catalog.moments.first { it.key == "sakura" }).first()
        text(p.short).performClick(); text("When to go").assertExists(); shot("08-place")
        text("Save to trip").performClick(); rule.waitUntil { rule.onAllNodesWithText("Saved to trip").fetchSemanticsNodes().isNotEmpty() }
        text("Directions").performClick(); assertTrue(lastLink().dataString!!.startsWith("https://www.google.com/maps/dir/"))
        icon("Back").performClick(); icon("Back").performClick(); text("Trip").performClick()
        text(p.short).assertIsDisplayed()
        icon("Remove ${p.short} from trip list").performClick(); rule.waitUntil { rule.onAllNodesWithText(p.short).fetchSemanticsNodes().isEmpty() }
        text("Find places on the map").assertIsDisplayed()
    }

    @Test fun photosSwipeAndFollow() {
        start("2026-12-27"); val first = catalog.photosIn(12)
        rule.onNodeWithTag("seasons").performScrollToNode(hasText("Photographed in December"))
        icon(first[0].describe(null)).performClick(); text("1 of ${first.size}", true).assertExists(); shot("09-photo")
        rule.onRoot().performTouchInput { swipeLeft() }; text("2 of ${first.size}", true).assertExists()
        text("Follow").performClick(); assertEquals("https://www.instagram.com/lim.karhong/", lastLink().dataString)
        icon("Close photo").performClick(); text("Photographed in December").assertExists()
    }
    private fun text(t: String, part: Boolean) = rule.onNodeWithText(t, substring = part)

    @Test fun mapShowsPlacesOfASeason() {
        start(); text("Map").performClick(); text("places. Tap a photo", true).assertExists(); shot("10-map")
        text("Autumn").performClick(); icon("Zoom in").performClick(); shot("11-map-autumn")
        val pin = rule.onAllNodes(androidx.compose.ui.test.hasContentDescription("more places", substring = true))
        pin[0].performClick(); shot("12-map-open"); rule.onAllNodes(hasText("Saved")).assertCountEquals(0)
    }

    @Test fun emptyTrip_() { start(); text("Trip").performClick(); text("Find places on the map").assertIsDisplayed(); shot("13-trip-empty") }

    @Test fun tripWithReminders() {
        shadowOf(rule.activity.application).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        androidx.work.testing.WorkManagerTestInitHelper.initializeTestWorkManager(context)
        save("Himeji Castle", "Kiyomizu-dera", "Hill of the Buddha", "Hitachi Seaside Park")
        start(trip = true); text("Remind me before a season starts").performClick(); rule.waitUntil { rule.onAllNodesWithText("2 weeks").fetchSemanticsNodes().isNotEmpty() }
        text("1 month").performClick(); rule.waitForIdle(); shot("14-trip")
        assertEquals(30, runBlocking { store.trip.first().lead })
        assertEquals(1, androidx.work.WorkManager.getInstance(context).getWorkInfosForUniqueWork("season-reminders").get().size)
        icon("Share trip list").performClick(); assertEquals(Intent.ACTION_CHOOSER, lastLink().action)
    }

    @Test fun remindersExplainMissingPermission() {
        androidx.work.testing.WorkManagerTestInitHelper.initializeTestWorkManager(context)
        save("Himeji Castle"); runBlocking { store.setRemind(true) }
        start(trip = true); text("Turn on notifications").assertIsDisplayed(); shot("15-trip-no-permission")
    }

    @Test fun about() {
        start(); rule.onNodeWithTag("seasons").performScrollToNode(hasText("About this app and its dates"))
        text("About this app and its dates").performClick(); text("Your data").performScrollTo(); shot("16-about")
    }

    @Test @Config(qualifiers = "w411dp-h891dp-night-420dpi") fun dark() { start(); shot("17-dark-seasons"); text("Map").performClick(); shot("18-dark-map") }
    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi", fontScale = 1.6f) fun smallPhoneLargeText() { start("2027-04-02"); shot("19-large-text"); text("Map").performClick(); shot("20-large-text-map") }
    @Test @Config(qualifiers = "w891dp-h411dp-land-420dpi") fun sideways() { start(); shot("21-sideways"); text("Map").performClick(); shot("22-sideways-map") }
    @Test @Config(qualifiers = "w800dp-h1280dp-xhdpi") fun tablet() { start("2027-04-02"); shot("23-tablet"); text("Cherry blossom").performClick(); shot("24-tablet-moment") }

    @Test fun everyPlaceOpens() {
        val shown = androidx.compose.runtime.mutableStateOf(catalog.places.first())
        rule.setContent { SeasonTheme(Season.WINTER) { PlaceScreen(catalog, shown.value, false, {}, {}, {}, {}) } }
        catalog.places.forEach { shown.value = it; rule.onAllNodesWithText(it.short)[0].assertIsDisplayed() }
    }

    /** Google Play wants pictures no longer than twice their width, so these are 9:16. */
    @Test @Config(qualifiers = "w411dp-h731dp-420dpi") fun storePictures() {
        fun store(name: String) { rule.waitForIdle(); rule.onRoot().captureRoboImage("../store/$name.png") }
        save("Himeji Castle", "Kiyomizu-dera", "Hill of the Buddha", "Hitachi Seaside Park")
        start("2027-04-02"); store("phone-1-seasons")
        text("Cherry blossom").performClick(); store("phone-2-cherry-blossom")
        icon("Back").performClick(); text("Map").performClick(); store("phone-3-map")
        text("Trip").performClick(); store("phone-4-trip")
        text("Kiyomizu-dera").performClick(); store("phone-5-place")
        icon("Back").performClick(); text("Seasons").performClick(); icon("September").performClick(); icon("November").performClick(); store("phone-6-autumn")
    }
}

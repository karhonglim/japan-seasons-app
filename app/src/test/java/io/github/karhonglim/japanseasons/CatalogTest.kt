package io.github.karhonglim.japanseasons

import android.app.NotificationManager
import android.content.Context
import android.graphics.BitmapFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class CatalogTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val catalog = Catalog.get(context)
    private val himeji = catalog.places.first { it.short == "Himeji Castle" }
    private val sakura = catalog.moments.first { it.key == "sakura" }
    private val day = LocalDate.parse("2027-03-10")   // ten days before the sakura window
    private val sakuraPlaces = catalog.placesOf(sakura)

    @Test fun everyPhotoAndThumbnailCanBeRead() {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        catalog.photos.forEach { p -> listOf(p.full, p.thumb).forEach { f ->
            context.assets.open(f).use { BitmapFactory.decodeStream(it, null, o) }; assertTrue(f, o.outWidth > 100)
        } }
    }

    @Test fun nothingPointsAtSomethingMissing() {
        catalog.photos.forEach { p -> if (p.place != null) assertNotNull(p.id, catalog.place(p.place)) }
        catalog.places.forEach { assertTrue(it.name, catalog.photosOf(it.id).isNotEmpty()) }
        catalog.moments.forEach { m -> assertEquals(m.key, m.photoIds.size, catalog.photosOf(m).size); assertTrue(m.key, catalog.placesOf(m).isNotEmpty()) }
        (1..12).forEach { assertTrue("month $it", catalog.photosIn(it).isNotEmpty()) }
    }

    @Test fun placesAreInsideJapan() = catalog.places.filter { it.lat != null }.forEach { assertTrue(it.name, it.lat!! in 30.0..45.6 && it.lon!! in 128.0..146.0) }

    @Test fun clustersKeepEveryPlaceOnce() {
        val pins = catalog.places.filter { it.lat != null }.map(::Pin)
        listOf(1f, 10f, 60f).forEach { gap -> assertEquals(pins.map { it.place.id }.sorted(), cluster(pins, gap).flatMap { c -> c.pins.map { it.place.id } }.sorted()) }
    }

    @Test fun remindsOnlyForSavedPlacesInTime() {
        val id = sakuraPlaces.first().id
        assertEquals(listOf("sakura"), dueReminders(catalog, setOf(id), 14, emptySet(), day).map { it.moment.key })
        assertTrue(dueReminders(catalog, setOf(id), 7, emptySet(), day).isEmpty())
        assertTrue(dueReminders(catalog, emptySet(), 14, emptySet(), day).isEmpty())
        assertTrue(dueReminders(catalog, setOf(id), 14, setOf("sakura-2027"), day).isEmpty())
        assertEquals(1, dueReminders(catalog, setOf(id), 14, setOf("sakura-2026"), day).size)
    }

    @Test fun reminderWords() {
        val r = Reminder(sakura, LocalDate.parse("2027-03-20"), sakuraPlaces.take(5))
        assertEquals("Cherry blossom usually starts in 10 days", Reminders.title(r, day))
        assertTrue(Reminders.text(r), Reminders.text(r).startsWith("Around 20 March. On your trip list: ") && "and 3 more" in Reminders.text(r))
    }

    @Test fun workerNotifiesOnceAndRemembers() = runBlocking {
        shadowOf(context as android.app.Application).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        val nm = shadowOf(context.getSystemService(NotificationManager::class.java)); val store = Store(context)
        // whatever the real date: the season that starts next, with a lead of a whole year
        val next = catalog.moments.minBy { it.window.daysUntilStart(LocalDate.now()) }
        val place = catalog.placesOf(next).first(); store.toggle(place.id); store.setLead(366)
        suspend fun run() = assertEquals(ListenableWorker.Result.success(), TestListenableWorkerBuilder<ReminderWorker>(context).build().doWork())
        run(); assertEquals("reminders are off", 0, nm.size())
        store.setRemind(true); run()
        val n = nm.size(); assertEquals(catalog.momentsOf(place.id).size, n)
        assertEquals(n, store.trip.first().sent.size)
        nm.setNotificationsEnabled(true); context.getSystemService(NotificationManager::class.java).cancelAll(); run()
        assertEquals("not announced twice", 0, nm.size())
        store.toggle(place.id); store.setRemind(false)
    }

    @Test fun tripStartsWithTheSoonestSeason() {
        val winter = LocalDate.parse("2026-12-27")
        val snow = catalog.placesOf(catalog.moments.first { it.key == "snow" }).first()
        val kochia = catalog.placesOf(catalog.moments.first { it.key == "kochia" }).first()
        val spring = sakuraPlaces.first { catalog.momentsOf(it.id).size == 1 }
        assertEquals(listOf(snow, spring).map { it.id }, tripOrder(catalog, setOf(spring.id, snow.id), winter).map { it.id })
        assertNotNull(nextUp(catalog, kochia, winter)); assertEquals("Snow country, usually on now", nextUp(catalog, snow, winter))
    }

    @Test fun sharedListNamesThePlaces() = assertTrue(himeji.name in shareText(listOf(himeji)) && "@lim.karhong" in shareText(listOf(himeji)))
}

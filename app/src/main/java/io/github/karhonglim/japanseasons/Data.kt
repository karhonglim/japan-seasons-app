package io.github.karhonglim.japanseasons

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** Everything the app shows, read once from assets/data.json (written by tools/import_site.py). */
data class Photo(
    val id: String, val place: String?, val date: LocalDate?, val month: Int, val color: Long,
    val caption: String, val alt: String, val shot: String, val score: Double,
) {
    val full get() = "photos/$id.webp"
    val thumb get() = "thumbs/$id.webp"
}

data class Place(
    val id: String, val name: String, val pref: String, val lat: Double?, val lon: Double?,
    val whenToGo: String?, val how: String?, val know: String?, val sources: List<String>, val checked: String?,
) {
    /** "Senso-ji, Asakusa, Tokyo" -> "Senso-ji" and "Asakusa, Tokyo" */
    val short = name.substringBefore(",")
    val rest = name.substringAfter(", ", pref)
}

data class Moment(
    val key: String, val name: String, val season: Season, val window: Window,
    val whenText: String, val line: String, val photoIds: List<String>,
)

data class Area(val name: String, val kanji: String, val prefs: List<String>)

class Catalog(val photos: List<Photo>, val places: List<Place>, val moments: List<Moment>, val areas: List<Area>, val land: String) {
    private val photoById = photos.associateBy { it.id }
    private val placeById = places.associateBy { it.id }
    private val byPlace = photos.filter { it.place != null }.groupBy { it.place!! }
        .mapValues { (_, l) -> l.sortedByDescending { it.score } }
    private val momentsByPlace: Map<String, List<Moment>> =
        places.associate { p -> p.id to moments.filter { m -> m.photoIds.any { photoById[it]?.place == p.id } } }

    fun photo(id: String) = photoById[id]
    fun place(id: String?) = placeById[id]
    fun photosOf(place: String) = byPlace[place].orEmpty()
    fun momentsOf(place: String) = momentsByPlace[place].orEmpty()
    fun photosOf(m: Moment) = m.photoIds.mapNotNull(photoById::get)
    fun placesOf(m: Moment) = photosOf(m).mapNotNull { place(it.place) }.distinct()
    fun photosIn(month: Int) = photos.filter { it.month == month }.sortedByDescending { it.score }
    fun areaOf(p: Place) = areas.firstOrNull { p.pref in it.prefs }

    companion object {
        @Volatile private var cached: Catalog? = null
        fun get(context: Context): Catalog = cached ?: synchronized(this) {
            cached ?: parse(context.assets.open("data.json").bufferedReader().use { it.readText() }).also { cached = it }
        }

        fun parse(text: String): Catalog {
            val d = JSONObject(text)
            return Catalog(
                photos = d.getJSONArray("photos").objects().map {
                    Photo(it.getString("id"), it.str("place"), it.str("date")?.let(LocalDate::parse), it.getInt("month"),
                        0xFF000000 or it.getString("color").drop(1).toLong(16), it.getString("cap"), it.getString("alt"),
                        it.getString("shot"), it.getDouble("score"))
                },
                places = d.getJSONArray("places").objects().map {
                    val at = it.optJSONArray("at")
                    Place(it.getString("id"), it.getString("name"), it.getString("pref"), at?.getDouble(0), at?.getDouble(1),
                        it.str("when"), it.str("how"), it.str("know"), it.optJSONArray("src")?.strings().orEmpty(), it.str("checked"))
                },
                moments = d.getJSONArray("moments").objects().map {
                    Moment(it.getString("key"), it.getString("name"), Season.valueOf(it.getString("season").uppercase()),
                        Window.parse(it.getString("from"), it.getString("to")), it.getString("when"), it.getString("line"),
                        it.getJSONArray("ids").strings())
                },
                areas = d.getJSONArray("areas").objects().map {
                    Area(it.getString("name"), it.getString("kanji"), it.getJSONArray("prefs").strings())
                },
                land = d.getString("land"),
            )
        }

        private fun JSONArray.objects() = List(length()) { getJSONObject(it) }
        private fun JSONArray.strings() = List(length()) { getString(it) }
        private fun JSONObject.str(k: String) = if (isNull(k)) null else getString(k).ifEmpty { null }
    }
}

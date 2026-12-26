package io.github.karhonglim.japanseasons

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

private fun Context.open(url: String) = try {
    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
} catch (_: ActivityNotFoundException) {
    Toast.makeText(this, "No app on this phone can open the link", Toast.LENGTH_LONG).show()
}

fun Context.followOnInstagram() = open("https://www.instagram.com/lim.karhong/")
fun Context.openSite() = open("https://karhonglim.github.io/scenery-of-japan/?ref=app")
fun Context.openSource(url: String) = open(url)
fun Context.directions(p: Place) = open("https://www.google.com/maps/dir/?api=1&destination=" + Uri.encode("${p.name}, Japan"))

fun shareText(places: List<Place>) = "My Japan trip list\n\n" + places.joinToString("\n\n") { p ->
    p.name + (p.whenToGo?.let { "\n$it" } ?: "")
} + "\n\nFrom Scenery of Japan by @lim.karhong"

fun Context.shareTrip(places: List<Place>) =
    startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText(places)), null))

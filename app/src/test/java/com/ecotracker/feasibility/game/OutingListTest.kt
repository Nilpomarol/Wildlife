package com.wildlife.feasibility.game

import android.content.Context
import android.icu.text.ListFormatter
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.WildlifeDatabase
import com.wildlife.feasibility.data.hasExactPlace
import java.io.File
import java.util.Locale
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeNotNull
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Writes the outings of a real user as plain text, to review the rules before there are screens.
 * Skipped unless `WILDLIFE_DATABASE` is the path of a `wildlife.db` copied from a phone. The list
 * is private: it goes to `app/build/outings.txt`, which is never committed.
 */
@RunWith(AndroidJUnit4::class)
class OutingListTest {
    @Test
    fun `writes the outings of a copied database`() = runBlocking {
        val source = System.getenv("WILDLIFE_DATABASE")
        assumeNotNull(source)
        val context = ApplicationProvider.getApplicationContext<Context>()
        // The newest data may still be in the file next to it.
        listOf("", "-wal").map { File(source!! + it) to context.getDatabasePath(WildlifeDatabase.NAME + it) }
            .filter { (from) -> from.exists() }
            .forEach { (from, to) -> from.copyTo(to, overwrite = true) }
        val database = WildlifeDatabase.open(context)
        val observations = database.dao().observeObservations().first()
        val names = database.dao().observePlaceNames().first().associateBy { it.key }
        val hidden = database.dao().observeHiddenFromMap().first().toSet()
        database.close()

        val catalogue = Catalogue(context)
        val content = catalogue.gameContent()
        val home = findHome(observations)
        val outings = findOutings(observations, home)
        val format = ListFormatter.getInstance(Locale("ca"))
        fun line(outing: Outing): String {
            val sightings = outing.sightings
            val places = outingPlaces(outing, names, hidden)
                .ifEmpty { sightings.mapNotNull(content::regionOf).distinct().map { "(${catalogue.regionNames[it]})" } }
                .ifEmpty { listOf("(lloc desconegut)") }
            val days = if (outing.firstDay == outing.lastDay) "${outing.firstDay}" else "${outing.firstDay} – ${outing.lastDay}"
            val approximate = sightings.count { !it.hasExactPlace }
            return "$days  ${format.format(places)}: ${sightings.size} trobades, " +
                "${sightings.mapNotNull(content::collectionTaxon).distinct().size} espècies o grups" +
                (if (approximate > 0) ", $approximate amb el lloc amagat o aproximat" else "")
        }

        val (trips, others) = outings.partition { it.isTrip }
        val (daysAway, close) = others.partition { it.away }
        val large = close.filter { it.sightings.size >= 3 }
        File("build/outings.txt").writeText(
            buildString {
                val homeName = home?.let { at ->
                    observations.filter { it.hasExactPlace }
                        .minBy { Math.hypot(it.latitude!! - at.latitude, it.longitude!! - at.longitude) }
                        .let { outingPlaces(Outing(listOf(it), false), names) }.firstOrNull() ?: "sense nom"
                }
                appendLine("${observations.size} trobades, ${observations.count { it.observedOn == null }} sense data")
                appendLine("Casa: ${homeName ?: "encara no se sap"}")
                for ((title, list) in listOf(
                    "VIATGES" to trips, "DIES LLUNY DE CASA" to daysAway,
                    "PROP DE CASA, AMB 3 TROBADES O MÉS" to large, "PROP DE CASA, AMB MENYS DE 3" to close - large.toSet(),
                )) {
                    appendLine("\n$title (${list.size})")
                    list.forEach { appendLine(line(it)) }
                }
            },
        )
    }
}

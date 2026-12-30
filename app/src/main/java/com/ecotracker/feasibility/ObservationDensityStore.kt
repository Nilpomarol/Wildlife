package com.wildlife.feasibility

import android.content.Context
import java.io.File
import java.io.IOException
import java.time.Instant
import java.time.ZoneOffset
import kotlin.math.PI
import kotlin.math.asinh
import kotlin.math.ceil
import kotlin.math.tan
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** How many observations there are in the square around this place. */
data class ObservationDensityCell(val latitude: Double, val longitude: Double, val count: Int)

/** The part of the world to ask about, in whole degrees. */
data class GeoBounds(val west: Int, val south: Int, val east: Int, val north: Int)

/**
 * Where other people see a species, for the map of its page: every public confirmed observation, or
 * the ones of the past year. iNaturalist counts them itself, in the squares of its own maps, so it is
 * as little to download for a common species as for a rare one. Identifiers are discarded before
 * anything reaches disk, and every answer stays on the phone.
 */
class ObservationDensityStore internal constructor(
    context: Context,
    private val http: ReadOnlyHttpClient = ReadOnlyHttpClient(),
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val files = context.applicationContext.filesDir
    private val root = File(files, DIRECTORY)

    /**
     * What iNaturalist says, or what is stored when it is recent or there is no connection. It takes
     * about a second for each tile that is not on the phone. Not on the main thread.
     *
     * @return the squares in [bounds] and some around them. Empty when nobody has seen it there, null
     * when it is not known.
     */
    suspend fun load(taxonId: Long, bounds: GeoBounds, pastYear: Boolean): List<ObservationDensityCell>? {
        File(files, OLD_DIRECTORY).deleteRecursively()
        val clearedBefore = cleared
        var connected = true
        return tiles(bounds).flatMap { tile ->
            currentCoroutineContext().ensureActive()
            val file = file(taxonId, tile, pastYear)
            val stored = read(file)
            if (stored != null && (!connected || clock() - file.lastModified() in 0..MAX_AGE_MS)) return@flatMap stored
            try {
                fetch(taxonId, tile, pastYear).also { write(file, it, clearedBefore) }
            } catch (_: IOException) {
                connected = false
                stored ?: return null
            }
        }
    }

    /** What is on the phone, however old. Null when a part is missing. */
    fun stored(taxonId: Long, bounds: GeoBounds, pastYear: Boolean): List<ObservationDensityCell>? =
        tiles(bounds).flatMap { read(file(taxonId, it, pastYear)) ?: return null }

    fun clear() = synchronized(LOCK) {
        cleared++
        root.deleteRecursively() and File(files, OLD_DIRECTORY).deleteRecursively()
    }

    private fun fetch(taxonId: Long, tile: Tile, pastYear: Boolean): List<ObservationDensityCell> {
        val response = http.getJson(
            urlWithParameters(
                with(tile) { "https://api.inaturalist.org/v1/grid/$zoom/$x/$y.grid.json" },
                mapOf("taxon_id" to taxonId.toString(), "mappable" to "true", "quality_grade" to "research") +
                    if (pastYear) mapOf("d1" to today().minusYears(1).toString()) else emptyMap(),
            ),
            REQUEST_POLICY,
        )
        val squares = response.optJSONObject("data") ?: throw IOException("No squares")
        return squares.keys().asSequence().mapNotNull(squares::optJSONObject)
            .map { ObservationDensityCell(it.optDouble("latitude"), it.optDouble("longitude"), it.optInt("cellCount")) }
            .filter { it.latitude in -90.0..90.0 && it.longitude in -180.0..180.0 && it.count > 0 }
            .toList()
    }

    private fun today() = Instant.ofEpochMilli(clock()).atZone(ZoneOffset.UTC).toLocalDate()

    private fun file(taxonId: Long, tile: Tile, pastYear: Boolean) =
        with(tile) { File(root, "taxon-$taxonId-$zoom-$x-$y${if (pastYear) "-year" else ""}.txt") }

    /** One line of three numbers for each cell. */
    private fun read(file: File): List<ObservationDensityCell>? = runCatching {
        file.readLines().filter(String::isNotEmpty).map { line ->
            val (latitude, longitude, count) = line.split(' ')
            ObservationDensityCell(latitude.toDouble(), longitude.toDouble(), count.toInt())
        }
    }.getOrNull()

    /** Not when the user has deleted everything in the meantime. */
    private fun write(file: File, cells: List<ObservationDensityCell>, clearedBefore: Int) = synchronized(LOCK) {
        if (cleared != clearedBefore) return@synchronized
        root.mkdirs()
        file.writeText(cells.joinToString("\n") { "${it.latitude} ${it.longitude} ${it.count}" })
        file.setLastModified(clock())
    }

    /** A square of the maps of iNaturalist, which has 32 by 32 of the squares that are counted. */
    internal data class Tile(val zoom: Int, val x: Int, val y: Int)

    companion object {
        private val LOCK = Any()
        @Volatile private var cleared = 0
        private const val DIRECTORY = "observation_density_v2"
        private const val OLD_DIRECTORY = "observation_density_v1"
        private const val MAX_AGE_MS = 30L * 24L * 60L * 60L * 1_000L
        /** Its squares are about 50 km in Europe and 80 at the equator. */
        private const val CLOSEST = 4
        /** ponytail: a region over the date line gets bigger squares; ask for its two sides apart when one has an album. */
        private const val MOST_TILES = 12
        private val REQUEST_POLICY = ReadOnlyRequestPolicy(
            serviceName = "iNaturalist observation density",
            userAgent = WildlifeNetworkIdentity.BIOLOGICAL_DATA_USER_AGENT,
            rateLimitKey = "api.inaturalist.org",
            minimumIntervalMs = 1_100L,
            readTimeoutMs = 15_000,
            maxResponseBytes = 1L * 1024L * 1024L,
        )

        /** The ones that cover [bounds], as close as they can be without being too many. */
        internal fun tiles(bounds: GeoBounds): List<Tile> = (CLOSEST downTo 0).firstNotNullOf { zoom ->
            val side = 1 shl zoom
            fun x(longitude: Int) = (longitude + 180) / 360.0 * side
            fun y(latitude: Int) =
                (1 - asinh(tan(latitude.coerceIn(-85, 85) * PI / 180)) / PI) / 2 * side
            val across = x(bounds.west).toInt()..(ceil(x(bounds.east)).toInt() - 1)
            val down = y(bounds.north).toInt()..(ceil(y(bounds.south)).toInt() - 1)
            across.flatMap { x -> down.map { y -> Tile(zoom, x, y) } }.takeIf { it.size <= MOST_TILES }
        }
    }
}

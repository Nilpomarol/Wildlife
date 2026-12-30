package com.wildlife.feasibility

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Build
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asinh
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.sinh
import kotlin.math.tan
import kotlin.math.tanh
import okhttp3.Cache
import okhttp3.CacheControl
import okhttp3.Dispatcher
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONObject

/** What a square of the map has: land, water, parks and names, or the shadows of the mountains. */
enum class TileKind(val path: String) { VECTOR("vector"), SHADE("shade") }

data class MapTile(val kind: TileKind, val zoom: Int, val x: Int, val y: Int)

/**
 * The squares of every map. The app carries the whole world down to [WORLD_ZOOM]. Closer ones come
 * from the phone when they were saved, or else from OpenFreeMap and the open terrain tiles of
 * Amazon. A square that cannot be had is an error, and then the map enlarges the one above it.
 *
 * The map library asks for addresses under [ADDRESS], which exists nowhere: [client] answers them.
 */
class MapTiles internal constructor(private val context: Context) {
    private val saved = File(context.noBackupFilesDir, "map")
    private val packs = TileKind.entries.associateWith { kind -> lazy { Pack(context, "map/${kind.path}.tiles") } }

    /** The only one that goes to the internet. It keeps what was seen, in case there is none later. */
    private val network = OkHttpClient.Builder()
        .cache(Cache(File(context.cacheDir, "map"), SEEN_BYTES))
        .addNetworkInterceptor { chain ->
            val response = chain.proceed(chain.request().newBuilder().header("User-Agent", WildlifeNetworkIdentity.MAP_USER_AGENT).build())
            // The address of a square changes with its contents. The one that gives the addresses does not.
            if (chain.request().url.toString() == PLANET || !response.isSuccessful) response
            else response.newBuilder().header("Cache-Control", "max-age=31536000").removeHeader("Pragma").build()
        }
        .build()

    @Volatile private var address: String? = null

    /** For the map library. It never leaves the phone by itself. */
    val client: OkHttpClient = OkHttpClient.Builder()
        // OpenFreeMap allows four at a time.
        .dispatcher(Dispatcher().apply { maxRequestsPerHost = 4 })
        .addInterceptor { answer(it) }
        .build()

    private fun answer(chain: Interceptor.Chain): Response {
        val path = chain.request().url.pathSegments
        val body = when (path.first()) {
            "glyphs" -> asset("map/glyphs/${path[1]}/${path[2]}")
            "atlas" -> asset("atlas/${path[1]}")
            else -> read(MapTile(TileKind.entries.first { it.path == path[0] }, path[1].toInt(), path[2].toInt(), path[3].toInt()))
        }
        return Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).message("")
            .code(if (body.isEmpty()) 204 else 200)
            .body(body.toResponseBody("application/octet-stream".toMediaType()))
            .build()
    }

    /** Nothing for letters that the app does not have. */
    private fun asset(path: String) = try {
        context.assets.open(path).use { it.readBytes() }
    } catch (_: IOException) {
        ByteArray(0)
    }

    /** Empty when there is nothing in that square, such as the shadows of the sea. */
    @Throws(IOException::class)
    fun read(tile: MapTile): ByteArray {
        val bytes = when {
            tile.zoom <= WORLD_ZOOM -> packs.getValue(tile.kind).value.read(tile)
            file(tile).exists() -> file(tile).readBytes()
            else -> return download(tile)
        }
        return if (tile.kind == TileKind.VECTOR && bytes.isNotEmpty()) GZIPInputStream(ByteArrayInputStream(bytes)).use { it.readBytes() } else bytes
    }

    fun isSaved(tile: MapTile) = tile.zoom <= WORLD_ZOOM || file(tile).exists()

    /** Keeps a square until [clear]. */
    @Throws(IOException::class)
    fun save(tile: MapTile) {
        val bytes = download(tile)
        val target = file(tile)
        target.parentFile?.mkdirs()
        // With another name until it is whole.
        val part = File(target.path + ".part")
        part.outputStream().use { out ->
            if (tile.kind == TileKind.VECTOR && bytes.isNotEmpty()) GZIPOutputStream(out).use { it.write(bytes) } else out.write(bytes)
        }
        if (!part.renameTo(target)) throw IOException("A map square could not be stored.")
    }

    /** They say where the user has been. */
    fun clear(): Boolean {
        runCatching { network.cache?.evictAll() }
        return saved.deleteRecursively()
    }

    private fun file(tile: MapTile) = File(saved, "${tile.kind.path}/${tile.zoom}/${tile.x}/${tile.y}")

    private fun download(tile: MapTile): ByteArray = when (tile.kind) {
        TileKind.VECTOR -> get(
            vectorAddress().replace("{z}", "${tile.zoom}").replace("{x}", "${tile.x}").replace("{y}", "${tile.y}"),
        )
        TileKind.SHADE -> shaded(get("$TERRAIN/${tile.zoom}/${tile.x}/${tile.y}.png"), tile)
    }

    /** The planet has a new address every week, and the old ones stop working after a while. */
    private fun vectorAddress(): String = address ?: synchronized(this) {
        address ?: JSONObject(String(get(PLANET))).getJSONArray("tiles").getString(0).also { address = it }
    }

    private fun get(url: String): ByteArray = try {
        get(Request.Builder().url(url).build())
    } catch (_: IOException) {
        // What was seen another day.
        get(Request.Builder().url(url).cacheControl(CacheControl.FORCE_CACHE).build())
    }

    private fun get(request: Request): ByteArray = network.newCall(request).execute().use { response ->
        when {
            response.code == 204 -> ByteArray(0)
            !response.isSuccessful -> throw IOException("The map returned HTTP ${response.code}")
            else -> response.body!!.bytes()
        }
    }

    companion object {
        /** `tools/generate_world_map.py` prepares the squares down to here. */
        const val WORLD_ZOOM = 6
        /** The closest ones there are. The map enlarges them a little. */
        const val CLOSEST_ZOOM = 9
        const val ADDRESS = "https://map.invalid"
        private const val PLANET = "https://tiles.openfreemap.org/planet"
        private const val TERRAIN = "https://s3.amazonaws.com/elevation-tiles-prod/terrarium"
        private const val SEEN_BYTES = 100L * 1024 * 1024

        @Volatile private var instance: MapTiles? = null

        fun get(context: Context): MapTiles = instance ?: synchronized(this) {
            instance ?: MapTiles(context.applicationContext).also { instance = it }
        }

        /** The squares with everything up to [AROUND_KM] from a place that the app does not carry. */
        fun around(longitude: Double, latitude: Double): List<MapTile> {
            val high = AROUND_KM / KM_PER_DEGREE
            val wide = high / cos(latitude * PI / 180).coerceAtLeast(0.1)
            return (WORLD_ZOOM + 1..CLOSEST_ZOOM).flatMap { zoom ->
                val side = 1 shl zoom
                fun column(degrees: Double) = ((degrees + 180) / 360 * side).toInt()
                val rows = row(latitude + high, side)..row(latitude - high, side)
                (column(longitude - wide)..column(longitude + wide)).flatMap { x ->
                    rows.flatMap { y -> TileKind.entries.map { MapTile(it, zoom, x.mod(side), y) } }
                }
            }
        }

        private fun row(latitude: Double, side: Int): Int {
            val angle = latitude.coerceIn(-85.0, 85.0) * PI / 180
            return ((1 - asinh(tan(angle)) / PI) / 2 * side).toInt().coerceIn(0, side - 1)
        }

        private const val AROUND_KM = 50.0
        private const val KM_PER_DEGREE = 111.3
    }
}

/** A file of the app with many squares: where each one begins, and then all of them. */
private class Pack(context: Context, name: String) {
    private val file = context.assets.openFd(name)
    // Each read says where it begins, so several can read at the same time.
    private val channel: FileChannel = FileInputStream(file.fileDescriptor).channel

    fun read(tile: MapTile): ByteArray {
        val index = ((1L shl 2 * tile.zoom) - 1) / 3 + tile.y.toLong() * (1L shl tile.zoom) + tile.x
        val ends = bytes(index * Int.SIZE_BYTES, 2 * Int.SIZE_BYTES)
        val from = ends.getInt(0)
        return bytes(from.toLong(), ends.getInt(Int.SIZE_BYTES) - from).array()
    }

    private fun bytes(from: Long, size: Int): ByteBuffer {
        val buffer = ByteBuffer.allocate(size)
        while (buffer.hasRemaining()) {
            if (channel.read(buffer, file.startOffset + from + buffer.position()) < 0) throw IOException("The world map is cut.")
        }
        return buffer
    }
}

/** The shadows of a square of heights, as `tools/generate_world_map.py` makes them for the world. */
private fun shaded(heights: ByteArray, tile: MapTile): ByteArray {
    val picture = BitmapFactory.decodeByteArray(heights, 0, heights.size) ?: throw IOException("Those heights cannot be read.")
    val size = picture.width
    val pixels = IntArray(size * size).also { picture.getPixels(it, 0, size, 0, 0, size, size) }
    val latitude = atan(sinh(PI * (1 - 2 * (tile.y + 0.5) / (1 shl tile.zoom))))
    val metres = 40_075_016 * cos(latitude) / (1 shl tile.zoom) / size
    val shadow = shade(FloatArray(pixels.size) { metersOf(pixels[it]) }, size, metres) ?: return ByteArray(0)
    val out = ByteArrayOutputStream()
    @Suppress("DEPRECATION")
    val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP
    Bitmap.createBitmap(shadow, size, size, Bitmap.Config.ARGB_8888).compress(format, 45, out)
    return out.toByteArray()
}

private fun metersOf(pixel: Int) = Color.red(pixel) * 256f + Color.green(pixel) + Color.blue(pixel) / 256f - 32_768f

/** Light from the north-west: white and black, more or less transparent. Null when all of it is sea. */
internal fun shade(heights: FloatArray, size: Int, metres: Double): IntArray? {
    if (heights.none { it > 0 }) return null
    return IntArray(heights.size) { i ->
        if (heights[i] <= 0) return@IntArray Color.TRANSPARENT
        val x = i % size
        val y = i / size
        val left = maxOf(x - 1, 0)
        val right = minOf(x + 1, size - 1)
        val above = maxOf(y - 1, 0)
        val below = minOf(y + 1, size - 1)
        val slope = ((heights[y * size + right] - heights[y * size + left]) / (right - left) +
            (heights[below * size + x] - heights[above * size + x]) / (below - above)) / metres
        val steep = tanh(slope * 4)
        Color.argb((abs(steep) * 150).toInt(), if (steep < 0) 0 else 255, if (steep < 0) 0 else 255, if (steep < 0) 0 else 255)
    }
}

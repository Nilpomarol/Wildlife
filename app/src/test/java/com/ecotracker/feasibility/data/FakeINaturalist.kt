package com.wildlife.feasibility.data

import com.wildlife.feasibility.ReadOnlyHttpClient
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.time.Instant
import org.json.JSONArray
import org.json.JSONObject

/** Answers the few v2 requests the app makes, with the same paging and filter rules. */
internal class FakeINaturalist {
    val users = mutableMapOf("robin" to 1L, "wren" to 2L)
    val observations = sortedMapOf<Long, JSONObject>()
    val species = mutableMapOf<Long, JSONObject>()
    val requests = mutableListOf<Map<String, String>>()

    /** Runs before each answer, so a test can fail or change something part-way through. */
    var beforeResponse: (requestNumber: Int) -> Unit = {}

    /** Overstates the total, as a lagging search index can. */
    var extraTotal = 0

    val api = ObservationApi(
        ReadOnlyHttpClient(connectionFactory = { Connection(it) }, clock = { 0L }, sleeper = {}),
    )

    fun put(id: Long, updatedAtMs: Long, userId: Long = 1L, edit: JSONObject.() -> Unit = {}) {
        observations[id] = JSONObject()
            .put("id", id)
            .put("uuid", "uuid-$id")
            .put("user_id", userId)
            .put("updated_at", Instant.ofEpochMilli(updatedAtMs).toString())
            .put("quality_grade", "needs_id")
            .apply(edit)
    }

    private fun answer(url: URL): JSONObject? {
        val query = url.query.orEmpty().split('&').filter(String::isNotEmpty).associate {
            val (key, value) = it.split('=', limit = 2)
            key to URLDecoder.decode(value, "UTF-8")
        }
        requests += query
        beforeResponse(requests.size)
        if ("/users/" in url.path) {
            val name = URLDecoder.decode(url.path.substringAfterLast('/'), "UTF-8")
            val user = users.entries
                .firstOrNull { it.key.equals(name, true) || it.value.toString() == name } ?: return null
            return page(1, listOf(JSONObject().put("id", user.value).put("login", user.key)))
        }
        if ("/taxa/" in url.path) {
            return url.path.substringAfterLast('/').split(',').mapNotNull { species[it.toLong()] }
                .takeIf { it.isNotEmpty() }?.let { page(it.size, it) }
        }
        val since = query["updated_since"]?.let { Instant.parse(it) } ?: Instant.MIN
        val matches = observations.values.filter {
            it.getLong("user_id") == query.getValue("user_id").toLong() &&
                it.getLong("id") > (query["id_above"]?.toLong() ?: 0L) &&
                Instant.parse(it.getString("updated_at")) >= since
        }
        return page(matches.size + extraTotal, matches.take(query.getValue("per_page").toInt()))
    }

    private fun page(total: Int, results: List<JSONObject>) =
        JSONObject().put("total_results", total).put("results", JSONArray(results))

    private inner class Connection(url: URL) : HttpURLConnection(url) {
        private val body by lazy { answer(url) }
        override fun getResponseCode(): Int = if (body == null) 404 else 200
        override fun getInputStream(): InputStream =
            ByteArrayInputStream((body ?: throw IOException("404")).toString().toByteArray())
        override fun connect() = Unit
        override fun disconnect() = Unit
        override fun usingProxy() = false
    }
}

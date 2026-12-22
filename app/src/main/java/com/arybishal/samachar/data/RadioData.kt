package com.arybishal.samachar.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

/** Nepal radio stations from the Radio Browser directory (community-maintained,
 *  streams play directly from each station's own server). */
object RadioData {
    data class Station(
        val uuid: String, val name: String, val streamUrl: String,
        val favicon: String?, val tags: String, val bitrate: Int, val votes: Int,
    )

    // Server discovery per Radio Browser docs: do not hard-code one mirror.
    // de1/fi1 returned by all.api.radio-browser.info on 2026-12-22.
    private val API_HOSTS = listOf(
        "https://de1.api.radio-browser.info",
        "https://fi1.api.radio-browser.info",
        "https://de2.api.radio-browser.info",
    )

    suspend fun fetchStations(): List<Station> = withContext(Dispatchers.IO) {
        for (host in API_HOSTS) {
            val raw = Net.get(
                "$host/json/stations/bycountrycodeexact/NP?hidebroken=true&order=votes&reverse=true",
                20000) ?: continue
            val list = parseStations(raw)
            if (list.isNotEmpty()) return@withContext list
        }
        emptyList()
    }

    fun parseStations(raw: String): List<Station> {
        return try {
            val arr = JSONArray(raw)
            val out = mutableListOf<Station>()
            val seenNames = mutableSetOf<String>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val name = o.optString("name").trim()
                val url = o.optString("url_resolved").ifBlank { o.optString("url") }.trim()
                // https only: Android cleartext policy blocks http streams.
                // Verified 2026-12-22: 157 NP stations, 150 https.
                if (name.isBlank() || !url.startsWith("https://")) continue
                val key = name.lowercase().replace(Regex("\\s+"), " ")
                if (!seenNames.add(key)) continue
                out.add(Station(
                    uuid = o.optString("stationuuid").ifBlank { url.hashCode().toString() },
                    name = name,
                    streamUrl = url,
                    favicon = o.optString("favicon").ifBlank { null },
                    tags = o.optString("tags"),
                    bitrate = o.optInt("bitrate"),
                    votes = o.optInt("votes"),
                ))
            }
            out.distinctBy { it.uuid }.sortedByDescending { it.votes }
        } catch (_: Exception) { emptyList() }
    }

    /** Radio Browser usage rule: report each play to the click counter. */
    suspend fun reportPlay(uuid: String) = withContext(Dispatchers.IO) {
        Net.get("https://de1.api.radio-browser.info/json/url/$uuid", 8000)
        Unit
    }
}

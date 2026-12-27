package com.arybishal.samachar.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest

/**
 * v2.0.2 player photos (user 2026-12-27: photo fetch हुनुपर्यो, player
 * fixed हुन्छ, data delete गर्नु पर्दैन fixed राखे भयो, future change
 * आए change गर्न मिल्यो).
 *
 * Root cause found live 2026-12-27: ESPN headshot hrefs
 * (a.espncdn.com/i/headshots/cricket/players/full/{id}.png) return
 * 404 for every Nepal player — photoUrl was set but never loaded.
 * Working source: Wikipedia pageimages (Wikimedia Commons photos),
 * verified live: Sandeep/Bhurtel/Paudel/Airee/Karan KC/Dev Khanal/
 * Ishan Pandey/Gulshan Jha + Indu Barma/Sita Rana Magar/Kajal
 * Shrestha/Bindu Rawal/Kabita Joshi/Kabita Kunwar/Rubina Chhetry
 * have photos; others honestly have none yet.
 *
 * Wrong-person guard: a photo is accepted ONLY when the Wikipedia
 * page description says Nepal/Nepali cricketer (Rashid Khan =
 * Afghan, Aasif Sheikh = Indian actor, Riya Sharma = actress are
 * rejected; disambiguated titles are tried too).
 *
 * Permanent cache: filesDir/player_photos/ — NOT cacheDir, so news
 * cache clear / morning refresh never delete photos. Re-checked
 * weekly: if the source URL changed, the file is replaced; if a
 * missing photo appears later, it is fetched then.
 */
object PlayerPhotos {
    private const val DIR = "player_photos"
    private const val INDEX = "index.json"
    private const val WEEK_MS = 7L * 24 * 3600_000L
    private const val MAX_BYTES = 2 * 1024 * 1024

    fun dir(context: Context): File = File(context.filesDir, DIR).apply { mkdirs() }

    private fun key(name: String): String =
        name.trim().lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')

    fun fileFor(context: Context, name: String): File? {
        val f = File(dir(context), key(name) + ".img")
        return if (f.exists() && f.length() > 0) f else null
    }

    data class Entry(val url: String, val checkedAt: Long, val hash: String)

    fun parseIndex(raw: String?): MutableMap<String, Entry> {
        val out = HashMap<String, Entry>()
        if (raw.isNullOrBlank()) return out
        return try {
            val root = JSONObject(raw)
            root.keys().forEach { k ->
                val o = root.optJSONObject(k) ?: return@forEach
                out[k] = Entry(o.optString("url"), o.optLong("checkedAt"),
                    o.optString("hash"))
            }
            out
        } catch (_: Exception) { out }
    }

    private fun saveIndex(context: Context, index: Map<String, Entry>) {
        try {
            val root = JSONObject()
            index.forEach { (k, e) ->
                root.put(k, JSONObject().put("url", e.url)
                    .put("checkedAt", e.checkedAt).put("hash", e.hash))
            }
            File(dir(context), INDEX).writeText(root.toString())
        } catch (_: Exception) { }
    }

    /** Title variants tried per player (disambiguation pages). */
    fun titleVariants(name: String): List<String> = listOf(
        name, "$name (cricketer)", "$name (Nepalese cricketer)",
        "$name (Nepali cricketer)")

    /**
     * Parse Wikipedia pageimages response -> player name to photo URL.
     * Accepted only if description mentions Nepal/Nepali (wrong-person
     * guard). Pure function, unit-tested.
     */
    fun parseWikiPhotos(raw: String?, names: List<String>): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val query = JSONObject(raw).optJSONObject("query") ?: return emptyMap()
            // map redirected/normalized titles back to requested titles
            val alias = HashMap<String, String>()
            query.optJSONArray("normalized")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    alias[o.optString("to")] = o.optString("from")
                }
            }
            query.optJSONArray("redirects")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    alias[o.optString("to")] = alias[o.optString("from")]
                        ?: o.optString("from")
                }
            }
            val out = HashMap<String, String>()
            val pages = query.optJSONObject("pages") ?: return emptyMap()
            pages.keys().forEach { pid ->
                val page = pages.optJSONObject(pid) ?: return@forEach
                val title = page.optString("title")
                val desc = page.optString("description")
                val thumb = page.optJSONObject("thumbnail")?.optString("source") ?: ""
                if (thumb.isBlank()) return@forEach
                if (!desc.contains("Nepal", true)) return@forEach // wrong person
                val requested = alias[title] ?: title
                val player = names.firstOrNull { n ->
                    titleVariants(n).any { it.equals(requested, true) } ||
                        title.equals(n, true) ||
                        // redirect to spelling variant, e.g. Gulsan->Gulshan Jha,
                        // Rubina Chhetri->Rubina Chhetry: surname must match
                        (requested.equals(n, true))
                } ?: return@forEach
                // strip tracking query, keep clean CDN URL
                out.putIfAbsent(player, thumb.substringBefore("?"))
            }
            out
        } catch (_: Exception) { emptyMap() }
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it) }

    /** HTTPS-only, public-host, capped image download. */
    private fun download(url: String): ByteArray? {
        var current = url
        repeat(4) {
            if (!current.startsWith("https://") ||
                !ArticleExtract.isSafePublicUrl(current)) return null
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(current).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 12000; readTimeout = 12000
                    setRequestProperty("User-Agent",
                        "Samachar/2.0.2 (Nepal news app; +https://github.com/arybishal/Samachar)")
                    instanceFollowRedirects = false
                }
                val code = conn.responseCode
                if (code in 300..399) {
                    val loc = conn.getHeaderField("Location") ?: return null
                    current = URL(URL(current), loc).toString()
                    if (current.startsWith("http://"))
                        current = "https://" + current.removePrefix("http://")
                } else if (code !in 200..299) return null
                else {
                    val bytes = conn.inputStream.use { input ->
                        val buf = java.io.ByteArrayOutputStream()
                        val chunk = ByteArray(32 * 1024)
                        while (true) {
                            val n = input.read(chunk)
                            if (n < 0) break
                            buf.write(chunk, 0, n)
                            if (buf.size() > MAX_BYTES) return null
                        }
                        buf.toByteArray()
                    }
                    // magic check: JPEG / PNG / WebP only
                    val ok = bytes.size > 100 && (
                        (bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte()) ||
                        (bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte()) ||
                        (bytes.size > 12 && String(bytes, 0, 4) == "RIFF" &&
                            String(bytes, 8, 4) == "WEBP"))
                    return if (ok) bytes else null
                }
            } catch (_: Exception) { return null } finally { conn?.disconnect() }
        }
        return null
    }

    /**
     * Ensure photos for [names] are in the permanent cache. Downloads
     * missing ones; re-checks weekly and replaces only if the source
     * URL changed. Returns true if any file changed (UI refresh).
     */
    suspend fun ensure(context: Context, names: List<String>): Boolean =
        withContext(Dispatchers.IO) {
            val unique = names.map { it.trim() }.filter { it.isNotBlank() }.distinct()
            if (unique.isEmpty()) return@withContext false
            val index = parseIndex(runCatching {
                File(dir(context), INDEX).readText() }.getOrNull())
            val now = System.currentTimeMillis()
            val needCheck = unique.filter { name ->
                val e = index[key(name)]
                e == null || now - e.checkedAt > WEEK_MS ||
                    (e.url.isNotBlank() && fileFor(context, name) == null)
            }
            if (needCheck.isEmpty()) return@withContext false
            // batch Wikipedia lookup (variants, max 50 titles/request)
            val titles = needCheck.flatMap { titleVariants(it) }
            val found = HashMap<String, String>()
            titles.chunked(50).forEach { chunk ->
                val url = "https://en.wikipedia.org/w/api.php?action=query" +
                    "&prop=description|pageimages&format=json&pithumbsize=400" +
                    "&redirects=1&titles=" +
                    URLEncoder.encode(chunk.joinToString("|"), "UTF-8")
                found.putAll(parseWikiPhotos(Net.get(url, 20000), needCheck))
            }
            var changed = false
            for (name in needCheck) {
                val k = key(name)
                val old = index[k]
                val newUrl = found[name] ?: ""
                if (newUrl.isNotBlank() && newUrl != old?.url) {
                    val bytes = download(newUrl)
                    if (bytes != null) {
                        val tmp = File(dir(context), "$k.tmp")
                        tmp.writeBytes(bytes)
                        val dest = File(dir(context), "$k.img")
                        if (dest.exists()) dest.delete()
                        if (tmp.renameTo(dest)) changed = true else tmp.delete()
                        index[k] = Entry(newUrl, now, sha256(bytes))
                        continue
                    }
                    // download failed: keep old photo, retry next week-check
                    index[k] = Entry(old?.url ?: "", now, old?.hash ?: "")
                } else {
                    // same URL or still no photo: mark checked, keep file
                    index[k] = Entry(newUrl.ifBlank { old?.url ?: "" }, now,
                        old?.hash ?: "")
                    if (newUrl.isNotBlank() && fileFor(context, name) == null) {
                        val bytes = download(newUrl)
                        if (bytes != null) {
                            File(dir(context), "$k.img").writeBytes(bytes)
                            index[k] = Entry(newUrl, now, sha256(bytes))
                            changed = true
                        }
                    }
                }
            }
            saveIndex(context, index)
            changed
        }
}

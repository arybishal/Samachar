package com.arybishal.samachar.update

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.arybishal.samachar.BuildConfig
import com.arybishal.samachar.data.Net
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(val versionName: String, val features: List<String>, val apkUrl: String)

/** GitHub Releases in-app update (user's established pattern). Same signing key => installs over, no data loss. */
object Updater {
  private const val REPO = "arybishal/Samachar"

  suspend fun check(): UpdateInfo? = withContext(Dispatchers.IO) {
    val raw = Net.get("https://api.github.com/repos/$REPO/releases/latest") ?: return@withContext null
    try {
      val json = JSONObject(raw)
      val tag = json.optString("tag_name").removePrefix("v").trim()
      if (tag.isBlank() || !isNewer(tag, BuildConfig.VERSION_NAME)) return@withContext null
      val body = json.optString("body")
      val features = body.lines()
      .map { it.trim().removePrefix("-").removePrefix("*").trim() }
      .map { it.replace(Regex("^\\d+[.)]\\s*"), "") }
      .filter { it.isNotBlank() && !it.startsWith("#") }
      .take(12)
      val assets = json.optJSONArray("assets") ?: return@withContext null
      var apkUrl: String? = null
      for (i in 0 until assets.length()) {
        val a = assets.getJSONObject(i)
        if (a.optString("name").endsWith(".apk", true)) {
          apkUrl = a.optString("browser_download_url"); break
        }
      }
      if (apkUrl.isNullOrBlank()) return@withContext null
      UpdateInfo(tag, features.ifEmpty { listOf("नयाँ संस्करण उपलब्ध छ") }, apkUrl)
    } catch (_: Exception) { null }
  }

  fun isNewer(remote: String, local: String): Boolean {
    val r = remote.split(".").map { it.filter { c -> c.isDigit() }.toIntOrNull() ?: 0 }
    val l = local.split(".").map { it.filter { c -> c.isDigit() }.toIntOrNull() ?: 0 }
    for (i in 0 until maxOf(r.size, l.size)) {
      val rv = r.getOrElse(i) { 0 }; val lv = l.getOrElse(i) { 0 }
      if (rv != lv) return rv > lv
    }
    return false
  }

  suspend fun downloadAndInstall(context: Context, info: UpdateInfo): Boolean = withContext(Dispatchers.IO) {
    try {
      val dir = File(context.cacheDir, "updates").apply { mkdirs() }
      val file = File(dir, "Samachar-${info.versionName}.apk")
      val conn = (URL(info.apkUrl).openConnection() as HttpURLConnection).apply {
        connectTimeout = 20000; readTimeout = 60000
        setRequestProperty("User-Agent", "Samachar/${BuildConfig.VERSION_NAME}")
        instanceFollowRedirects = true
      }
      if (conn.responseCode !in 200..299) return@withContext false
      conn.inputStream.use { input -> file.outputStream().use { input.copyTo(it) } }
      if (file.length() < 100_000) return@withContext false
      val uri = FileProvider.getUriForFile(context, "com.arybishal.samachar.fileprovider", file)
      val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      withContext(Dispatchers.Main) { context.startActivity(intent) }
      true
    } catch (_: Exception) { false }
  }
}

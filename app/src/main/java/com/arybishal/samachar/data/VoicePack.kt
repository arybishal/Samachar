package com.arybishal.samachar.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import android.os.StatFs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * v1.6.0: optional Nepali voice pack (Piper ne_NP-google-medium, CC-BY-SA-4.0,
 * dataset OpenSLR-43). The 74 MB model is NOT bundled in the APK; the user
 * downloads it once from the official sherpa-onnx tts-models release.
 * Download is https-only from a pinned GitHub URL, SHA-256 verified before
 * extraction, size-capped, extracted in full with a zip-slip guard into
 * app-private storage (~95 MB installed). v1.6.0 kept only a whitelist of
 * espeak files; v1.6.1 extracts the complete pack exactly like TechKura's
 * working voice, and an already-downloaded v1.6.0 pack stays valid (no
 * re-download needed). v1.6.2: commons-io/lang3 bundled (root cause),
 * .part resume, temp-extract + verify + atomic rename, catch Throwable,
 * broken/incomplete pack detected as needs-repair, never as installed.
 */
object VoicePack {
    const val PACK_ID = "ne_NP-google-medium"
    const val DOWNLOAD_URL =
        "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/" +
            "vits-piper-ne_NP-google-medium.tar.bz2"
    // SHA-256 of the tar.bz2 above, computed 2026-12-23 from the live asset.
    const val ARCHIVE_SHA256 =
        "73c1e093451867779ec2b55cc3666de2db058019a2e7760e8c8f294a42caca2a"
    const val ARCHIVE_BYTES = 80_242_801L // verified live asset size 2026-12-23
    private const val MAX_ARCHIVE_BYTES = 95L * 1024 * 1024
    private const val MAX_EXTRACTED_BYTES = 130L * 1024 * 1024
    private const val MAX_ENTRIES = 4000
    private const val MODEL_BYTES = 76_766_558L
    private val ALLOWED_REDIRECT_HOSTS = setOf(
        "github.com", "release-assets.githubusercontent.com",
        "objects.githubusercontent.com",
    )

    fun dir(context: Context): File = File(context.filesDir, "voice/$PACK_ID")
    fun modelFile(context: Context): File = File(dir(context), "$PACK_ID.onnx")
    fun tokensFile(context: Context): File = File(dir(context), "tokens.txt")
    fun espeakDir(context: Context): File = File(dir(context), "espeak-ng-data")

    /** Files the engine needs in [d]; empty list = pack complete. */
    fun missingIn(d: File): List<String> {
        val required = listOf(
            "$PACK_ID.onnx", "tokens.txt",
            "espeak-ng-data/ne_dict", "espeak-ng-data/phondata",
            "espeak-ng-data/phonindex", "espeak-ng-data/phontab",
            "espeak-ng-data/intonations",
        )
        val missing = required.filter { rel ->
            val f = File(d, rel)
            !f.isFile || f.length() == 0L ||
                (rel.endsWith(".onnx") && f.length() != MODEL_BYTES)
        }.toMutableList()
        if (!File(d, ".installed").isFile) missing += ".installed"
        return missing
    }

    fun missingFiles(context: Context): List<String> = missingIn(dir(context))

    fun isInstalled(context: Context): Boolean = try {
        missingFiles(context).isEmpty()
    } catch (_: Throwable) { false }

    /**
     * v1.6.2: a pack dir/.part left by the broken v1.6.0/v1.6.1 extraction
     * (missing commons-io/lang3) is NOT installed — it needs one-tap repair.
     */
    fun needsRepair(context: Context): Boolean = try {
        if (isInstalled(context)) false
        else {
            val d = dir(context)
            val hasFiles = d.exists() && d.walkTopDown().any { it.isFile }
            val part = File(File(context.filesDir, "voice"), "pack.tar.bz2.part")
            hasFiles || (part.isFile && part.length() > 0)
        }
    } catch (_: Throwable) { false }

    /** Resume only a partial archive smaller than the full one. */
    fun resumeFrom(partBytes: Long, totalBytes: Long): Long =
        if (partBytes in 1 until totalBytes) partBytes else 0L

    /** Pack layout version from the stamp file (1 = v1.6.0 whitelist). */
    fun packVersion(context: Context): Int = try {
        val stamp = File(dir(context), ".installed").readText().trim()
        stamp.substringBefore(':').toIntOrNull() ?: 1
    } catch (_: Throwable) { 0 }

    fun installedBytes(context: Context): Long = try {
        dir(context).walkTopDown().filter { it.isFile }.sumOf { it.length() }
    } catch (_: Throwable) { 0L }

    fun delete(context: Context) {
        try { File(context.filesDir, "voice").deleteRecursively() } catch (_: Throwable) { }
        installed = false; needsRepairState = false
    }

    /** Only entries inside the pack's top folder are extracted (in full). */
    fun isPackEntry(name: String): Boolean {
        if (!name.startsWith("vits-piper-$PACK_ID/")) return false
        val rel = name.removePrefix("vits-piper-$PACK_ID/")
        return rel.isNotBlank() && !rel.contains("..")
    }

    /** Zip-slip guard: resolved child must stay inside [base]. */
    fun safeChild(base: File, entryName: String): File? {
        val rel = entryName.removePrefix("vits-piper-$PACK_ID/")
        if (rel.isBlank() || rel.contains("..")) return null
        val child = File(base, rel)
        val basePath = base.canonicalPath
        return if (child.canonicalPath == basePath ||
            child.canonicalPath.startsWith(basePath + File.separator)) child else null
    }

    // ---- shared download state (Settings + reader show the same progress) ----
    var installed by mutableStateOf(false)
    var needsRepairState by mutableStateOf(false)
    var downloading by mutableStateOf(false)
    var progress by mutableFloatStateOf(0f)
    var statusLabel by mutableStateOf("")
    var errorLabel by mutableStateOf<String?>(null)
    private var job: Job? = null
    @Volatile private var cancelled = false
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    fun refreshInstalled(context: Context) {
        installed = isInstalled(context)
        needsRepairState = !installed && needsRepair(context)
    }

    fun startDownload(context: Context, onDone: (Boolean) -> Unit = {}) {
        if (downloading) return
        val app = context.applicationContext
        downloading = true; cancelled = false; progress = 0f; errorLabel = null
        statusLabel = "Download सुरु हुँदैछ…"
        job = scope.launch {
            val ok = withContext(Dispatchers.IO) {
                try { downloadAndInstall(app) { f, label ->
                        scope.launch { progress = f; statusLabel = label }
                    }; true
                } catch (e: CancellationException) {
                    scope.launch { errorLabel = "Download रोकियो — फेरि थिच्दा त्यहीँबाट सुरु हुन्छ" }
                    false
                } catch (t: Throwable) {
                    // v1.6.2: Error (NoClassDefFoundError/OOM) must never
                    // escape — that is exactly what broke v1.6.0/v1.6.1.
                    scope.launch {
                        errorLabel = if (cancelled) "Download रोकियो — फेरि थिच्दा त्यहीँबाट सुरु हुन्छ"
                        else "Download भएन (${t.javaClass.simpleName}) — इन्टरनेट जाँच गरेर फेरि प्रयास गर्नुहोस्"
                    }
                    false
                }
            }
            downloading = false
            refreshInstalled(app)
            if (ok) statusLabel = "नेपाली आवाज तयार भयो"
            onDone(ok)
        }
    }

    fun cancelDownload() { cancelled = true; job?.cancel() }

    private fun downloadAndInstall(context: Context, onProgress: (Float, String) -> Unit) {
        val voiceRoot = File(context.filesDir, "voice").apply { mkdirs() }
        val archive = File(voiceRoot, "pack.tar.bz2.part")
        val tmpDir = File(voiceRoot, "tmp-$PACK_ID")
        // Free-space guard: remaining download + extracted pack + margin.
        val free = try { StatFs(voiceRoot.absolutePath).availableBytes }
            catch (_: Throwable) { Long.MAX_VALUE }
        val need = (ARCHIVE_BYTES - archive.length()).coerceAtLeast(0) +
            110L * 1024 * 1024
        if (free < need) throw IllegalStateException(
            "storage कम छ — करिब ${OfflineLimits.formatBytes(need)} खाली चाहिन्छ")
        try {
            if (archive.length() > ARCHIVE_BYTES) archive.delete()
            if (archive.length() < ARCHIVE_BYTES) fetchArchive(archive, onProgress)
            if (archive.length() != ARCHIVE_BYTES) throw IllegalStateException(
                "download अधुरो (${archive.length()} / $ARCHIVE_BYTES) — फेरि प्रयास गर्नुहोस्")
            // Verify hash of the whole archive before touching contents.
            onProgress(0.86f, "जाँच हुँदैछ…")
            val digest = MessageDigest.getInstance("SHA-256")
            BufferedInputStream(archive.inputStream()).use { input ->
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val n = input.read(buf); if (n < 0) break
                    digest.update(buf, 0, n)
                }
            }
            val sha = digest.digest().joinToString("") { "%02x".format(it) }
            if (sha != ARCHIVE_SHA256) {
                archive.delete() // corrupt: retry must start clean
                throw SecurityException("hash mismatch")
            }
            onProgress(0.88f, "जाँच भयो, आवाज तयार हुँदैछ…")
            // Extract full pack to temp, zip-slip guarded, capped.
            tmpDir.deleteRecursively(); tmpDir.mkdirs()
            var extracted = 0L; var entries = 0
            TarArchiveInputStream(
                BZip2CompressorInputStream(BufferedInputStream(archive.inputStream()))
            ).use { tar ->
                var entry = tar.nextEntry
                while (entry != null) {
                    if (cancelled) throw InterruptedException("cancelled")
                    if (++entries > MAX_ENTRIES) throw SecurityException("too many entries")
                    if (!entry.isDirectory && isPackEntry(entry.name)) {
                        val child = safeChild(tmpDir, entry.name)
                            ?: throw SecurityException("unsafe path ${entry.name}")
                        child.parentFile?.mkdirs()
                        FileOutputStream(child).use { out ->
                            val buf = ByteArray(64 * 1024)
                            while (true) {
                                val n = tar.read(buf)
                                if (n < 0) break
                                extracted += n
                                if (extracted > MAX_EXTRACTED_BYTES)
                                    throw SecurityException("extracted too large")
                                out.write(buf, 0, n)
                            }
                        }
                    }
                    entry = tar.nextEntry
                }
            }
            // Verify required files in temp, stamp, atomic rename into place.
            File(tmpDir, ".installed").writeText("3:$ARCHIVE_SHA256")
            val missing = missingIn(tmpDir)
            if (missing.isNotEmpty()) throw IllegalStateException(
                "pack अधुरो (${missing.first()}) — फेरि download गर्नुहोस्")
            val dest = dir(context)
            dest.deleteRecursively()
            if (!tmpDir.renameTo(dest)) {
                tmpDir.copyRecursively(dest, overwrite = true)
                tmpDir.deleteRecursively()
            }
            if (!isInstalled(context)) throw IllegalStateException(
                "pack install भएर पनि जाँच मिलेन — फेरि प्रयास गर्नुहोस्")
            archive.delete()
            onProgress(1f, "नेपाली आवाज तयार भयो")
        } catch (t: Throwable) {
            // Keep the .part for resume; only temp extraction is discarded.
            try { if (tmpDir.exists()) tmpDir.deleteRecursively() } catch (_: Throwable) { }
            throw t
        }
    }

    /** Stream archive to [archive], resuming a .part with HTTP Range. */
    private fun fetchArchive(archive: File, onProgress: (Float, String) -> Unit) {
        var resumeFrom = resumeFrom(archive.length(), ARCHIVE_BYTES)
        var url = URL(DOWNLOAD_URL)
        var conn: HttpURLConnection? = null
        var redirects = 0
        while (true) {
            if (url.protocol != "https" || url.host !in ALLOWED_REDIRECT_HOSTS)
                throw SecurityException("blocked host ${url.host}")
            conn = (url.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 20_000; readTimeout = 60_000
                setRequestProperty("User-Agent", "Samachar")
                if (resumeFrom > 0) setRequestProperty("Range", "bytes=$resumeFrom-")
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val loc = conn.getHeaderField("Location")
                    ?: throw IllegalStateException("redirect without location")
                conn.disconnect()
                if (++redirects > 5) throw IllegalStateException("too many redirects")
                url = URL(url, loc)
            } else break
        }
        val append = when (conn!!.responseCode) {
            206 -> resumeFrom > 0
            200 -> false // server ignored Range: restart cleanly
            416 -> { archive.delete(); throw IllegalStateException(
                "download फेरि सुरु भयो — फेरि थिच्नुहोस्") }
            else -> throw IllegalStateException("HTTP ${conn.responseCode}")
        }
        var done = if (append) resumeFrom else 0L
        try {
            BufferedInputStream(conn.inputStream).use { input ->
                FileOutputStream(archive, append).use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        if (cancelled) throw InterruptedException("cancelled")
                        val n = input.read(buf)
                        if (n < 0) break
                        done += n
                        if (done > MAX_ARCHIVE_BYTES)
                            throw SecurityException("archive too large")
                        out.write(buf, 0, n)
                        onProgress(done.toFloat() / ARCHIVE_BYTES * 0.85f,
                            "Download हुँदैछ… ${OfflineLimits.formatBytes(done)}" +
                                " / ${OfflineLimits.formatBytes(ARCHIVE_BYTES)}")
                    }
                    out.flush()
                }
            }
        } finally {
            try { conn.disconnect() } catch (_: Throwable) { }
        }
    }
}

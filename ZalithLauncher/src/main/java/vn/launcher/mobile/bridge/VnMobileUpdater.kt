package vn.launcher.mobile.bridge

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

object VnMobileUpdater {

    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/vietanh-1208/vn-launcher-mobile/releases/latest"

    data class ReleaseInfo(
        val tag: String,
        val version: String,
        val notes: String,
        val apkUrl: String?
    )

    fun fetchLatestRelease(): Result<ReleaseInfo> = runCatching {
        val conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10000
            readTimeout = 12000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "VNLauncher-Mobile/2.0.0")
        }
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                error("HTTP $code")
            }
            val json = JSONObject(body)
            val tag = json.optString("tag_name").trim()
            val cleanVer = normalizeVersion(tag)
            val notes = json.optString("body").trim()
            val assets = json.optJSONArray("assets")
            var bestApkUrl: String? = null
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val item = assets.optJSONObject(i) ?: continue
                    val name = item.optString("name")
                    val url = item.optString("browser_download_url")
                    if (name.endsWith(".apk", ignoreCase = true) && url.isNotBlank()) {
                        if (name.contains("VNLauncher", ignoreCase = true) ||
                            name.contains("Mobile", ignoreCase = true)
                        ) {
                            bestApkUrl = url
                            break
                        }
                        if (bestApkUrl == null) {
                            bestApkUrl = url
                        }
                    }
                }
            }
            ReleaseInfo(tag = tag, version = cleanVer, notes = notes, apkUrl = bestApkUrl)
        } finally {
            conn.disconnect()
        }
    }

    fun isNewerVersion(remote: String, current: String): Boolean {
        val rParts = normalizeVersion(remote).split(".").mapNotNull { it.toIntOrNull() }
        val cParts = normalizeVersion(current).split(".").mapNotNull { it.toIntOrNull() }
        val len = maxOf(rParts.size, cParts.size)
        for (i in 0 until len) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    private fun normalizeVersion(v: String): String {
        return v.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore("-")
            .trim()
    }

    fun downloadApk(
        context: Context,
        apkUrl: String,
        version: String,
        onProgress: (Float) -> Unit
    ): Result<File> = runCatching {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val outFile = File(dir, "VNLauncher-Mobile-$version.apk")
        if (outFile.exists()) outFile.delete()

        val conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = 15000
            readTimeout = 30000
            setRequestProperty("User-Agent", "VNLauncher-Mobile/2.0.0")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) error("HTTP $code")
            val total = conn.contentLengthLong.coerceAtLeast(1L)
            var downloaded = 0L
            conn.inputStream.use { input ->
                FileOutputStream(outFile).use { output ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        output.write(buf, 0, read)
                        downloaded += read
                        onProgress((downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }
            outFile
        } finally {
            conn.disconnect()
        }
    }

    fun installApk(context: Context, apkFile: File): Result<Unit> = runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.provider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

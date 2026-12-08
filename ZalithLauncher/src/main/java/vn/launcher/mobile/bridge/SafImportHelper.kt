/*
 * VN Launcher Mobile (GNU GPLv3)
 */
package vn.launcher.mobile.bridge

import android.content.Context
import android.net.Uri
import android.os.StatFs
import android.provider.OpenableColumns
import java.io.File
import java.io.FileOutputStream

object SafImportHelper {
    fun queryAvailableBytes(dir: File): Long {
        var probe: File? = dir
        while (probe != null && !probe.exists()) {
            probe = probe.parentFile
        }
        val target = probe ?: return 0L
        return runCatching {
            val stat = StatFs(target.absolutePath)
            stat.availableBlocksLong * stat.blockSizeLong
        }.getOrDefault(0L)
    }

    fun resolveDisplayName(context: Context, uri: Uri, fallback: String = "modpack.zip"): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    val raw = cursor.getString(idx)
                    if (!raw.isNullOrBlank()) {
                        return raw.replace(Regex("[\\\\/:*?\"<>|]"), "_")
                    }
                }
            }
        }
        return fallback
    }

    fun copyUriToPrivateCache(context: Context, uri: Uri, subdir: String = "vn_import_cache"): Result<File> {
        return runCatching {
            val cacheDir = File(context.cacheDir, subdir).apply { mkdirs() }
            val name = resolveDisplayName(context, uri)
            val dest = File(cacheDir, "${System.currentTimeMillis()}_$name")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        output.write(buf, 0, n)
                    }
                    output.flush()
                }
            } ?: error("Không thể mở luồng đọc tệp từ SAF.")
            dest
        }
    }
}

/*
 * VN Launcher Mobile (GNU GPLv3)
 */
package vn.launcher.mobile.core

import java.util.UUID

object VnCoreNative {
    @Volatile
    var isLoaded: Boolean = false
        private set

    @Volatile
    var loadError: String? = null
        private set

    init {
        try {
            System.loadLibrary("vn_core")
            isLoaded = true
        } catch (t: Throwable) {
            isLoaded = false
            loadError = t.message ?: t::class.java.simpleName
        }
    }

    fun offlineUuid(username: String): String {
        if (isLoaded) {
            return nativeOfflineUuid(username)
        }
        return UUID.nameUUIDFromBytes("OfflinePlayer:$username".toByteArray(Charsets.UTF_8)).toString()
    }

    external fun nativeVersion(): String
    external fun nativeOfflineUuid(username: String): String
    external fun nativeRecommendRamMb(totalDeviceRamMb: Long): Int
    external fun nativeBuildJvmArgsJson(ramMb: Int): String
    external fun nativeInspectModpackJson(archivePath: String, candidateIndex: Int): String
    external fun nativeImportModpackJson(
        sourcePath: String,
        targetGameDir: String,
        instanceName: String,
        mcVersion: String,
        loaderSlug: String,
        includeOptionsTxt: Int,
        includeSaves: Int
    ): String
}

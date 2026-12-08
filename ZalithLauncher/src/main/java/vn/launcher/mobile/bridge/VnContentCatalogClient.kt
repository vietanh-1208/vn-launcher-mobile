/*
 * VN Launcher Mobile (GNU GPLv3)
 * Modrinth & CurseForge catalog search and direct content installer.
 */
package vn.launcher.mobile.bridge

import com.movtery.zalithlauncher.BuildKeys
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import vn.launcher.mobile.ui.model.CatalogContentItem
import vn.launcher.mobile.ui.model.ContentKind
import vn.launcher.mobile.ui.model.ContentSource
import vn.launcher.mobile.ui.model.ModLoaderType
import java.io.File
import java.util.concurrent.TimeUnit

object VnContentCatalogClient {
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private const val USER_AGENT = "VNLauncherMobile/1.0 (https://github.com/VNLauncher)"

    fun search(
        query: String,
        source: ContentSource,
        kind: ContentKind,
        mcVersion: String?
    ): Result<List<CatalogContentItem>> = runCatching {
        when (source) {
            ContentSource.MODRINTH -> searchModrinth(query, kind, mcVersion)
            ContentSource.CURSEFORGE -> searchCurseForge(query, kind, mcVersion)
        }
    }

    fun install(
        item: CatalogContentItem,
        gameDir: File,
        mcVersion: String?,
        loader: ModLoaderType?,
        preferredVersionContains: String? = null
    ): Result<File> = runCatching {
        val subDirName = when (item.kind) {
            ContentKind.MOD -> "mods"
            ContentKind.RESOURCE_PACK -> "resourcepacks"
            ContentKind.SHADER -> "shaderpacks"
        }
        val targetDir = File(gameDir, subDirName).apply { mkdirs() }
        val (fileName, downloadUrl) = when (item.source) {
            ContentSource.MODRINTH -> resolveModrinthFile(
                item.id,
                item.kind,
                mcVersion,
                loader,
                preferredVersionContains
            )
            ContentSource.CURSEFORGE -> resolveCurseForgeFile(item.id, mcVersion, loader)
        }
        val safeName = fileName.replace(Regex("[\\\\/:*?\"<>|]"), "_")
        val destFile = File(targetDir, safeName)
        val req = Request.Builder()
            .url(downloadUrl)
            .header("User-Agent", USER_AGENT)
            .build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                error("HTTP ${resp.code} khi tải $safeName")
            }
            val body = resp.body ?: error("Phản hồi rỗng khi tải $safeName")
            body.byteStream().use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
        }
        destFile
    }

    private fun searchModrinth(
        query: String,
        kind: ContentKind,
        mcVersion: String?
    ): List<CatalogContentItem> {
        val projectType = when (kind) {
            ContentKind.MOD -> "mod"
            ContentKind.RESOURCE_PACK -> "resourcepack"
            ContentKind.SHADER -> "shader"
        }
        val facets = JSONArray().apply {
            put(JSONArray().put("project_type:$projectType"))
            if (!mcVersion.isNullOrBlank()) {
                put(JSONArray().put("versions:$mcVersion"))
            }
        }
        val url = "https://api.modrinth.com/v2/search".toHttpUrl().newBuilder()
            .addQueryParameter("query", query.trim())
            .addQueryParameter("facets", facets.toString())
            .addQueryParameter("limit", "25")
            .build()

        val req = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .build()

        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Modrinth API HTTP ${resp.code}")
            val json = JSONObject(resp.body?.string() ?: "{}")
            val hits = json.optJSONArray("hits") ?: JSONArray()
            return (0 until hits.length()).map { i ->
                val obj = hits.getJSONObject(i)
                val vers = obj.optJSONArray("versions") ?: JSONArray()
                val mcList = (0 until vers.length()).mapNotNull { vers.optString(it).takeIf(String::isNotBlank) }.take(6)
                CatalogContentItem(
                    id = obj.optString("project_id"),
                    title = obj.optString("title", "Unknown"),
                    summary = obj.optString("description", ""),
                    author = obj.optString("author", ""),
                    source = ContentSource.MODRINTH,
                    kind = kind,
                    mcVersions = mcList,
                    loaders = parseLoaders(obj.optJSONArray("categories")),
                    downloadsCount = obj.optLong("downloads", 0L)
                )
            }
        }
    }

    private fun searchCurseForge(
        query: String,
        kind: ContentKind,
        mcVersion: String?
    ): List<CatalogContentItem> {
        val apiKey = BuildKeys.CURSEFORGE_API
        if (apiKey.isBlank()) {
            error("Chưa cấu hình CURSEFORGE_API.")
        }
        val classId = when (kind) {
            ContentKind.MOD -> "6"
            ContentKind.RESOURCE_PACK -> "12"
            ContentKind.SHADER -> "6552"
        }
        val builder = "https://api.curseforge.com/v1/mods/search".toHttpUrl().newBuilder()
            .addQueryParameter("gameId", "432")
            .addQueryParameter("classId", classId)
            .addQueryParameter("pageSize", "25")
            .addQueryParameter("sortField", "2")
            .addQueryParameter("sortOrder", "desc")
        if (query.isNotBlank()) {
            builder.addQueryParameter("searchFilter", query.trim())
        }
        if (!mcVersion.isNullOrBlank()) {
            builder.addQueryParameter("gameVersion", mcVersion)
        }

        val req = Request.Builder()
            .url(builder.build())
            .header("x-api-key", apiKey)
            .header("Accept", "application/json")
            .header("User-Agent", USER_AGENT)
            .build()

        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("CurseForge API HTTP ${resp.code}")
            val json = JSONObject(resp.body?.string() ?: "{}")
            val data = json.optJSONArray("data") ?: JSONArray()
            return (0 until data.length()).map { i ->
                val obj = data.getJSONObject(i)
                val authors = obj.optJSONArray("authors")
                val authorName = if (authors != null && authors.length() > 0) {
                    authors.getJSONObject(0).optString("name", "")
                } else ""
                val latestFiles = obj.optJSONArray("latestFilesIndexes") ?: JSONArray()
                val mcList = (0 until latestFiles.length())
                    .mapNotNull { latestFiles.getJSONObject(it).optString("gameVersion").takeIf(String::isNotBlank) }
                    .distinct()
                    .take(6)
                CatalogContentItem(
                    id = obj.optLong("id").toString(),
                    title = obj.optString("name", "Unknown"),
                    summary = obj.optString("summary", ""),
                    author = authorName,
                    source = ContentSource.CURSEFORGE,
                    kind = kind,
                    mcVersions = mcList,
                    downloadsCount = obj.optLong("downloadCount", 0L)
                )
            }
        }
    }

    private fun resolveModrinthFile(
        projectId: String,
        kind: ContentKind,
        mcVersion: String?,
        loader: ModLoaderType?,
        preferredVersionContains: String? = null
    ): Pair<String, String> {
        val builder = "https://api.modrinth.com/v2/project/$projectId/version".toHttpUrl().newBuilder()
        if (!mcVersion.isNullOrBlank()) {
            builder.addQueryParameter("game_versions", JSONArray().put(mcVersion).toString())
        }
        if (kind == ContentKind.MOD && loader != null && loader != ModLoaderType.VANILLA) {
            val slug = when (loader) {
                ModLoaderType.FABRIC -> "fabric"
                ModLoaderType.NEOFORGE -> "neoforge"
                ModLoaderType.FORGE -> "forge"
                ModLoaderType.QUILT -> "quilt"
                ModLoaderType.VANILLA -> ""
            }
            if (slug.isNotEmpty()) {
                builder.addQueryParameter("loaders", JSONArray().put(slug).toString())
            }
        }
        var versions = fetchJsonArray(builder.build().toString())
        if (versions.length() == 0) {
            versions = fetchJsonArray("https://api.modrinth.com/v2/project/$projectId/version")
        }
        if (versions.length() == 0) {
            error("Không tìm thấy phiên bản tải về trên Modrinth.")
        }
        val chosenVer = pickPreferredModrinthVersion(versions, preferredVersionContains)
        val files = chosenVer.optJSONArray("files") ?: JSONArray()
        if (files.length() == 0) error("Phiên bản Modrinth không có tệp đính kèm.")
        var chosen = files.getJSONObject(0)
        for (i in 0 until files.length()) {
            val f = files.getJSONObject(i)
            if (f.optBoolean("primary", false)) {
                chosen = f
                break
            }
        }
        val name = chosen.optString("filename", "$projectId.jar")
        val url = chosen.optString("url")
        if (url.isBlank()) error("Thiếu URL tải về từ Modrinth.")
        return name to url
    }

    private fun pickPreferredModrinthVersion(
        versions: JSONArray,
        preferredVersionContains: String? = null
    ): JSONObject {
        if (!preferredVersionContains.isNullOrBlank()) {
            for (targetType in listOf("release", null)) {
                for (i in 0 until versions.length()) {
                    val ver = versions.getJSONObject(i)
                    val files = ver.optJSONArray("files")
                    val verNum = ver.optString("version_number")
                    val typeOk = targetType == null || ver.optString("version_type") == targetType
                    if (typeOk && verNum.contains(preferredVersionContains, ignoreCase = true) &&
                        files != null && files.length() > 0
                    ) {
                        return ver
                    }
                }
            }
        }
        val preferredOrder = listOf("release", "beta")
        for (targetType in preferredOrder) {
            for (i in 0 until versions.length()) {
                val ver = versions.getJSONObject(i)
                val files = ver.optJSONArray("files")
                if (ver.optString("version_type") == targetType && files != null && files.length() > 0) {
                    return ver
                }
            }
        }
        return versions.getJSONObject(0)
    }

    private fun resolveCurseForgeFile(
        modId: String,
        mcVersion: String?,
        loader: ModLoaderType?
    ): Pair<String, String> {
        val apiKey = BuildKeys.CURSEFORGE_API
        val builder = "https://api.curseforge.com/v1/mods/$modId/files".toHttpUrl().newBuilder()
            .addQueryParameter("pageSize", "15")
        if (!mcVersion.isNullOrBlank()) {
            builder.addQueryParameter("gameVersion", mcVersion)
        }
        val modLoaderType = when (loader) {
            ModLoaderType.FORGE -> "1"
            ModLoaderType.FABRIC -> "4"
            ModLoaderType.QUILT -> "5"
            ModLoaderType.NEOFORGE -> "6"
            else -> null
        }
        if (modLoaderType != null) {
            builder.addQueryParameter("modLoaderType", modLoaderType)
        }
        var data = fetchCurseForgeFiles(builder.build().toString(), apiKey)
        if (data.length() == 0) {
            data = fetchCurseForgeFiles("https://api.curseforge.com/v1/mods/$modId/files?pageSize=10", apiKey)
        }
        if (data.length() == 0) {
            error("Không tìm thấy tệp phù hợp trên CurseForge.")
        }
        val fileObj = data.getJSONObject(0)
        val fileId = fileObj.optLong("id")
        val fileName = fileObj.optString("fileName", "$modId-$fileId.jar")
        var downloadUrl = fileObj.optString("downloadUrl")
        if (downloadUrl.isBlank() && fileId > 0) {
            val idStr = fileId.toString()
            if (idStr.length >= 4) {
                val p1 = idStr.substring(0, 4)
                val p2 = idStr.substring(4).trimStart('0').ifEmpty { "0" }
                downloadUrl = "https://edge.forgecdn.net/files/$p1/$p2/$fileName"
            }
        }
        if (downloadUrl.isBlank()) {
            error("Mod trên CurseForge không cho phép tải trực tiếp qua API.")
        }
        return fileName to downloadUrl
    }

    private fun fetchJsonArray(url: String): JSONArray {
        val req = Request.Builder().url(url).header("User-Agent", USER_AGENT).build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            return JSONArray(resp.body?.string() ?: "[]")
        }
    }

    private fun fetchCurseForgeFiles(url: String, apiKey: String): JSONArray {
        val req = Request.Builder()
            .url(url)
            .header("x-api-key", apiKey)
            .header("Accept", "application/json")
            .header("User-Agent", USER_AGENT)
            .build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("CurseForge HTTP ${resp.code}")
            val json = JSONObject(resp.body?.string() ?: "{}")
            return json.optJSONArray("data") ?: JSONArray()
        }
    }

    private fun parseLoaders(arr: JSONArray?): List<ModLoaderType> {
        if (arr == null) return emptyList()
        val result = mutableListOf<ModLoaderType>()
        for (i in 0 until arr.length()) {
            when (arr.optString(i).lowercase()) {
                "fabric" -> result.add(ModLoaderType.FABRIC)
                "neoforge" -> result.add(ModLoaderType.NEOFORGE)
                "forge" -> result.add(ModLoaderType.FORGE)
                "quilt" -> result.add(ModLoaderType.QUILT)
            }
        }
        return result.distinct()
    }
}

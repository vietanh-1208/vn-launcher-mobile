/*
 * VN Launcher Mobile (GNU GPLv3)
 * Remote featured servers (featured_servers.json) & Minecraft servers.dat NBT sync.
 */
package vn.launcher.mobile.bridge

import android.content.Context
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import vn.launcher.mobile.ui.model.ServerItem
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.net.InetSocketAddress
import java.net.Socket
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

object VnFeaturedServersClient {
    private const val FEATURED_URL =
        "https://raw.githubusercontent.com/vietanh-1208/vn-launcher/main/featured_servers.json"
    private const val DEFAULT_NAME = "NGV SMP"
    private const val DEFAULT_IP = "ngvsmp.asia:25616"

    private const val CACHE_FILE = "featured_servers_cache.json"
    private const val USER_SERVERS_FILE = "user_servers.json"
    private const val MANAGED_IPS_FILE = "featured_servers_managed.json"
    private const val INJECTED_ONCE_FILE = "featured_servers_injected.json"

    private val http = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    fun isDefaultServerAddress(ip: String): Boolean {
        val clean = ip.trim().lowercase(Locale.ROOT)
        return clean == DEFAULT_IP || clean == "ngvsmp.asia" || clean.startsWith("ngvsmp.asia:")
    }

    private fun todayUtcYmd(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(Date())
    }

    fun loadAllServers(context: Context, fetchRemote: Boolean): List<ServerItem> {
        if (fetchRemote) {
            runCatching {
                val req = Request.Builder()
                    .url(FEATURED_URL)
                    .header("User-Agent", "VNLauncherMobile/1.0")
                    .build()
                http.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val body = resp.body.string()
                        if (body.isNotBlank()) {
                            JSONObject(body) // validate JSON
                            File(context.filesDir, CACHE_FILE).writeText(body)
                        }
                    }
                }
            }
        }

        val today = todayUtcYmd()
        val remoteList = mutableListOf<ServerItem>()
        val cacheFile = File(context.filesDir, CACHE_FILE)
        if (cacheFile.isFile) {
            runCatching {
                val root = JSONObject(cacheFile.readText())
                val arr = root.optJSONArray("servers") ?: JSONArray()
                val rawItems = mutableListOf<Pair<Int, ServerItem>>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val name = obj.optString("name").trim()
                    val ip = obj.optString("ip").trim()
                    if (name.isEmpty() || ip.isEmpty() || isDefaultServerAddress(ip)) continue
                    val expires = obj.optString("expires").trim()
                    if (expires.isNotEmpty() && expires != "null" && expires < today) continue
                    val badge = obj.optString("badge").trim().takeIf { it.isNotEmpty() && it != "null" } ?: "Đối tác"
                    val slot = obj.optInt("slot", i + 2)
                    val sticky = obj.optBoolean("sticky", true)
                    val inGame = obj.optBoolean("in_game", true)
                    if (rawItems.none { it.second.ip.equals(ip, ignoreCase = true) }) {
                        rawItems.add(
                            slot to ServerItem(
                                name = name,
                                ip = ip,
                                badge = badge,
                                isDefault = false,
                                isFeatured = true,
                                inGame = inGame,
                                sticky = sticky
                            )
                        )
                    }
                }
                rawItems.sortBy { it.first }
                remoteList.addAll(rawItems.map { it.second })
            }
        }

        recordManagedIps(context, remoteList)

        val userList = loadUserServers(context).filter { u ->
            !isDefaultServerAddress(u.ip) && remoteList.none { it.ip.equals(u.ip, ignoreCase = true) }
        }

        val defaultItem = ServerItem(
            name = DEFAULT_NAME,
            ip = DEFAULT_IP,
            badge = "Ghim cố định",
            isDefault = true,
            isFeatured = true,
            inGame = true,
            sticky = true
        )

        return listOf(defaultItem) + remoteList + userList
    }

    fun loadUserServers(context: Context): List<ServerItem> {
        val f = File(context.filesDir, USER_SERVERS_FILE)
        if (!f.isFile) return emptyList()
        return runCatching {
            val arr = JSONArray(f.readText())
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val name = obj.optString("name").trim()
                val ip = obj.optString("ip").trim()
                if (name.isEmpty() || ip.isEmpty()) null
                else ServerItem(name = name, ip = ip, isDefault = false, isFeatured = false)
            }
        }.getOrDefault(emptyList())
    }

    fun addUserServer(context: Context, name: String, ip: String) {
        val cleanIp = ip.trim()
        if (cleanIp.isEmpty() || isDefaultServerAddress(cleanIp)) return
        val cleanName = name.trim().ifEmpty { cleanIp }
        val current = loadUserServers(context).toMutableList()
        if (current.none { it.ip.equals(cleanIp, ignoreCase = true) }) {
            current.add(ServerItem(name = cleanName, ip = cleanIp))
            saveUserServers(context, current)
        }
    }

    fun deleteUserServer(context: Context, ip: String) {
        val current = loadUserServers(context).filterNot { it.ip.equals(ip.trim(), ignoreCase = true) }
        saveUserServers(context, current)
    }

    private fun saveUserServers(context: Context, list: List<ServerItem>) {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(JSONObject().put("name", s.name).put("ip", s.ip))
        }
        File(context.filesDir, USER_SERVERS_FILE).writeText(arr.toString(2))
    }

    fun pingServerMs(ip: String): Long? {
        val parts = ip.trim().split(":")
        val host = parts[0]
        val port = parts.getOrNull(1)?.toIntOrNull() ?: 25565
        return runCatching {
            val t0 = System.currentTimeMillis()
            Socket().use { sock ->
                sock.connect(InetSocketAddress(host, port), 2000)
            }
            System.currentTimeMillis() - t0
        }.getOrNull()
    }

    private fun recordManagedIps(context: Context, remote: List<ServerItem>) {
        val f = File(context.filesDir, MANAGED_IPS_FILE)
        val set = linkedSetOf<String>()
        if (f.isFile) {
            runCatching {
                val arr = JSONArray(f.readText())
                for (i in 0 until arr.length()) set.add(arr.optString(i))
            }
        }
        remote.forEach { s ->
            if (set.none { it.equals(s.ip, ignoreCase = true) }) set.add(s.ip)
        }
        f.writeText(JSONArray(set.toList()).toString())
    }

    private fun loadStringList(file: File): List<String> {
        if (!file.isFile) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText())
            (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    // ---------------- Minecraft servers.dat (Uncompressed NBT) ----------------

    data class NbtServerEntry(
        val name: String,
        val ip: String,
        val acceptTextures: Byte? = 1,
        val hidden: Byte? = null
    )

    fun syncServersDat(context: Context, gameDir: File) {
        runCatching {
            val all = loadAllServers(context, fetchRemote = false)
            val remote = all.filter { !it.isDefault && it.isFeatured }
            val serversDat = File(gameDir, "servers.dat")
            val existing = if (serversDat.isFile) {
                parseServersDat(serversDat.readBytes()) ?: emptyList()
            } else emptyList()

            val prevManaged = loadStringList(File(context.filesDir, MANAGED_IPS_FILE))
            val injectedFile = File(context.filesDir, INJECTED_ONCE_FILE)
            val injectedOnce = loadStringList(injectedFile)

            val merged = mutableListOf<NbtServerEntry>()
            merged.add(NbtServerEntry(DEFAULT_NAME, DEFAULT_IP, acceptTextures = 1))

            for (srv in remote) {
                if (!srv.inGame) continue
                val present = existing.any { it.ip.equals(srv.ip, ignoreCase = true) }
                val alreadyInjected = injectedOnce.any { it.equals(srv.ip, ignoreCase = true) }
                if (!srv.sticky && !present && alreadyInjected) continue
                merged.add(NbtServerEntry(srv.name, srv.ip, acceptTextures = 1))
            }

            for (entry in existing) {
                if (isDefaultServerAddress(entry.ip)) continue
                if (remote.any { it.ip.equals(entry.ip, ignoreCase = true) }) continue
                if (prevManaged.any { it.equals(entry.ip, ignoreCase = true) }) continue
                merged.add(entry)
            }

            gameDir.mkdirs()
            serversDat.writeBytes(encodeServersDat(merged))

            val nextInjected = injectedOnce.toMutableList()
            for (srv in remote) {
                if (srv.inGame && !srv.sticky && nextInjected.none { it.equals(srv.ip, ignoreCase = true) }) {
                    nextInjected.add(srv.ip)
                }
            }
            nextInjected.retainAll { ip -> remote.any { it.inGame && !it.sticky && it.ip.equals(ip, ignoreCase = true) } }
            injectedFile.writeText(JSONArray(nextInjected).toString())
        }
    }

    private fun encodeServersDat(entries: List<NbtServerEntry>): ByteArray {
        val baos = ByteArrayOutputStream()
        val out = DataOutputStream(baos)
        out.writeByte(10) // root TAG_Compound
        out.writeUTF("")
        out.writeByte(9) // TAG_List
        out.writeUTF("servers")
        out.writeByte(10) // element TAG_Compound
        out.writeInt(entries.size)
        for (e in entries) {
            if (e.acceptTextures != null) {
                out.writeByte(1)
                out.writeUTF("acceptTextures")
                out.writeByte(e.acceptTextures.toInt())
            }
            if (e.hidden != null) {
                out.writeByte(1)
                out.writeUTF("hidden")
                out.writeByte(e.hidden.toInt())
            }
            out.writeByte(8)
            out.writeUTF("ip")
            out.writeUTF(e.ip)
            out.writeByte(8)
            out.writeUTF("name")
            out.writeUTF(e.name)
            out.writeByte(0)
        }
        out.writeByte(0)
        out.flush()
        return baos.toByteArray()
    }

    private fun parseServersDat(data: ByteArray): List<NbtServerEntry>? {
        val pos = intArrayOf(0)
        fun readU8(): Int? = if (pos[0] < data.size) data[pos[0]++].toInt() and 0xFF else null
        fun readI16(): Int? {
            val b1 = readU8() ?: return null
            val b2 = readU8() ?: return null
            return (b1 shl 8) or b2
        }
        fun readI32(): Int? {
            val b1 = readU8() ?: return null
            val b2 = readU8() ?: return null
            val b3 = readU8() ?: return null
            val b4 = readU8() ?: return null
            return (b1 shl 24) or (b2 shl 16) or (b3 shl 8) or b4
        }
        fun readStr(): String? {
            val len = readI16() ?: return null
            if (pos[0] + len > data.size) return null
            val s = String(data, pos[0], len, Charsets.UTF_8)
            pos[0] += len
            return s
        }
        fun skip(tag: Int): Boolean {
            when (tag) {
                0 -> return true
                1 -> { pos[0] += 1; return pos[0] <= data.size }
                2 -> { pos[0] += 2; return pos[0] <= data.size }
                3, 5 -> { pos[0] += 4; return pos[0] <= data.size }
                4, 6 -> { pos[0] += 8; return pos[0] <= data.size }
                7 -> { val l = (readI32() ?: return false).coerceAtLeast(0); pos[0] += l; return pos[0] <= data.size }
                8 -> return readStr() != null
                9 -> {
                    val elem = readU8() ?: return false
                    val count = (readI32() ?: return false).coerceAtLeast(0)
                    repeat(count) { if (!skip(elem)) return false }
                    return true
                }
                10 -> {
                    while (true) {
                        val t = readU8() ?: return false
                        if (t == 0) return true
                        readStr() ?: return false
                        if (!skip(t)) return false
                    }
                }
                11 -> { val l = (readI32() ?: return false).coerceAtLeast(0) * 4; pos[0] += l; return pos[0] <= data.size }
                12 -> { val l = (readI32() ?: return false).coerceAtLeast(0) * 8; pos[0] += l; return pos[0] <= data.size }
                else -> return false
            }
        }

        if (readU8() != 10) return null
        readStr() ?: return null
        while (true) {
            val tag = readU8() ?: return null
            if (tag == 0) return emptyList()
            val field = readStr() ?: return null
            if (tag == 9 && field == "servers") {
                val elem = readU8() ?: return null
                val count = readI32() ?: return null
                if (count < 0) return null
                val out = mutableListOf<NbtServerEntry>()
                if (elem == 10) {
                    repeat(count) {
                        var name = ""
                        var ip = ""
                        var acc: Byte? = null
                        var hid: Byte? = null
                        while (true) {
                            val t = readU8() ?: return null
                            if (t == 0) break
                            val k = readStr() ?: return null
                            when {
                                t == 8 && k == "name" -> name = readStr() ?: return null
                                t == 8 && k == "ip" -> ip = readStr() ?: return null
                                t == 1 && k == "acceptTextures" -> acc = (readU8() ?: return null).toByte()
                                t == 1 && k == "hidden" -> hid = (readU8() ?: return null).toByte()
                                else -> if (!skip(t)) return null
                            }
                        }
                        out.add(NbtServerEntry(name, ip, acc, hid))
                    }
                }
                return out
            } else {
                if (!skip(tag)) return null
            }
        }
    }
}

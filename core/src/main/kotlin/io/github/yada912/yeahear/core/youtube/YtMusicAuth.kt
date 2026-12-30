package io.github.yada912.yeahear.core.youtube

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.security.MessageDigest

/**
 * Local YouTube Music session state persisted via AtomicJsonStore (`ytm_account.json`).
 * Never include [cookie] in logs or diagnosticsJson().
 */
@Serializable
data class YtMusicAccount(
    val cookie: String,
    val visitorData: String = "",
    val dataSyncId: String = "",
    val authUser: String = "0",
    val accountName: String = "",
    val accountHandle: String = "",
    val avatarUrl: String? = null,
)

data class AccountProfile(
    val name: String,
    val handle: String,
    val avatarUrl: String?,
)

/**
 * Pure-Kotlin SAPISIDHASH authentication helper for YouTube Music InnerTube `WEB_REMIX` requests.
 */
object YtMusicAuth {
    const val MUSIC_ORIGIN = "https://music.youtube.com"
    private val json = Json { ignoreUnknownKeys = true }

    fun extractSapisid(cookieHeader: String): String? {
        if (cookieHeader.isBlank()) return null
        val map = LinkedHashMap<String, String>()
        for (pair in cookieHeader.split(';')) {
            val eq = pair.indexOf('=')
            if (eq <= 0) continue
            val name = pair.substring(0, eq).trim()
            val value = pair.substring(eq + 1).trim()
            if (name.isNotEmpty() && value.isNotEmpty()) {
                map[name] = value
            }
        }
        return map["__Secure-3PAPISID"] ?: map["SAPISID"]
    }

    fun isValidSession(cookieHeader: String): Boolean = extractSapisid(cookieHeader) != null

    /**
     * Generates `SAPISIDHASH <timestamp>_<sha1(timestamp + " " + sapisid + " " + origin)>`.
     */
    fun buildSapisidHash(
        sapisid: String,
        origin: String = MUSIC_ORIGIN,
        nowSec: Long = System.currentTimeMillis() / 1000L,
    ): String {
        val digest = MessageDigest.getInstance("SHA-1")
            .digest("$nowSec $sapisid $origin".encodeToByteArray())
        val hex = buildString(digest.size * 2) {
            for (b in digest) {
                val v = b.toInt() and 0xFF
                append(HEX_CHARS[v ushr 4])
                append(HEX_CHARS[v and 0x0F])
            }
        }
        return "SAPISIDHASH ${nowSec}_$hex"
    }

    fun parseAccountMenu(rawJson: String): AccountProfile? {
        val root = runCatching { json.parseToJsonElement(rawJson) }.getOrNull() ?: return null
        val header = findObject(root, "activeAccountHeaderRenderer") ?: return null
        val name = readText(header["accountName"]).ifBlank { return null }
        val handle = readText(header["channelHandle"]).ifBlank { readText(header["email"]) }
        val avatar = (header["accountPhoto"] as? JsonObject)
            ?.let { it["thumbnails"] as? JsonArray }
            ?.lastOrNull()
            ?.let { it as? JsonObject }
            ?.let { (it["url"] as? JsonPrimitive)?.content }
        return AccountProfile(name = name, handle = handle, avatarUrl = avatar)
    }

    private fun findObject(element: JsonElement, key: String): JsonObject? {
        when (element) {
            is JsonObject -> {
                (element[key] as? JsonObject)?.let { return it }
                for (value in element.values) {
                    findObject(value, key)?.let { return it }
                }
            }
            is JsonArray -> {
                for (item in element) {
                    findObject(item, key)?.let { return it }
                }
            }
            is JsonPrimitive -> Unit
        }
        return null
    }

    private fun readText(element: JsonElement?): String {
        if (element is JsonPrimitive && element.isString) return element.content
        val obj = element as? JsonObject ?: return ""
        (obj["simpleText"] as? JsonPrimitive)?.content?.let { return it }
        val runs = obj["runs"] as? JsonArray ?: return ""
        return buildString {
            for (r in runs) {
                val text = ((r as? JsonObject)?.get("text") as? JsonPrimitive)?.content
                if (text != null) append(text)
            }
        }
    }

    private const val HEX_CHARS = "0123456789abcdef"
}

package com.kasiel.player.data.update

import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure parser for `GET /repos/{owner}/{repo}/releases/latest`.
 * Keeping it pure makes the update metadata testable without Android or network.
 */
object UpdateParser {

    private const val MAX_NOTES = 12_000

    fun parseLatestRelease(json: String): UpdateInfo? {
        val root = JSONObject(json)
        val tag = root.optString("tag_name").trim()
        val version = normalizeVersion(tag)
        if (version.isBlank() || version == "0") return null

        val assets = root.optJSONArray("assets") ?: JSONArray()
        var apk: UpdateAsset? = null
        var checksum: UpdateAsset? = null
        for (index in 0 until assets.length()) {
            val asset = assets.optJSONObject(index) ?: continue
            val name = asset.optString("name")
            val url = asset.optString("browser_download_url")
            val size = asset.optLong("size")
            if (name.isBlank() || url.isBlank()) continue
            when {
                name.endsWith(".apk", ignoreCase = true) && apk == null -> {
                    if (isTrustedDownloadUrl(url)) {
                        apk = UpdateAsset(name = name, url = url, sizeBytes = size)
                    }
                }
                name.startsWith("SHA256SUMS", ignoreCase = true) && checksum == null -> {
                    if (isTrustedDownloadUrl(url)) {
                        checksum = UpdateAsset(name = name, url = url, sizeBytes = size)
                    }
                }
            }
        }

        return UpdateInfo(
            tag = tag,
            version = version,
            title = root.optString("name").ifBlank { "Kasiel Player $version" },
            notes = cleanNotes(root.optString("body")),
            releaseUrl = root.optString("html_url"),
            publishedAt = root.optString("published_at"),
            apk = apk,
            checksum = checksum,
        )
    }

    fun cleanNotes(raw: String): String {
        if (raw.isBlank()) return ""
        val withoutMarkdown = raw
            .replace("\r\n", "\n")
            .lineSequence()
            .joinToString("\n") { line ->
                line
                    .replace(Regex("^#{1,6}\\s*"), "")
                    .replace("**", "")
                    .replace("__", "")
                    .replace('`', ' ')
                    .trimEnd()
            }
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
        return withoutMarkdown.take(MAX_NOTES)
    }

    /** Parses a `sha256sum` file and returns the hash for [assetName], or the first hash. */
    fun parseChecksum(text: String, assetName: String): String? {
        val lines = text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }
        for (line in lines) {
            val parts = line.split(Regex("\\s+"), limit = 2)
            val hash = parts.firstOrNull()?.lowercase().orEmpty()
            if (!HEX_SHA256.matches(hash)) continue
            if (parts.size > 1 && parts[1].substringAfterLast('/').trim() == assetName) return hash
        }
        return lines.firstNotNullOfOrNull { line ->
            line.split(Regex("\\s+")).firstOrNull()?.lowercase()?.takeIf(HEX_SHA256::matches)
        }
    }

    fun isTrustedDownloadUrl(url: String): Boolean {
        val uri = runCatching { java.net.URI(url) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host?.lowercase() ?: return false
        return host == "github.com" ||
            host == "api.github.com" ||
            host.endsWith(".githubusercontent.com") ||
            host == "github-releases.githubusercontent.com"
    }

    private val HEX_SHA256 = Regex("^[a-f0-9]{64}$")
}

package com.kasiel.player.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateParserTest {

    private val releaseJson = """
        {
          "tag_name": "v1.0.12",
          "name": "Kasiel Player 1.0.12",
          "body": "## Novidades\n\n- **Atualização** automática\n- Correções `de bugs`\n",
          "html_url": "https://github.com/andiimdevlp/Kasiel-Player/releases/tag/v1.0.12",
          "published_at": "2026-11-29T16:00:00Z",
          "assets": [
            {
              "name": "Kasiel-Player-1.0.12.apk",
              "browser_download_url": "https://github.com/andiimdevlp/Kasiel-Player/releases/download/v1.0.12/Kasiel-Player-1.0.12.apk",
              "size": 2651003
            },
            {
              "name": "SHA256SUMS.txt",
              "browser_download_url": "https://github.com/andiimdevlp/Kasiel-Player/releases/download/v1.0.12/SHA256SUMS.txt",
              "size": 91
            }
          ]
        }
    """.trimIndent()

    @Test
    fun `parses release metadata and assets`() {
        val info = UpdateParser.parseLatestRelease(releaseJson)
        assertNotNull(info)
        info!!
        assertEquals("v1.0.12", info.tag)
        assertEquals("1.0.12", info.version)
        assertEquals("Kasiel Player 1.0.12", info.title)
        assertNotNull(info.apk)
        assertEquals("Kasiel-Player-1.0.12.apk", info.apk!!.name)
        assertEquals(2_651_003L, info.apk!!.sizeBytes)
        assertNotNull(info.checksum)
        assertTrue(info.releaseUrl.startsWith("https://github.com/"))
        assertTrue(info.notes.contains("Atualização"))
        assertFalse(info.notes.contains("**"))
        assertFalse(info.notes.contains("##"))
    }

    @Test
    fun `rejects untrusted asset urls`() {
        val malicious = releaseJson.replace(
            "https://github.com/andiimdevlp/Kasiel-Player/releases/download/v1.0.12/Kasiel-Player-1.0.12.apk",
            "http://evil.example/Kasiel-Player.apk",
        )
        val info = UpdateParser.parseLatestRelease(malicious)
        assertNotNull(info)
        assertNull(info!!.apk)
    }

    @Test
    fun `accepts githubusercontent cdn urls`() {
        assertTrue(
            UpdateParser.isTrustedDownloadUrl(
                "https://objects.githubusercontent.com/github-production-release-asset/file.apk",
            ),
        )
        assertTrue(
            UpdateParser.isTrustedDownloadUrl(
                "https://github.com/andiimdevlp/Kasiel-Player/releases/download/v1/app.apk",
            ),
        )
    }

    @Test
    fun `rejects http and foreign hosts`() {
        assertFalse(UpdateParser.isTrustedDownloadUrl("http://github.com/app.apk"))
        assertFalse(UpdateParser.isTrustedDownloadUrl("https://evil.example/app.apk"))
        assertFalse(UpdateParser.isTrustedDownloadUrl("https://github.com.evil.example/app.apk"))
        assertFalse(UpdateParser.isTrustedDownloadUrl("file:///tmp/app.apk"))
    }

    @Test
    fun `parses checksum for the exact asset`() {
        val text = """
            aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa  other.apk
            b6d90ca31bafdfb3349318052eeee6ee5380a77835e74cb5d84be32684ded9fe  Kasiel-Player-1.0.12.apk
        """.trimIndent()
        assertEquals(
            "b6d90ca31bafdfb3349318052eeee6ee5380a77835e74cb5d84be32684ded9fe",
            UpdateParser.parseChecksum(text, "Kasiel-Player-1.0.12.apk"),
        )
    }

    @Test
    fun `checksum falls back to first valid hash`() {
        val text = "  b6d90ca31bafdfb3349318052eeee6ee5380a77835e74cb5d84be32684ded9fe  *app.apk"
        assertEquals(
            "b6d90ca31bafdfb3349318052eeee6ee5380a77835e74cb5d84be32684ded9fe",
            UpdateParser.parseChecksum(text, "different-name.apk"),
        )
    }

    @Test
    fun `invalid checksum text returns null`() {
        assertNull(UpdateParser.parseChecksum("not a hash", "file.apk"))
    }
}

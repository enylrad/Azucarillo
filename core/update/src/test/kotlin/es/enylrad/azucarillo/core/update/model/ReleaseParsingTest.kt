package es.enylrad.azucarillo.core.update.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ReleaseParsingTest {

    private val latest = """
        {
          "tag_name": "v0.3.0",
          "draft": false,
          "body": "## EN\n- **Topic**: change.\n\n## ES\n- **Tema**: cambio.",
          "assets": [
            { "name": "notes.txt", "url": "https://api.github.com/assets/1", "size": 10 },
            { "name": "Azucarillo-0.3.0.apk", "url": "https://api.github.com/assets/2", "size": 4096 }
          ],
          "unknown_field": true
        }
    """.trimIndent()

    @Test
    fun `picks the apk asset and strips the tag prefix`() {
        val release = parseLatestRelease(latest)!!
        assertEquals("0.3.0", release.version)
        assertEquals("https://api.github.com/assets/2", release.apkUrl)
        assertEquals(4096L, release.apkSize)
    }

    @Test
    fun `lists every asset of a release`() {
        val assets = parseReleaseAssets(latest)
        assertEquals(listOf("notes.txt", "Azucarillo-0.3.0.apk"), assets.map { it.name })
        assertEquals(4096L, assets.last().size)
    }

    @Test
    fun `a release without apk is ignored`() {
        assertNull(parseLatestRelease("""{ "tag_name": "v1.0.0", "assets": [] }"""))
    }

    @Test
    fun `a draft release is ignored`() {
        assertNull(
            parseLatestRelease(
                """{ "tag_name": "v1.0.0", "draft": true, "assets": [{ "name": "a.apk", "url": "u", "size": 1 }] }""",
            ),
        )
    }

    @Test
    fun `notes are split by language`() {
        val body = parseLatestRelease(latest)!!.body
        assertEquals("- **Topic**: change.", releaseNotes(body, "en"))
        assertEquals("- **Tema**: cambio.", releaseNotes(body, "es"))
    }

    @Test
    fun `valencian notes are read from the CA section`() {
        val body = "## EN\n- **Topic**: change.\n\n## ES\n- **Tema**: cambio.\n\n## CA\n- **Tema**: canvi."
        assertEquals("- **Tema**: canvi.", releaseNotes(body, "ca"))
    }

    @Test
    fun `missing language falls back to english, then to the whole body`() {
        val body = "## EN\nEnglish only."
        assertEquals("English only.", releaseNotes(body, "fr"))
        assertEquals("No sections.", releaseNotes("No sections.", "es"))
    }
}

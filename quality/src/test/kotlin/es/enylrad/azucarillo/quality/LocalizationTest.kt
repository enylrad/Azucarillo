package es.enylrad.azucarillo.quality

import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.StringReader
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Checks the strings of every module: each key exists in English (res/values),
 * Spanish (res/values-es) and Valencian (res/values-ca), and no user-facing Spanish or Valencian
 * text is hardcoded in Kotlin.
 */
class LocalizationTest {

    private val modules: Set<String> = thisRepository.paths
        .filter { MAIN_SOURCES in it && !it.startsWith("build-logic/") }
        .map { it.substringBefore(MAIN_SOURCES) }
        .toSet()

    @Test
    fun `every string key exists in every language`() {
        val problems = modules.flatMap { module ->
            val english = keys(module, "values")
            TRANSLATIONS.flatMap { folder ->
                val translated = keys(module, folder)
                (english - translated).map { "$module: '$it' missing in $folder" } +
                    (translated - english).map { "$module: '$it' in $folder but not in values" }
            }
        }
        assertNoProblems(problems)
    }

    @Test
    fun `kotlin sources contain no spanish or valencian text`() {
        val offenders = thisRepository.paths
            .filter { it.endsWith(".kt") && it.substringBefore(MAIN_SOURCES) in modules }
            .flatMap { path ->
                thisRepository.read(path).lines().mapIndexedNotNull { index, line ->
                    "$path:${index + 1}: move this text to the string resources"
                        .takeIf { TRANSLATED_CHARS.containsMatchIn(line) }
                }
            }
        assertNoProblems(offenders)
    }

    @Test
    fun `the scan actually finds the modules`() {
        assertTrue(modules.containsAll(listOf("app", "core/designsystem", "feature/home")), "Found only $modules")
    }

    private fun keys(module: String, valuesFolder: String): Set<String> {
        val path = "$module${MAIN_SOURCES}res/$valuesFolder/strings.xml"
        if (path !in thisRepository.paths) return emptySet()
        val source = InputSource(StringReader(thisRepository.read(path)))
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(source)
        val elements = document.documentElement.childNodes
        return (0 until elements.length)
            .map { elements.item(it) }
            .filterIsInstance<Element>()
            .filter { it.tagName in TRANSLATABLE_TAGS && it.getAttribute("translatable") != "false" }
            .map { "${it.tagName}/${it.getAttribute("name")}" }
            .toSet()
    }

    private companion object {
        const val MAIN_SOURCES = "/src/main/"
        val TRANSLATABLE_TAGS = setOf("string", "plurals", "string-array")
        val TRANSLATIONS = listOf("values-es", "values-ca")

        /** Letters of Spanish and Valencian that English text never uses. */
        val TRANSLATED_CHARS = Regex("[áéíóúñÁÉÍÓÚÑ¿¡àèòïüçÀÈÒÏÜÇ·]")
    }
}

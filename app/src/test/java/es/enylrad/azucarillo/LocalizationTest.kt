package es.enylrad.azucarillo

import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Guards the two-language rule across every module: each string key exists in English
 * (res/values) and Spanish (res/values-es), and no user-facing Spanish text is hardcoded in Kotlin.
 */
class LocalizationTest {

    // Unit tests run with the module directory (app/) as working directory.
    private val root: File = File(System.getProperty("user.dir")!!).let { dir ->
        if (File(dir, "settings.gradle.kts").exists()) dir else dir.parentFile
    }

    private val sourceRoots: List<File> = root.walkTopDown()
        .onEnter { it.name !in SKIPPED_DIRS }
        .filter { it.isDirectory && it.name == "main" && it.parentFile?.name == "src" }
        .toList()

    @Test
    fun `every string key exists in english and spanish`() {
        val problems = mutableListOf<String>()
        for (main in sourceRoots) {
            val english = keys(File(main, "res/values"))
            val spanish = keys(File(main, "res/values-es"))
            val module = main.parentFile.parentFile.relativeTo(root).invariantSeparatorsPath
            (english - spanish).forEach { problems += "$module: '$it' missing in values-es" }
            (spanish - english).forEach { problems += "$module: '$it' missing in values" }
        }
        if (problems.isNotEmpty()) fail(problems.joinToString("\n"))
    }

    @Test
    fun `kotlin sources contain no spanish text`() {
        val offenders = sourceRoots
            .flatMap { main -> listOf(File(main, "kotlin"), File(main, "java")) }
            .filter { it.isDirectory }
            .flatMap { dir -> dir.walkTopDown().filter { it.extension == "kt" } }
            .flatMap { file ->
                file.readLines().mapIndexedNotNull { index, line ->
                    if (SPANISH_CHARS.containsMatchIn(line)) "${file.relativeTo(root)}:${index + 1}" else null
                }
            }
        assertTrue(offenders.isEmpty(), "Move these texts to string resources:\n${offenders.joinToString("\n")}")
    }

    @Test
    fun `the scan actually finds the modules`() {
        assertTrue(sourceRoots.size >= 2, "Expected several modules under $root, found $sourceRoots")
    }

    private fun keys(valuesDir: File): Set<String> {
        val file = File(valuesDir, "strings.xml")
        if (!file.exists()) return emptySet()
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val elements = document.documentElement.childNodes
        return (0 until elements.length)
            .map { elements.item(it) }
            .filterIsInstance<Element>()
            .filter { it.tagName in TRANSLATABLE_TAGS && it.getAttribute("translatable") != "false" }
            .map { "${it.tagName}/${it.getAttribute("name")}" }
            .toSet()
    }

    private companion object {
        val SKIPPED_DIRS = setOf("build", ".gradle", ".git", ".idea", ".kotlin", "build-logic")
        val TRANSLATABLE_TAGS = setOf("string", "plurals", "string-array")
        val SPANISH_CHARS = Regex("[áéíóúñÁÉÍÓÚÑ¿¡]")
    }
}

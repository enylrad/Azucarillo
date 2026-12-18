package es.enylrad.azucarillo.quality

import es.enylrad.azucarillo.quality.UseRule.CoreKnowsNoFeature
import es.enylrad.azucarillo.quality.UseRule.DataKnowsNoCompose
import es.enylrad.azucarillo.quality.UseRule.ModelIsPlainKotlin
import es.enylrad.azucarillo.quality.UseRule.NothingUsesMaterial
import es.enylrad.azucarillo.quality.UseRule.OnlySyncUsesFirebase
import es.enylrad.azucarillo.quality.UseRule.OnlyUpdateOpensConnections
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class ArchitectureTest {
    @Test
    fun `every file uses only what it may`() = assertNoProblems(forbiddenUses(theseFiles))

    @Test
    fun `a feature only shows its navigation and what is made to be embedded`() =
        assertNoProblems(shownByMistake(theseFiles))

    @Test
    fun `everything made to be embedded exists`() {
        val shown = theseFiles.filter { it.path.startsWith("feature/") }.flatMap { it.shows }.map { it.name }
        assertEquals(emptySet(), EmbeddedComposables - shown.toSet(), "Take these out of EmbeddedComposables")
    }

    /** If Konsist stopped understanding the code, every rule would pass. */
    @Test
    fun `every Kotlin file is read`() {
        val kotlin = thisRepository.paths.filter { it.endsWith(".kt") || it.endsWith(".gradle.kts") }
        assertEquals(kotlin.toSet(), theseFiles.map { it.path }.toSet())
        val navigation = theseFiles.single { it.path.endsWith("/HomeNavigation.kt") }
        assertContains(navigation.names, "androidx.navigation.NavGraphBuilder")
        assertEquals(listOf("HomeRoute", "homeScreen"), navigation.shows.map { it.name })
    }

    @Test
    fun `what a rule forbids is found`() {
        for ((rule, path, name) in FORBIDDEN) {
            assertEquals(listOf("$path: $name: ${rule.reason}"), forbiddenUses(importing(path, name)))
        }
    }

    @Test
    fun `every rule has an example that breaks it`() =
        assertEquals(UseRule.entries.toSet(), FORBIDDEN.map { (rule) -> rule }.toSet())

    @Test
    fun `what the rules allow is not found`() {
        for ((path, name) in ALLOWED) {
            assertEquals(emptyList(), forbiddenUses(importing(path, name)), "$path can use $name")
        }
    }

    @Test
    fun `a full name counts as an import and a comment does not`() {
        val path = "core/ui/A.kt"
        val code = """
            /** Not [java.net.Socket]. */
            val address = "https://example.org" + java.net.URL("a") // Nor java.net.Proxy.
        """.trimIndent()

        val expected = "$path: java.net.URL: only core:update opens connections"
        assertEquals(listOf(expected), forbiddenUses(kotlinFiles(madeUpRepository(path to code))))
    }

    @Test
    fun `a dependency in a build file counts as a use`() {
        val repository = madeUpRepository(
            "core/ui/build.gradle.kts" to "dependencies { implementation(projects.feature.home) }",
            "app/build.gradle.kts" to "dependencies { implementation(libs.firebase.analytics) }",
        )

        val expected = setOf(
            "core/ui/build.gradle.kts: projects.feature.home: core does not use features",
            "app/build.gradle.kts: libs.firebase.analytics: only core:sync uses Firebase",
        )
        assertEquals(expected, forbiddenUses(kotlinFiles(repository)).toSet())
    }

    @Test
    fun `what a feature shows by mistake is found`() {
        val screen = """
            class HomeViewModel { val state = 1 }
            data class HomeState(val meal: Int)
            val HomeColumns = 2
            public typealias Meals = List<Int>
            fun interface OnDone { fun done() }
            fun homeTitle() = "a"
            @Composable fun HomeScreen() {}
            class InjectionEditor
            @Composable fun FollowingNote() {}
            internal class Hidden { fun open() = 1 }
            private val secret = 1
            @Composable internal fun HomeContent() {}
        """.trimIndent()
        val repository = madeUpRepository(
            "feature/home/src/main/kotlin/HomeScreen.kt" to screen,
            "feature/home/src/main/kotlin/HomeNavigation.kt" to "object HomeRoute\nfun homeScreen() = 1",
            "feature/home/src/test/kotlin/HomeTest.kt" to "class HomeTest",
            "core/ui/src/main/kotlin/UiText.kt" to "class UiText",
        )

        val shown = listOf(
            "HomeViewModel",
            "HomeState",
            "HomeColumns",
            "Meals",
            "OnDone",
            "homeTitle",
            "HomeScreen",
            "InjectionEditor",
        )
        val expected = shown.map {
            "feature/home/src/main/kotlin/HomeScreen.kt: $it: " +
                "a feature only shows its navigation and EmbeddedComposables"
        }
        assertEquals(expected, shownByMistake(kotlinFiles(repository)))
    }

    private companion object {
        val theseFiles: List<KotlinFile> by lazy { kotlinFiles(thisRepository) }

        val FORBIDDEN = listOf(
            Triple(CoreKnowsNoFeature, "core/ui/A.kt", "es.enylrad.azucarillo.feature.home.HomeRoute"),
            Triple(ModelIsPlainKotlin, "core/rotation/model/A.kt", "androidx.compose.runtime.Immutable"),
            Triple(ModelIsPlainKotlin, "core/rotation/model/A.kt", "android.content.Context"),
            Triple(ModelIsPlainKotlin, "core/update/model/A.kt", "java.net.URL"),
            Triple(ModelIsPlainKotlin, "core/sync/model/A.kt", "com.google.firebase.firestore.Blob"),
            Triple(DataKnowsNoCompose, "core/rotation/data/A.kt", "androidx.compose.ui.unit.Dp"),
            Triple(DataKnowsNoCompose, "core/backup/data/A.kt", "androidx.activity.compose.BackHandler"),
            Triple(OnlySyncUsesFirebase, "app/A.kt", "com.google.firebase.FirebaseApp"),
            Triple(OnlyUpdateOpensConnections, "core/backup/data/A.kt", "java.net.HttpURLConnection"),
            Triple(OnlyUpdateOpensConnections, "feature/home/A.kt", "android.webkit.WebView"),
            Triple(NothingUsesMaterial, "feature/home/A.kt", "androidx.compose.material3.Text"),
            Triple(NothingUsesMaterial, "core/designsystem/A.kt", "androidx.compose.material.Button"),
        )

        val ALLOWED = listOf(
            "app/A.kt" to "es.enylrad.azucarillo.feature.home.homeScreen",
            "core/rotation/model/A.kt" to "java.time.LocalDate",
            "core/backup/data/A.kt" to "android.net.Uri",
            "core/sync/data/A.kt" to "com.google.firebase.firestore.Blob",
            "core/update/data/A.kt" to "java.net.HttpURLConnection",
            "feature/home/A.kt" to "androidx.compose.material.icons.Icons",
        )

        fun importing(path: String, name: String) =
            kotlinFiles(madeUpRepository(path to "package a\nimport $name\nval a = 1"))
    }
}

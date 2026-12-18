package es.enylrad.azucarillo.quality

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.declaration.KoFunctionDeclaration
import com.lemonappdev.konsist.api.provider.KoNameProvider
import com.lemonappdev.konsist.api.provider.modifier.KoVisibilityModifierProvider
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.createTempDirectory
import kotlin.io.path.invariantSeparatorsPathString
import kotlin.io.path.writeText

/** Compose itself and what joins it to another library, such as `androidx.navigation.compose`. */
private val Compose = Regex("""^(androidx|org\.jetbrains)\.(\w+\.)*compose\.""")
private val Android = listOf("android.", "androidx.", "com.google.android.", "com.google.mlkit.")

/** The second one is the dependency in a build file: Firebase starts by itself, without a line of Kotlin. */
private val Firebase = listOf("com.google.firebase.", "libs.firebase.")
private val Network = listOf(
    "java.net.",
    "javax.net.",
    "java.nio.channels.SocketChannel",
    "java.nio.channels.ServerSocketChannel",
    "java.nio.channels.AsynchronousSocketChannel",
    "android.app.DownloadManager",
    "android.net.LocalSocket",
    "android.net.http.",
    "android.webkit.",
    "io.grpc.",
    "io.ktor.",
    "okhttp3.",
    "retrofit2.",
)

/** Who may use what. [forbids] takes the path of a file and a name it uses. */
enum class UseRule(val reason: String, val forbids: (path: String, name: String) -> Boolean) {
    CoreKnowsNoFeature("core does not use features", { path, name ->
        path.startsWith("core/") && name.startsWithAny(listOf("es.enylrad.azucarillo.feature.", "projects.feature."))
    }),
    ModelIsPlainKotlin("model/ does not know Compose, Android or the network", { path, name ->
        "/model/" in path && (name.startsWithAny(Android + Network + Firebase) || Compose.containsMatchIn(name))
    }),
    DataKnowsNoCompose("data/ does not know Compose", { path, name ->
        "/data/" in path && Compose.containsMatchIn(name)
    }),
    OnlySyncUsesFirebase("only core:sync uses Firebase", { path, name ->
        !path.startsWith("core/sync/") && name.startsWithAny(Firebase)
    }),
    OnlyUpdateOpensConnections("only core:update opens connections", { path, name ->
        !path.startsWith("core/update/") && name.startsWithAny(Network)
    }),
    NothingUsesMaterial("nothing uses Material components, only its icons", { path, name ->
        name.startsWithAny(listOf("androidx.compose.material", "com.google.android.material.")) &&
            !name.startsWith("androidx.compose.material.icons.")
    }),
}

private fun String.startsWithAny(prefixes: List<String>) = prefixes.any(::startsWith)

/**
 * The composables that a feature makes for other modules to embed. One more here is one more thing a feature cannot
 * change on its own.
 */
val EmbeddedComposables = setOf(
    "InjectionEditor",
    "MeasurementEditor",
    "FollowingNote",
    "SharingSettingsSection",
    "PairingGate",
    "UpdateSettingsSection",
    "UpdateDialogHost",
)

/** What the rules need to know of a Kotlin file: the [names] it uses and what it [shows] to the other modules. */
class KotlinFile(val path: String, val names: Set<String>, val shows: List<Shown>)

data class Shown(val name: String, val isComposable: Boolean)

/** Every Kotlin file, and the build files, where a dependency is a use too. */
fun kotlinFiles(repository: Repository): List<KotlinFile> {
    val buildFiles = repository.paths.filter { it.endsWith(".gradle.kts") }
        .map { path -> KotlinFile(path, fullNamesIn(repository.read(path)), shows = emptyList()) }
    return buildFiles + sourceFiles(repository)
}

private fun sourceFiles(repository: Repository): List<KotlinFile> {
    // Konsist only reads files from the disk, and the made-up repositories are not there.
    val folder = createTempDirectory("azucarillo-architecture").toRealPath()
    try {
        repository.paths.filter { it.endsWith(".kt") }.forEach { path ->
            folder.resolve(path).apply { parent.createDirectories() }.writeText(repository.read(path))
        }
        return Konsist.scopeFromExternalDirectory(folder.toString()).files.map { file ->
            val path = folder.relativize(Path.of(file.path)).invariantSeparatorsPathString
            KotlinFile(path, file.imports.map { it.name }.toSet() + fullNamesIn(file.text), shownBy(file))
        }
    } finally {
        folder.toFile().deleteRecursively()
    }
}

/** A name with its package, written in the code instead of imported. */
private val FullName = Regex("""\b[a-z]\w*(\.[a-z]\w*)+(\.\w+)*""")

private fun fullNamesIn(code: String): Set<String> = withoutKotlinComments(code).lines()
    .filterNot { it.startsWith("import ") || it.startsWith("package ") }
    .flatMap { line -> FullName.findAll(line).map(MatchResult::value) }
    .toSet()

private fun shownBy(file: KoFileDeclaration): List<Shown> = file.declarations(includeNested = false)
    .filter { it is KoVisibilityModifierProvider && it.hasPublicOrDefaultModifier }
    .filterIsInstance<KoNameProvider>()
    .map { Shown(it.name, it is KoFunctionDeclaration && it.hasAnnotationWithName("Composable")) }

/** Neither these tests nor the setup of Gradle reach the phone. */
private val OutsideTheApp = Regex("^(quality|build-logic)/")

/** Files that use what the architecture does not let them use. */
fun forbiddenUses(files: List<KotlinFile>): List<String> = files
    .filterNot { OutsideTheApp.containsMatchIn(it.path) }
    .flatMap { file ->
        UseRule.entries.flatMap { rule ->
            file.names.filter { rule.forbids(file.path, it) }.map { name -> "${file.path}: $name: ${rule.reason}" }
        }
    }

private val FeatureCode = Regex("^feature/[^/]+/src/(?!test/|androidTest/)")

/** What a feature shows to the other modules besides its navigation and the [EmbeddedComposables]. */
fun shownByMistake(files: List<KotlinFile>): List<String> = files
    .filter { FeatureCode.containsMatchIn(it.path) && !it.path.endsWith("Navigation.kt") }
    .flatMap { file ->
        file.shows.filterNot { it.isComposable && it.name in EmbeddedComposables }
            .map { "${file.path}: ${it.name}: a feature only shows its navigation and EmbeddedComposables" }
    }

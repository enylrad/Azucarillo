package es.enylrad.azucarillo.quality

import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.readText
import kotlin.test.fail

/**
 * The files the rules look at, by their path from the root. A rule takes one and says what is wrong in it.
 */
class Repository(val paths: Set<String>, private val readFile: (String) -> String) {
    fun read(path: String): String = readFile(path)
}

/** What git tracks or would track: a new file is looked at before it is committed, and a build folder never is. */
val thisRepository: Repository by lazy {
    // Gradle runs the tests of a module inside its folder.
    val root = Path.of("..").toRealPath()
    val git = ProcessBuilder("git", "ls-files", "-z", "--cached", "--others", "--exclude-standard")
        .directory(root.toFile())
        .redirectError(ProcessBuilder.Redirect.INHERIT)
        .start()
    val listed = git.inputStream.bufferedReader().readText().split('\u0000').filter(String::isNotEmpty)
    check(git.waitFor() == 0) { "git could not list the files of $root" }
    // Git still lists a file that was deleted but not committed.
    Repository(listed.filter { root.resolve(it).exists() }.toSet()) { path -> root.resolve(path).readText() }
}

fun assertNoProblems(problems: List<String>) {
    if (problems.isNotEmpty()) fail(problems.joinToString(separator = "\n", prefix = "\n"))
}

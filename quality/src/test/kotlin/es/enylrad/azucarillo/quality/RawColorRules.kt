package es.enylrad.azucarillo.quality

/** Where a color gets its name. Android draws the launcher icon and the first window before Compose starts. */
private val HomeOfColor =
    Regex("""^core/designsystem/|^app/src/main/res/(drawable/ic_launcher_\w+|values(-night)?/themes)\.xml$""")

/** Tests write the value they expect by hand, and nobody sees them. */
private val TestCode = Regex("""/src/(test|androidTest)/""")

private val RawInKotlin = listOf(
    """\bColor\(\s*(0x|\d|red\b)""",
    """\bColor\.(Companion\.)?(?i:black|white|(dark_?|light_?|dk|lt)?gray|red|green|blue|yellow|cyan|magenta)\b""",
    """\bColor\.(hsl|hsv|hwb|lab|oklab|rgb|argb|valueOf|parseColor)\b""",
    """\btoColorInt\(""",
    """"#[0-9a-fA-F]{6,8}"""",
).joinToString("|").toRegex()

/** A `#` after an `&` is a character written by its number, such as `&#169;`. */
private val RawInXml = Regex("""(?<!&)#[0-9a-fA-F]{3,8}\b|@android:color/(?!transparent\b)\w+""")
private val XmlComment = Regex("""<!--[\s\S]*?-->""")

/** Colors written outside the design system, by the line they are in. */
fun rawColors(repository: Repository): List<String> = repository.paths
    .filterNot { HomeOfColor.containsMatchIn(it) || TestCode.containsMatchIn(it) }
    .flatMap { path ->
        when {
            path.endsWith(".kt") -> RawInKotlin.problemsIn(path, withoutKotlinComments(repository.read(path)))

            path.endsWith(".xml") ->
                RawInXml.problemsIn(path, repository.read(path).replace(XmlComment) { onlyNewlines(it.value) })

            else -> emptyList()
        }
    }

private fun Regex.problemsIn(path: String, code: String): List<String> = findAll(code).map { found ->
    val line = code.substring(0, found.range.first).count { it == '\n' } + 1
    "$path:$line: ${found.value}: name it in core:designsystem and use its name"
}.toList()

package es.enylrad.azucarillo.quality

import kotlin.test.Test
import kotlin.test.assertEquals

class RawColorTest {
    @Test
    fun `only the design system writes raw colors`() = assertNoProblems(rawColors(thisRepository))

    @Test
    fun `a raw color is found in Kotlin`() {
        val raw = listOf(
            "Color(0xFF8A5CFF)",
            "Color(\n0xFF8A5CFF)",
            "Color(138, 92, 255)",
            "Color(red = 1f, green = 0f, blue = 0f)",
            "Color.Black",
            "Color.Companion.White",
            "android.graphics.Color.DKGRAY",
            "Color.hsl(0f, 1f, 1f)",
            "Color.parseColor(name)",
            "name.toColorInt()",
            "\"#8A5CFF\"",
        )

        for (color in raw) {
            val found = rawColors(madeUpRepository("feature/home/A.kt" to "/* a\n */\nval a = $color"))
            assertEquals(listOf("feature/home/A.kt:3"), found.map { it.substringBefore(": ") }, color)
        }
    }

    @Test
    fun `a raw color is found in XML`() {
        val drawable = "<!-- #FFF\n -->\n<path fillColor=\"#FF8A5CFF\" strokeColor=\"@android:color/white\" />"

        val expected = listOf("#FF8A5CFF", "@android:color/white")
            .map { "app/src/main/res/drawable/a.xml:3: $it: name it in core:designsystem and use its name" }
        assertEquals(expected, rawColors(madeUpRepository("app/src/main/res/drawable/a.xml" to drawable)))
    }

    @Test
    fun `what is not a raw color is not found`() {
        val code = """
            // Not Color.Black, nor Color(0xFF000000).
            val a = listOf(Color.Transparent, Color.Unspecified, colors.white, AzPalette.Black, Color(argb))
            val b = "https://example.org" to 0xFF
        """.trimIndent()
        val repository = madeUpRepository(
            "feature/home/A.kt" to code,
            "feature/home/src/main/res/values/strings.xml" to
                "<string name=\"a\">&#169; @android:color/transparent</string>",
            "feature/home/src/test/kotlin/ATest.kt" to "val a = Color.Black",
            "core/designsystem/A.kt" to "val a = Color(0xFF8A5CFF)",
            "app/src/main/res/drawable/ic_launcher_background.xml" to "<path fillColor=\"#FF8A5CFF\" />",
            "app/src/main/res/values-night/themes.xml" to "<color name=\"az_window\">#FF1C1446</color>",
        )

        assertEquals(emptyList(), rawColors(repository))
    }
}

package es.enylrad.azucarillo.core.common.version

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VersionsTest {

    @Test
    fun `parses tags with or without the v prefix`() {
        assertEquals(listOf(1, 10, 0), versionNumbers("v1.10.0"))
        assertEquals(listOf(0, 2, 3), versionNumbers("0.2.3"))
    }

    @Test
    fun `non numeric parts count as zero`() {
        assertEquals(listOf(1, 2, 0), versionNumbers("1.2.beta"))
    }

    @Test
    fun `compares numerically rather than as text`() {
        assertTrue(isNewer("1.10.0", "1.9.0"))
        assertTrue(isNewer("0.2.0", "0.1.9"))
        assertFalse(isNewer("1.9.0", "1.10.0"))
    }

    @Test
    fun `equal versions are not newer, whatever their length`() {
        assertFalse(isNewer("1.0.0", "1.0.0"))
        assertFalse(isNewer("1.0", "1.0.0"))
        assertTrue(isNewer("1.0.1", "1.0"))
    }
}

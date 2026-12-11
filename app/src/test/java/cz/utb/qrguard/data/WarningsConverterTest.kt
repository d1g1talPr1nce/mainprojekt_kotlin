package cz.utb.qrguard.data

import cz.utb.qrguard.model.WarningType
import org.junit.Assert.assertEquals
import org.junit.Test

// Převod seznamu upozornění na text pro Room a zpět.
class WarningsConverterTest {

    private val converter = WarningsConverter()

    @Test
    fun `prazdny seznam se ulozi jako prazdny text a nacte zpet`() {
        assertEquals("", converter.fromWarnings(emptyList()))
        assertEquals(emptyList<WarningType>(), converter.toWarnings(""))
    }

    @Test
    fun `vice upozorneni projde prevodem tam a zpet beze zmeny`() {
        val warnings = listOf(WarningType.INSECURE_HTTP, WarningType.URL_SHORTENER)

        assertEquals(warnings, converter.toWarnings(converter.fromWarnings(warnings)))
    }

    @Test
    fun `vsechny typy upozorneni projdou prevodem`() {
        val all = WarningType.entries.toList()

        assertEquals(all, converter.toWarnings(converter.fromWarnings(all)))
    }

    @Test
    fun `nezname upozorneni ze starsi verze se preskoci a aplikace nespadne`() {
        val result = converter.toWarnings("INSECURE_HTTP,ODSTRANENE_UPOZORNENI,IP_ADDRESS")

        assertEquals(listOf(WarningType.INSECURE_HTTP, WarningType.IP_ADDRESS), result)
    }
}

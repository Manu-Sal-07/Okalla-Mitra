package com.okallamitra.app

import com.okallamitra.app.i18n.trSaved
import org.junit.Assert.assertEquals
import org.junit.Test

/** The app starts in Kannada, so these check the Kannada half. */
class LanguageTest {
    @Test
    fun `saved bilingual text shows one language`() =
        assertEquals("ಕಟಾವು", trSaved("ಕಟಾವು / Harvesting"))

    @Test
    fun `a slash inside a job title does not break the split`() =
        assertEquals("\"Paddy / Ragi\" ಕೆಲಸ", trSaved("\"Paddy / Ragi\" ಕೆಲಸ / Your \"Paddy / Ragi\" job"))

    @Test
    fun `text in a single language is left alone`() = assertEquals("Hello", trSaved("Hello"))
}

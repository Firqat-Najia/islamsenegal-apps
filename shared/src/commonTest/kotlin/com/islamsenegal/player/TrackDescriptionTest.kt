package com.islamsenegal.player

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TrackDescriptionTest {
    @Test
    fun keepsPlainTextLines() {
        assertEquals(
            "Récitation de Cheikh Al-Hussary.\nSource : https://archive.org/x.wma",
            plainDescription("Récitation de Cheikh Al-Hussary.\r\n  Source : https://archive.org/x.wma  \n"),
        )
    }

    @Test
    fun dropsChatBoldMarkers() {
        assertEquals(
            "N° (935) 04-11-2026\nL'être humain\nNote 2*3 et 4*5",
            plainDescription("*N° (935)* *04-11-2026*\n*L'être humain* *\nNote 2*3 et 4*5"),
        )
    }

    @Test
    fun stripsEditorHtml() {
        assertEquals(
            "Le sermon intitulé 'Le mal'\nÉvoque l'Islam & la foi.",
            plainDescription("<div>Le sermon intitulé &#39;Le mal&#39;</div><p>Évoque l'Islam &amp; la foi.</p>"),
        )
    }

    @Test
    fun keepsLinkDestinations() {
        assertEquals(
            "Source (https://archive.org/x)\nhttps://el-hosary.com",
            plainDescription(
                "<p><a href=\"https://archive.org/x\" target=\"_blank\">Source</a></p><p><a href='https://el-hosary.com'>https://el-hosary.com</a></p>",
            ),
        )
    }

    @Test
    fun leavesUndecodableEntitiesAsWritten() {
        assertEquals("a &#99999999999; b", plainDescription("<p>a &#99999999999; b</p>"))
    }

    @Test
    fun collapsesBlankRuns() {
        assertEquals("Un\n\nDeux", plainDescription("<p>Un</p><p></p><p></p><p>Deux</p>".replace("</p>", "</p>\n")))
    }

    @Test
    fun treatsEmptyAsMissing() {
        assertNull(plainDescription(null))
        assertNull(plainDescription("  "))
        assertNull(plainDescription("<div> </div>"))
    }
}

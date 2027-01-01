package com.islamsenegal.ui.components.common

import com.islamsenegal.data.models.WrittenFatwaThemeCard
import kotlin.test.Test
import kotlin.test.assertEquals

class TopicIconsTest {
    @Test
    fun publishedWrittenThemesReuseTheirCorrespondingAudioIcons() {
        mapOf(
            "adhan-et-acte-de-priere" to 33,
            "coran-recitation-exegese" to 1,
            "delits-et-compensations" to 9,
            "doctrine-methode-et-predication" to 43,
            "ethique-vetement-nourriture" to 47,
            "famille-mariage-divorce-heritage" to 21,
            "le-jeune" to 17,
            "purete-rituelle-tahara" to 12,
            "recherche-et-valeur-du-savoir" to 42,
            "vie-du-prophete-expeditions" to 39,
            "zakat-et-dons-charitables" to 3,
        ).forEach { (slug, tag) ->
            val theme = WrittenFatwaThemeCard("Renamed theme", slug, "https://example.com/old-icon.png", 1)
            assertEquals(fatawaTagIcon(tag), writtenFatwaThemeIcon(theme), slug)
        }
    }

    @Test
    fun newThemesGetAConsistentIconFromTheirName() {
        val theme = WrittenFatwaThemeCard("La prière du voyageur", "new-theme", questionsCount = 1)
        assertEquals(fatawaTagIcon(33), writtenFatwaThemeIcon(theme))
    }
}

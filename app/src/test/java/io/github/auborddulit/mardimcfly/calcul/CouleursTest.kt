package io.github.auborddulit.mardimcfly.calcul

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CouleursTest {
    /** Les six accents du kit, en thème clair (GUIDE-DE-STYLE.md, § 3), dans l'ordre du guide. */
    private val accents = listOf(
        "sarcelle" to 0x0F6E66,
        "bleu" to 0x1D5FC2,
        "prune" to 0x6750A4,
        "cuivre" to 0xA3520F,
        "ocre" to 0x8A6400,
        "vert" to 0x2E7D32,
    )

    private fun proche(couleur: Int) = accentLePlusProche(couleur, accents)

    @Test fun `chaque accent du kit se retrouve lui-meme`() {
        for ((nom, couleur) in accents) assertEquals(nom, proche(couleur))
    }

    @Test fun `les accents du theme sombre retrouvent le meme nom`() {
        assertEquals("sarcelle", proche(0x4FD1C1))
        assertEquals("bleu", proche(0x8AB4F8))
        assertEquals("prune", proche(0xD0BCFF))
        assertEquals("cuivre", proche(0xF0A060))
        assertEquals("ocre", proche(0xE8B02E))
        assertEquals("vert", proche(0x8FD694))
    }

    @Test fun `les couleurs courantes des agendas vont vers l'accent voisin`() {
        assertEquals("bleu", proche(0x0082C9))    // bleu Nextcloud
        assertEquals("bleu", proche(0x039BE5))    // bleu ciel
        assertEquals("bleu", proche(0x7986CB))    // lavande : plus près du bleu que de la prune
        assertEquals("vert", proche(0x0B8043))    // vert
        assertEquals("vert", proche(0x7CB342))    // vert clair
        assertEquals("cuivre", proche(0xF4511E))  // orange vif
        assertEquals("cuivre", proche(0xD50000))  // rouge
        assertEquals("ocre", proche(0xF6BF26))    // jaune
        assertEquals("prune", proche(0x8E24AA))   // violet
        assertEquals("sarcelle", proche(0x009688)) // turquoise
    }

    @Test fun `la transparence d'une couleur ne change rien`() {
        assertEquals(proche(0x0082C9), proche(0xFF0082C9.toInt()))
    }

    @Test fun `un gris, un noir ou un blanc recoivent le premier accent`() {
        assertEquals("sarcelle", proche(0x616161))
        assertEquals("sarcelle", proche(0x000000))
        assertEquals("sarcelle", proche(0xFFFFFF))
        assertNull(teinte(0x808080))
    }

    @Test fun `l'ecart entre deux teintes passe par le plus court chemin`() {
        assertEquals(20f, ecartDeTeinte(350f, 10f), 0.001f)
        assertEquals(180f, ecartDeTeinte(0f, 180f), 0.001f)
        assertEquals(0f, ecartDeTeinte(123f, 123f), 0.001f)
    }

    @Test fun `les teintes des couleurs pures sont celles du cercle des couleurs`() {
        assertEquals(0f, teinte(0xFF0000)!!, 0.5f)
        assertEquals(120f, teinte(0x00FF00)!!, 0.5f)
        assertEquals(240f, teinte(0x0000FF)!!, 0.5f)
        assertEquals(300f, teinte(0xFF00FF)!!, 0.5f)
    }
}

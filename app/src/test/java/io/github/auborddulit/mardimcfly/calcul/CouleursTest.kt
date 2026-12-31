package io.github.auborddulit.mardimcfly.calcul

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Test

class CouleursTest {
    /** Les six accents du kit, en thème clair (GUIDE-DE-STYLE.md, § 3), comme l'app les range :
     * Torrent en premier, et un vert franc à la place de Sapin (voir paletteDesAccents). */
    private val accents = listOf(
        "torrent" to 0x027493,
        "grenat" to 0x9C144A,
        "abricot" to 0xB25200,
        "genet" to 0x806704,
        "sapin" to 0x2E7D32,
        "gentiane" to 0x4A38C8,
    )

    private fun proche(couleur: Int) = accentLePlusProche(couleur, accents)

    @Test fun `chaque accent du kit se retrouve lui-meme`() {
        for ((nom, couleur) in accents) assertEquals(nom, proche(couleur))
        assertEquals("sapin", proche(0x09633D))
    }

    @Test fun `les accents du theme sombre retrouvent le meme nom`() {
        assertEquals("torrent", proche(0x77D2F5))
        assertEquals("grenat", proche(0xF58CA6))
        assertEquals("abricot", proche(0xFFA571))
        assertEquals("genet", proche(0xF8D14F))
        assertEquals("sapin", proche(0x75D5A0))
        assertEquals("gentiane", proche(0x9BA1FB))
    }

    @Test fun `les couleurs courantes des agendas vont vers l'accent voisin`() {
        assertEquals("torrent", proche(0x0082C9))    // bleu Nextcloud
        assertEquals("torrent", proche(0x039BE5))    // bleu ciel
        assertEquals("gentiane", proche(0x7986CB))    // lavande
        assertEquals("sapin", proche(0x0B8043))    // vert
        assertEquals("sapin", proche(0x7CB342))    // vert clair
        assertEquals("abricot", proche(0xF4511E))  // orange vif
        assertEquals("grenat", proche(0xD50000))  // rouge
        assertEquals("genet", proche(0xF6BF26))    // jaune
        assertEquals("gentiane", proche(0x8E24AA))   // violet
        assertEquals("torrent", proche(0x009688)) // turquoise
    }

    @Test fun `la transparence d'une couleur ne change rien`() {
        assertEquals(proche(0x0082C9), proche(0xFF0082C9.toInt()))
    }

    @Test fun `un gris, un noir ou un blanc recoivent le premier accent`() {
        assertEquals("torrent", proche(0x616161))
        assertEquals("torrent", proche(0x000000))
        assertEquals("torrent", proche(0xFFFFFF))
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

    // ----- Mode « Des agendas » : une couleur qui se voit mal est ajustée

    private val carteClaire = 0xF3F3F3
    private val carteSombre = 0x161616
    private fun rvb(couleur: Int) = couleur and 0xFFFFFF

    @Test fun `le contraste va de 1 a 21`() {
        assertEquals(21.0, contraste(0x000000, 0xFFFFFF), 0.01)
        assertEquals(1.0, contraste(0x808080, 0x808080), 0.0001)
        // L'ordre des deux couleurs ne compte pas.
        assertEquals(contraste(0x039BE5, carteClaire), contraste(carteClaire, 0x039BE5), 0.0001)
    }

    @Test fun `une couleur qui se voit bien n'est pas touchee`() {
        // Le vert et le violet sur fond clair, le bleu et le jaune sur fond sombre.
        assertEquals(0x0B8043, rvb(couleurLisible(0x0B8043, carteClaire, sombre = false)))
        assertEquals(0x8E24AA, rvb(couleurLisible(0x8E24AA, carteClaire, sombre = false)))
        assertEquals(0x039BE5, rvb(couleurLisible(0x039BE5, carteSombre, sombre = true)))
        assertEquals(0xE4B100, rvb(couleurLisible(0xE4B100, carteSombre, sombre = true)))
    }

    @Test fun `le jaune est fonce en theme clair, juste assez pour se voir`() {
        val jaune = 0xE4B100
        assertTrue(contraste(jaune, carteClaire) < 3.0)
        val ajuste = couleurLisible(jaune, carteClaire, sombre = false)
        assertTrue(contraste(ajuste, carteClaire) >= 3.0)
        // Plus foncé, mais toujours jaune : la teinte ne bouge presque pas.
        assertTrue(clarte(ajuste) < clarte(jaune))
        assertTrue(ecartDeTeinte(teinte(jaune)!!, teinte(ajuste)!!) < 3f)
        // Juste assez : un pas de moins ne suffisait pas.
        assertTrue(contraste(ajuste, carteClaire) < 3.4)
    }

    @Test fun `le violet est eclairci en theme sombre, juste assez pour se voir`() {
        val violet = 0x8E24AA
        assertTrue(contraste(violet, carteSombre) < 3.0)
        val ajuste = couleurLisible(violet, carteSombre, sombre = true)
        assertTrue(contraste(ajuste, carteSombre) >= 3.0)
        assertTrue(clarte(ajuste) > clarte(violet))
        assertTrue(contraste(ajuste, carteSombre) < 3.4)
    }

    @Test fun `meme un blanc sur fond clair ou un noir sur fond sombre finit par se voir`() {
        assertTrue(contraste(couleurLisible(0xFFFFFF, carteClaire, sombre = false), carteClaire) >= 3.0)
        assertTrue(contraste(couleurLisible(0x000000, carteSombre, sombre = true), carteSombre) >= 3.0)
        assertTrue(contraste(couleurLisible(0xF3F3F3, carteClaire, sombre = false), carteClaire) >= 3.0)
    }

    @Test fun `la transparence de la couleur d'origine est ignoree`() {
        // Le téléphone range parfois la couleur avec une transparence à zéro.
        val opaque = couleurLisible(0x000B8043, carteClaire, sombre = false)
        assertEquals(0xFF, opaque ushr 24)
        assertEquals(0x0B8043, rvb(opaque))
        assertEquals(0xFF, couleurLisible(0x00E4B100, carteClaire, sombre = false) ushr 24)
    }
}

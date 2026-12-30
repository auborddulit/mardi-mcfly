package io.github.auborddulit.mardimcfly.calcul

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** L'icône dessinée par l'app doit être, trait pour trait, celle de branding/arcticons/. */
class ChiffresTest {
    private val dossier: File = generateSequence(File("").absoluteFile) { it.parentFile }
        .map { File(it, "branding/arcticons") }
        .first { it.isDirectory }

    private fun tracesDuDessin(nom: String): List<String> =
        Regex("""<path d="([^"]+)"/>""").findAll(File(dossier, nom).readText()).map { it.groupValues[1] }.toList()

    @Test fun `les 31 dessins du mois sont retrouves trait pour trait`() {
        for (jour in 1..31) {
            val nom = "mardi_mcfly_%02d.svg".format(jour)
            assertEquals(nom, tracesDuDessin(nom), tracesDeLIcone(jour))
        }
    }

    @Test fun `le dessin 88 allume tous les segments des deux cases`() {
        val attendu = tracesDuDessin("mardi_mcfly.svg")
        assertEquals(attendu, CADRE_ICONE + tracesDuChiffre(8, aDroite = false) + tracesDuChiffre(8, aDroite = true))
    }

    @Test fun `il y a bien un dessin par jour du mois`() {
        assertTrue((1..31).all { File(dossier, "mardi_mcfly_%02d.svg".format(it)).isFile })
    }
}

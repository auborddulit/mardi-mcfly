package io.github.auborddulit.mardimcfly.calcul

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** La lecture du journal des changements pour l'écran « Quoi de neuf ». */
class JournalTest {
    private val journal = """
        # Quoi de neuf

        ## 0.2 — 2027-01-15

        ### Français
        - Créer un événement.
        - Une ligne longue
          qui continue.

        ### English
        - Create an event.

        ## 0.1 — en cours

        ### Français
        - Vue Agenda.

        ### English
        - Agenda view.
        - Week view.
    """.trimIndent()

    @Test fun `les versions en francais, la plus recente d'abord`() {
        assertEquals(
            listOf(
                VersionDuJournal("0.2", listOf("Créer un événement.", "Une ligne longue qui continue.")),
                VersionDuJournal("0.1", listOf("Vue Agenda.")),
            ),
            lireLeJournal(journal, francais = true),
        )
    }

    @Test fun `les versions en anglais`() {
        assertEquals(
            listOf(VersionDuJournal("0.2", listOf("Create an event.")), VersionDuJournal("0.1", listOf("Agenda view.", "Week view."))),
            lireLeJournal(journal, francais = false),
        )
    }

    @Test fun `une version sans rien dans la langue voulue n'est pas rendue`() {
        val seulementFrancais = "## 0.3 — 2027-02-01\n### Français\n- Chercher.\n"
        assertEquals(emptyList<VersionDuJournal>(), lireLeJournal(seulementFrancais, francais = false))
        assertEquals(emptyList<VersionDuJournal>(), lireLeJournal("", francais = true))
    }

    @Test fun `le vrai journal du depot se lit dans les deux langues`() {
        val vrai = generateSequence(File("").absoluteFile) { it.parentFile }.map { File(it, "CHANGELOG.md") }.first { it.exists() }.readText()
        val fr = lireLeJournal(vrai, francais = true)
        val en = lireLeJournal(vrai, francais = false)
        assertTrue(fr.isNotEmpty())
        assertEquals(fr.map { it.numero }, en.map { it.numero })
        // Autant de nouveautés dans les deux langues : rien n'est oublié d'un côté.
        assertEquals(fr.map { it.nouveautes.size }, en.map { it.nouveautes.size })
        assertEquals("0.1", fr.last().numero)
    }
}

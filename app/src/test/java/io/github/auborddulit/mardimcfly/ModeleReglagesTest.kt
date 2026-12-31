package io.github.auborddulit.mardimcfly

import io.github.auborddulit.kit.Accent
import io.github.auborddulit.kit.ModeTheme
import io.github.auborddulit.mardimcfly.donnees.Agenda
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.DayOfWeek

/** Ce que l'app garde de ses réglages, et le rangement des agendas par compte. Données fictives. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ModeleReglagesTest {
    private fun reglages() = Reglages(RuntimeEnvironment.getApplication())

    private fun agenda(id: Long, nom: String, compte: String, affiche: Boolean = true, lectureSeule: Boolean = false, local: Boolean = false) =
        Agenda(id, nom, compte, 0x039BE5, affiche, lectureSeule, local)

    @Test fun `a l'installation, les reglages sont ceux des maquettes`() {
        val r = reglages()
        assertEquals(ModeTheme.SYSTEME, r.theme)
        assertEquals(Accent.SYSTEME, r.accent)
        assertEquals(false, r.couleursDesAgendas)
        assertEquals(DayOfWeek.MONDAY, r.premierJour)
        assertNull(r.langue)
        assertNull(r.accentDeLAgenda(1))
    }

    @Test fun `un reglage change est retrouve a la prochaine ouverture`() {
        reglages().apply {
            theme = ModeTheme.SOMBRE
            accent = Accent.ABRICOT
            couleursDesAgendas = true
            premierJour = DayOfWeek.SUNDAY
            langue = "en"
            choisirLAccentDeLAgenda(3, Accent.GRENAT)
        }
        val relu = reglages()
        assertEquals(ModeTheme.SOMBRE, relu.theme)
        assertEquals(Accent.ABRICOT, relu.accent)
        assertEquals(true, relu.couleursDesAgendas)
        assertEquals(DayOfWeek.SUNDAY, relu.premierJour)
        assertEquals("en", relu.langue)
        assertEquals(Accent.GRENAT, relu.accentDeLAgenda(3))
        // L'accent d'un agenda ne déborde pas sur un autre.
        assertNull(relu.accentDeLAgenda(4))
        relu.langue = null
        assertNull(reglages().langue)
    }

    @Test fun `un agenda prend l'accent choisi a la main, sinon le plus proche de sa couleur`() {
        val r = reglages()
        // Un bleu ciel : rangé dans Torrent.
        assertEquals(AgendaAffiche("Travail", Accent.TORRENT), agendaAffiche(r, 1, "Travail", "camille", 0x039BE5))
        r.choisirLAccentDeLAgenda(1, Accent.GENET)
        assertEquals(AgendaAffiche("Travail", Accent.GENET), agendaAffiche(r, 1, "Travail", "camille", 0x039BE5))
        // Mode « Des agendas » : la couleur d'origine accompagne l'agenda. Un agenda sans nom prend celui de son compte.
        r.couleursDesAgendas = true
        assertEquals(AgendaAffiche("camille", Accent.GENET, 0x039BE5), agendaAffiche(r, 1, "", "camille", 0x039BE5))
    }

    @Test fun `un agenda vert clair reste dans le vert`() {
        assertEquals(Accent.SAPIN, agendaAffiche(reglages(), 1, "Travail", "camille", 0x7CB342).accent)
    }

    @Test fun `un agenda gris recoit Torrent`() {
        assertEquals(Accent.TORRENT, agendaAffiche(reglages(), 1, "Travail", "camille", 0x616161).accent)
    }

    @Test fun `un choix fait avec l'ancienne palette devient l'accent qui le remplace`() {
        val anciens = mapOf(
            "sarcelle" to Accent.TORRENT,
            "bleu" to Accent.GENTIANE,
            "prune" to Accent.GRENAT,
            "cuivre" to Accent.ABRICOT,
            "ocre" to Accent.GENET,
            "vert" to Accent.SAPIN,
        )
        for ((cle, attendu) in anciens) {
            RuntimeEnvironment.getApplication().getSharedPreferences("reglages", 0).edit()
                .putString("accent", cle).putString("accent_agenda_7", cle).commit()
            assertEquals(attendu, reglages().accent)
            assertEquals(attendu, reglages().accentDeLAgenda(7))
        }
    }

    @Test fun `les agendas sont ranges par compte, ceux du telephone seul en dernier`() {
        val ranges = rangerParCompte(
            listOf(
                agenda(4, "Anniversaires", "Local", lectureSeule = true, local = true),
                agenda(1, "Travail", "Nextcloud · camille"),
                agenda(6, "Sorties", "Nextcloud · lea"),
                agenda(2, "Projet", "Nextcloud · camille"),
                agenda(5, "Jours fériés", "Local", affiche = false, lectureSeule = true, local = true),
            ),
        ) { if (it.id == 2L) Accent.SAPIN else Accent.GENTIANE }

        assertEquals(listOf("Nextcloud · camille", "Nextcloud · lea", ""), ranges.map { it.compte })
        assertEquals(listOf(listOf("Travail", "Projet"), listOf("Sorties"), listOf("Anniversaires", "Jours fériés")), ranges.map { c -> c.agendas.map { it.nom } })
        assertEquals(Accent.SAPIN, ranges[0].agendas[1].accent)
        val lus = EtatAgendas.Lus(ranges)
        assertEquals(5, lus.total)
        assertEquals(4, lus.affiches)
        assertEquals(true, ranges[2].agendas[1].lectureSeule)
    }

    @Test fun `sans agenda du telephone seul, pas de groupe vide`() {
        val ranges = rangerParCompte(listOf(agenda(1, "Travail", "Nextcloud · camille"))) { Accent.GENTIANE }
        assertEquals(listOf("Nextcloud · camille"), ranges.map { it.compte })
        assertEquals(0, EtatAgendas.Lus(emptyList()).total)
    }

    @Test fun `la langue se lit depuis son code`() {
        assertEquals(Langue.FRANCAIS, Langue.depuisCode("fr"))
        assertEquals(Langue.ANGLAIS, Langue.depuisCode("en"))
        assertEquals(Langue.SYSTEME, Langue.depuisCode(null))
        assertEquals(Langue.SYSTEME, Langue.depuisCode("de"))
    }
}

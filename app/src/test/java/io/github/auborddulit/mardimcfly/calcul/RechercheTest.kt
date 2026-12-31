package io.github.auborddulit.mardimcfly.calcul

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

/** Quels événements sont trouvés, et où ils se rangent. Données fictives : on est le mercredi 17 juin 2026 à 13:42. */
class RechercheTest {
    private val paris = ZoneId.of("Europe/Paris")
    private fun instant(texte: String) = LocalDateTime.parse(texte).atZone(paris).toInstant().toEpochMilli()
    private val maintenant = instant("2026-06-17T13:42")
    private var numero = 0L

    private fun evenement(titre: String, debut: String, fin: String, lieu: String = "", id: Long = ++numero) =
        Occurrence(id, instant(debut), instant(fin), false, titre, lieu, 1)

    private fun journee(titre: String, premier: String, dernier: String = premier) = Occurrence(
        ++numero, LocalDate.parse(premier).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        LocalDate.parse(dernier).plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(), true, titre, "", 1,
    )

    private fun trouve(saisie: String, o: Occurrence) = correspond(o, motsCherches(saisie))
    private fun ranger(saisie: String, vararg fiches: Fiche, passages: Map<Long, List<Occurrence>> = emptyMap()) =
        ranger(fiches.toList(), motsCherches(saisie), passages, maintenant, paris)

    private fun List<JourAgenda>.titres() = flatMap { j -> j.lignes.map { it.occurrence.titre } }

    @Test fun `la recherche porte sur le titre et sur le lieu`() {
        val o = evenement("Conférence Mobilis", "2026-06-18T10:30", "2026-06-18T17:00", "Lyon, Cité internationale")
        assertTrue(trouve("mobilis", o))
        assertTrue(trouve("lyon", o))
        assertFalse(trouve("paris", o))
    }

    @Test fun `ni les majuscules ni les accents ne comptent, dans les deux sens`() {
        val fete = evenement("Fête d’Anaïs", "2026-06-18T10:00", "2026-06-18T11:00", "Sacré-Cœur")
        for (saisie in listOf("fete", "FÊTE", "anais", "d'anaïs", "coeur", "cœur")) assertTrue(saisie, trouve(saisie, fete))
        assertTrue(trouve("théâtre", evenement("THEATRE", "2026-06-18T10:00", "2026-06-18T11:00")))
    }

    @Test fun `un debut de mot suffit, et chaque mot doit s'y trouver, dans n'importe quel ordre`() {
        val train = evenement("Train Paris → Lyon", "2026-06-18T08:00", "2026-06-18T10:00", "Gare de Lyon")
        assertTrue(trouve("lyo", train))
        assertTrue(trouve("  gare   train ", train))
        assertFalse(trouve("train nantes", train))
    }

    @Test fun `des espaces seuls ne cherchent rien`() {
        assertEquals(emptyList<String>(), motsCherches("   "))
        assertFalse(trouve("  ", evenement("Sport", "2026-06-17T18:00", "2026-06-17T19:00")))
    }

    @Test fun `a venir du plus proche au plus lointain, passes du plus recent au plus ancien`() {
        val t = ranger(
            "lyon",
            Fiche(evenement("Lyon loin", "2026-07-04T09:00", "2026-07-04T18:00"), false),
            Fiche(evenement("Lyon demain", "2026-06-18T08:00", "2026-06-18T10:00"), false),
            Fiche(evenement("Lyon vieux", "2024-05-12T14:00", "2024-05-12T15:00"), false),
            Fiche(evenement("Lyon hier", "2026-06-16T14:00", "2026-06-16T15:00"), false),
            Fiche(evenement("Sport", "2026-06-18T18:00", "2026-06-18T19:00"), false),
        )
        assertEquals(listOf("Lyon demain", "Lyon loin"), t.aVenir.titres())
        assertEquals(listOf("Lyon hier", "Lyon vieux"), t.passes.titres())
        assertEquals(4, t.nombre)
    }

    @Test fun `un evenement en cours est a venir, un evenement fini est passe`() {
        val t = ranger(
            "a",
            Fiche(evenement("a en cours", "2026-06-17T13:00", "2026-06-17T14:00"), false),
            Fiche(evenement("a fini", "2026-06-17T09:00", "2026-06-17T09:30"), false),
            Fiche(journee("a aujourd'hui", "2026-06-17"), false),
            Fiche(journee("a hier", "2026-06-16"), false),
        )
        assertEquals(listOf("a aujourd'hui", "a en cours"), t.aVenir.titres())
        assertEquals(listOf("a fini", "a hier"), t.passes.titres())
    }

    @Test fun `un evenement de plusieurs jours apparait une fois, a son premier jour`() {
        val t = ranger("mobilis", Fiche(journee("Conférence Mobilis", "2026-06-18", "2026-06-20"), false))
        assertEquals(LocalDate.of(2026, 6, 18), t.aVenir.single().jour)
        val ligne = t.aVenir.single().lignes.single()
        assertEquals(1 to 3, ligne.rang to ligne.total)
    }

    @Test fun `un evenement repete n'apparait qu'une fois, a sa prochaine date`() {
        val serie = evenement("Point d'équipe", "2026-06-03T09:00", "2026-06-03T09:30")
        val passages = listOf("03", "10", "17", "24").map { serie.copy(debut = instant("2026-06-${it}T09:00"), fin = instant("2026-06-${it}T09:30")) }
        val t = ranger("equipe", Fiche(serie, true), passages = mapOf(serie.idEvenement to passages))
        assertEquals(1, t.nombre)
        // Celui de ce matin est fini : le prochain est dans une semaine.
        assertEquals(LocalDate.of(2026, 6, 24), t.aVenir.single().jour)
        assertEquals(setOf(serie.idEvenement), t.repetes)
    }

    @Test fun `une serie terminee montre sa derniere date, dans Passes`() {
        val serie = evenement("Cours de poterie", "2026-05-05T19:00", "2026-05-05T21:00")
        val passages = listOf("05", "12", "19").map { serie.copy(debut = instant("2026-05-${it}T19:00"), fin = instant("2026-05-${it}T21:00")) }
        val t = ranger("poterie", Fiche(serie, true), passages = mapOf(serie.idEvenement to passages))
        assertEquals(LocalDate.of(2026, 5, 19), t.passes.single().jour)
        assertTrue(t.aVenir.isEmpty())
    }

    @Test fun `un passage modifie a part ne fait pas une deuxieme ligne`() {
        val serie = evenement("Point d'équipe", "2026-06-03T09:00", "2026-06-03T09:30")
        val suivant = serie.copy(debut = instant("2026-06-24T09:00"), fin = instant("2026-06-24T09:30"))
        val avance = evenement("Point d'équipe", "2026-06-19T15:00", "2026-06-19T15:30")
        val t = ranger("equipe", Fiche(serie, true), Fiche(avance, false, serie = serie.idEvenement), passages = mapOf(serie.idEvenement to listOf(suivant)))
        assertEquals(1, t.nombre)
        assertEquals(LocalDate.of(2026, 6, 19), t.aVenir.single().jour)
        assertEquals(setOf(avance.idEvenement), t.repetes)
    }

    @Test fun `un passage modifie a part que sa serie n'explique pas est montre seul`() {
        val serie = evenement("Point d'équipe", "2026-06-03T09:00", "2026-06-03T09:30")
        val aLyon = evenement("Point d'équipe", "2026-06-24T09:00", "2026-06-24T09:30", "Lyon")
        val t = ranger("lyon", Fiche(serie, true), Fiche(aLyon, false, serie = serie.idEvenement))
        assertEquals(listOf(aLyon), t.aVenir.single().lignes.map { it.occurrence })
        assertEquals(emptySet<Long>(), t.repetes)
    }

    @Test fun `une serie sans aucun passage n'est pas montree`() {
        assertEquals(0, ranger("vide", Fiche(evenement("Vide", "2026-06-03T09:00", "2026-06-03T09:30"), true)).nombre)
    }

    @Test fun `les durees du telephone se lisent`() {
        assertEquals(3_600_000L, lireDuree("PT1H"))
        assertEquals(3_600_000L, lireDuree("P3600S"))
        assertEquals(5_400_000L, lireDuree("+PT1H30M"))
        assertEquals(86_400_000L, lireDuree("P1D"))
        assertEquals(7 * 86_400_000L, lireDuree("P1W"))
        for (illisible in listOf(null, "", "une heure", "-PT1H")) assertEquals(0L, lireDuree(illisible))
    }
}

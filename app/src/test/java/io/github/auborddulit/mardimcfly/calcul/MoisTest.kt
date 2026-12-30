package io.github.auborddulit.mardimcfly.calcul

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset

/** Données fictives : juin 2026, à Paris. */
class MoisTest {
    private val paris = ZoneId.of("Europe/Paris")
    private val juin = YearMonth.of(2026, 6)
    private var numero = 0L

    private fun jour(n: Int, mois: Int = 6) = LocalDate.of(2026, mois, n)
    private fun h(heures: Int, minutes: Int = 0) = LocalTime.of(heures, minutes)

    private fun evenement(titre: String, jour: LocalDate, debut: LocalTime, fin: LocalTime, agenda: Long = 1, jourFin: LocalDate = jour) = Occurrence(
        idEvenement = ++numero,
        debut = LocalDateTime.of(jour, debut).atZone(paris).toInstant().toEpochMilli(),
        fin = LocalDateTime.of(jourFin, fin).atZone(paris).toInstant().toEpochMilli(),
        journee = false, titre = titre, lieu = "", idAgenda = agenda,
    )

    private fun journee(titre: String, premier: LocalDate, dernier: LocalDate = premier, agenda: Long = 1) = Occurrence(
        idEvenement = ++numero,
        debut = premier.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        fin = dernier.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        journee = true, titre = titre, lieu = "", idAgenda = agenda,
    )

    // ----- Les semaines d'un mois

    @Test fun `juin 2026 tient en cinq semaines, du lundi 1er juin au dimanche 5 juillet`() {
        assertEquals(listOf(jour(1), jour(8), jour(15), jour(22), jour(29)), semainesDuMois(juin))
        assertEquals(jour(1) to jour(5, 7), bornesDuMois(juin))
    }

    @Test fun `aout 2026 commence un samedi et demande six semaines`() {
        val aout = YearMonth.of(2026, 8)
        assertEquals(
            listOf(jour(27, 7), jour(3, 8), jour(10, 8), jour(17, 8), jour(24, 8), jour(31, 8)),
            semainesDuMois(aout),
        )
        assertEquals(jour(27, 7) to jour(6, 9), bornesDuMois(aout))
    }

    @Test fun `fevrier 2027 commence un lundi et tient en quatre semaines pile`() {
        val fevrier = YearMonth.of(2027, 2)
        assertEquals(4, semainesDuMois(fevrier).size)
        assertEquals(LocalDate.of(2027, 2, 1) to LocalDate.of(2027, 2, 28), bornesDuMois(fevrier))
    }

    @Test fun `un mois qui finit un dimanche ne prend pas de semaine en trop`() {
        // Mai 2026 finit le dimanche 31 : la dernière semaine commence le lundi 25.
        val mai = YearMonth.of(2026, 5)
        assertEquals(jour(25, 5), semainesDuMois(mai).last())
        assertEquals(jour(27, 4) to jour(31, 5), bornesDuMois(mai))
    }

    @Test fun `avec le dimanche en premier, juin 2026 va du dimanche 31 mai au samedi 4 juillet`() {
        assertEquals(jour(31, 5) to jour(4, 7), bornesDuMois(juin, DayOfWeek.SUNDAY))
        assertEquals(5, semainesDuMois(juin, DayOfWeek.SUNDAY).size)
    }

    @Test fun `le mois de decembre deborde sur l'annee suivante`() {
        val decembre = YearMonth.of(2026, 12)
        assertEquals(LocalDate.of(2026, 11, 30) to LocalDate.of(2027, 1, 3), bornesDuMois(decembre))
    }

    // ----- La grille du mois

    @Test fun `la grille de juin a cinq semaines de sept jours, et sait quels jours sont de juillet`() {
        val m = mois(emptyList(), paris, juin)
        assertEquals(5, m.semaines.size)
        assertTrue(m.semaines.all { it.size == 7 })
        assertEquals(jour(1), m.semaines.first().first().jour)
        assertEquals(jour(5, 7), m.semaines.last().last().jour)
        assertTrue(m.jour(jour(30))!!.dansLeMois)
        assertFalse(m.jour(jour(1, 7))!!.dansLeMois)
        assertNull(m.jour(jour(6, 7)))
    }

    @Test fun `chaque jour porte sa liste, dans l'ordre de la vue Agenda`() {
        val m = mois(
            listOf(
                evenement("Sport", jour(17), h(18), h(19)),
                evenement("Point d'équipe", jour(17), h(9), h(9, 30)),
                journee("Anniversaire de Léa", jour(17)),
                evenement("Dentiste", jour(16), h(8, 30), h(9, 30)),
            ),
            paris, juin,
        )
        assertEquals(listOf("Anniversaire de Léa", "Point d'équipe", "Sport"), m.jour(jour(17))!!.lignes.map { it.occurrence.titre })
        assertEquals(listOf("Dentiste"), m.jour(jour(16))!!.lignes.map { it.occurrence.titre })
        assertEquals(emptyList<LigneAgenda>(), m.jour(jour(18))!!.lignes)
    }

    @Test fun `un evenement de plusieurs jours est sous chaque jour, meme dans le mois voisin`() {
        val vacances = journee("Vacances", jour(29), jour(2, 7))
        val m = mois(listOf(vacances), paris, juin)
        assertEquals(listOf(1, 1, 1, 1, 0, 0, 0), m.semaines.last().map { it.lignes.size })
        // Le même événement vu depuis juillet : le 29 et le 30 juin y sont en gris.
        val juillet = mois(listOf(vacances), paris, YearMonth.of(2026, 7))
        assertEquals(listOf(1, 1, 1, 1, 0, 0, 0), juillet.semaines.first().map { it.lignes.size })
        assertEquals(listOf(false, false, true, true, true, true, true), juillet.semaines.first().map { it.dansLeMois })
    }

    @Test fun `les evenements hors de la grille n'y sont pas`() {
        val m = mois(listOf(evenement("Mai", jour(31, 5), h(9), h(10)), evenement("Juillet", jour(6, 7), h(9), h(10))), paris, juin)
        assertTrue(m.semaines.flatten().all { it.lignes.isEmpty() })
    }

    // ----- Les points de couleur

    private fun lignesDu17(vararg o: Occurrence) = mois(o.toList(), paris, juin).jour(jour(17))!!.lignes

    @Test fun `un point par evenement, de la couleur de son agenda, dans l'ordre de la liste`() {
        val lignes = lignesDu17(
            evenement("Dîner", jour(17), h(20), h(22), agenda = 3),
            evenement("Point d'équipe", jour(17), h(9), h(9, 30), agenda = 1),
            evenement("Revue de sprint", jour(17), h(10), h(11, 30), agenda = 2),
        )
        assertEquals(listOf(1L, 2L, 3L), pointsDuJour(lignes))
    }

    @Test fun `trois evenements du meme agenda donnent trois points de la meme couleur`() {
        val lignes = lignesDu17(
            evenement("A", jour(17), h(9), h(10)), evenement("B", jour(17), h(11), h(12)), evenement("C", jour(17), h(14), h(15)),
        )
        assertEquals(listOf(1L, 1L, 1L), pointsDuJour(lignes))
    }

    @Test fun `pas plus de quatre points, les premiers de la journee`() {
        val lignes = lignesDu17(
            evenement("A", jour(17), h(9), h(10), agenda = 1), evenement("B", jour(17), h(10), h(11), agenda = 2),
            evenement("C", jour(17), h(11), h(12), agenda = 3), evenement("D", jour(17), h(12), h(13), agenda = 4),
            evenement("E", jour(17), h(13), h(14), agenda = 5), evenement("F", jour(17), h(14), h(15), agenda = 6),
        )
        assertEquals(listOf(1L, 2L, 3L, 4L), pointsDuJour(lignes))
    }

    @Test fun `un evenement Journee a son point, en premier`() {
        val lignes = lignesDu17(evenement("Point d'équipe", jour(17), h(9), h(9, 30), agenda = 1), journee("Anniversaire", jour(17), agenda = 5))
        assertEquals(listOf(5L, 1L), pointsDuJour(lignes))
    }

    @Test fun `un jour sans evenement n'a pas de point`() {
        assertEquals(emptyList<Long>(), pointsDuJour(lignesDu17()))
    }

    // ----- Les titres de la semaine dépliée

    @Test fun `jusqu'a trois evenements, tous les titres sont ecrits`() {
        val lignes = lignesDu17(
            evenement("Point d'équipe", jour(17), h(9), h(9, 30)), evenement("Revue de sprint", jour(17), h(10), h(11, 30)),
            evenement("Sport", jour(17), h(18), h(19)),
        )
        val t = titresDuJour(lignes)
        assertEquals(listOf("Point d'équipe", "Revue de sprint", "Sport"), t.lignes.map { it.occurrence.titre })
        assertEquals(0, t.reste)
    }

    @Test fun `avec quatre evenements, trois titres puis plus un, comme sur la maquette`() {
        val lignes = lignesDu17(
            evenement("Point d'équipe", jour(17), h(9), h(9, 30)), evenement("Revue de sprint", jour(17), h(10), h(11, 30)),
            evenement("Appel fournisseur", jour(17), h(15), h(15, 30)), evenement("Sport", jour(17), h(18), h(19)),
        )
        val t = titresDuJour(lignes)
        assertEquals(listOf("Point d'équipe", "Revue de sprint", "Appel fournisseur"), t.lignes.map { it.occurrence.titre })
        assertEquals(1, t.reste)
    }

    @Test fun `un jour vide n'a ni titre ni reste`() {
        assertEquals(TitresDuJour(emptyList(), 0), titresDuJour(emptyList()))
    }

    // ----- Le jour choisi après un balayage

    @Test fun `apres un balayage, le meme numero de jour est choisi`() {
        assertEquals(jour(17, 7), memeJourDuMois(jour(17), YearMonth.of(2026, 7)))
        assertEquals(jour(17, 5), memeJourDuMois(jour(17), YearMonth.of(2026, 5)))
        assertEquals(jour(17), memeJourDuMois(jour(17), juin))
    }

    @Test fun `dans un mois plus court, c'est son dernier jour`() {
        assertEquals(jour(30, 4), memeJourDuMois(jour(31, 3), YearMonth.of(2026, 4)))
        assertEquals(jour(28, 2), memeJourDuMois(jour(31, 1), YearMonth.of(2026, 2)))
        // 2028 est bissextile.
        assertEquals(LocalDate.of(2028, 2, 29), memeJourDuMois(jour(31, 1), YearMonth.of(2028, 2)))
    }
}

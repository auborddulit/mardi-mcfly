package io.github.auborddulit.mardimcfly.calcul

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

/** Données fictives : la semaine du mercredi 17 juin 2026, à Paris. */
class AgendaTest {
    private val paris = ZoneId.of("Europe/Paris")
    private val mercredi17 = LocalDate.of(2026, 6, 17)
    private val du = LocalDate.of(2026, 6, 1)
    private val au = LocalDate.of(2026, 6, 30)
    private var numero = 0L

    private fun jour(n: Int) = LocalDate.of(2026, 6, n)
    private fun h(heures: Int, minutes: Int = 0) = LocalTime.of(heures, minutes)

    /** Un événement avec des heures, données à l'heure de [zone]. */
    private fun evenement(
        titre: String, jourDebut: Int, debut: LocalTime, jourFin: Int, fin: LocalTime,
        zone: ZoneId = paris, lieu: String = "",
    ) = Occurrence(
        idEvenement = ++numero,
        debut = LocalDateTime.of(jour(jourDebut), debut).atZone(zone).toInstant().toEpochMilli(),
        fin = LocalDateTime.of(jour(jourFin), fin).atZone(zone).toInstant().toEpochMilli(),
        journee = false, titre = titre, lieu = lieu, idAgenda = 1,
    )

    /** Un événement « Journée », du [premier] au [dernier] jour compris, comme le téléphone le donne. */
    private fun journee(titre: String, premier: Int, dernier: Int = premier) = Occurrence(
        idEvenement = ++numero,
        debut = jour(premier).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        fin = jour(dernier).plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        journee = true, titre = titre, lieu = "", idAgenda = 1,
    )

    private fun jours(vararg o: Occurrence, zone: ZoneId = paris) = joursAgenda(o.toList(), zone, mercredi17, du, au)

    // ----- Un événement dans la journée

    @Test fun `un evenement d'une demi-heure donne une ligne avec ses heures et sa duree`() {
        val l = lignes(evenement("Point d'équipe", 17, h(9), 17, h(9, 30)), paris, du, au).single()
        assertEquals(jour(17), l.jour)
        assertEquals(Horaire.HEURES, l.horaire)
        assertEquals(h(9), l.heure)
        assertEquals(h(9, 30), l.heureFin)
        assertEquals(30L, l.minutes)
        assertEquals(1, l.total)
    }

    @Test fun `un evenement qui finit a minuit pile ne deborde pas sur le lendemain`() {
        val l = lignes(evenement("Concert", 17, h(21), 18, h(0)), paris, du, au).single()
        assertEquals(jour(17), l.jour)
        assertEquals(Horaire.HEURES, l.horaire)
        assertEquals(h(0), l.heureFin)
        assertEquals(180L, l.minutes)
    }

    @Test fun `un evenement sans duree reste une ligne`() {
        val l = lignes(evenement("Rappel de rendre le livre", 17, h(8), 17, h(8)), paris, du, au).single()
        assertEquals(Horaire.HEURES, l.horaire)
        assertEquals(0L, l.minutes)
    }

    @Test fun `une fin avant le debut est lue comme un evenement sans duree`() {
        val o = evenement("Donnée abîmée", 17, h(10), 17, h(9))
        val l = lignes(o, paris, du, au).single()
        assertEquals(jour(17), l.jour)
        assertEquals(h(10), l.heure)
        assertEquals(0L, l.minutes)
    }

    @Test fun `les heures suivent le fuseau du telephone`() {
        // 15:00 à Paris, c'est 09:00 à New York le même jour.
        val o = evenement("Appel fournisseur", 17, h(15), 17, h(15, 30))
        val l = lignes(o, ZoneId.of("America/New_York"), du, au).single()
        assertEquals(h(9), l.heure)
        assertEquals(jour(17), l.jour)
    }

    @Test fun `un evenement du soir a Paris tombe le lendemain a Tokyo`() {
        val o = evenement("Sport", 17, h(18), 17, h(19))
        val l = lignes(o, ZoneId.of("Asia/Tokyo"), du, au).single()
        assertEquals(jour(18), l.jour)
        assertEquals(h(1), l.heure)
    }

    // ----- « Journée »

    @Test fun `un evenement Journee n'a pas d'heure`() {
        val l = lignes(journee("Anniversaire de Léa", 17), paris, du, au).single()
        assertEquals(jour(17), l.jour)
        assertEquals(Horaire.JOURNEE, l.horaire)
        assertNull(l.heure)
        assertNull(l.heureFin)
    }

    @Test fun `un evenement Journee reste le meme jour dans tous les fuseaux`() {
        val o = journee("Anniversaire de Léa", 17)
        for (zone in listOf("Pacific/Auckland", "Europe/Paris", "America/Los_Angeles", "Pacific/Honolulu")) {
            assertEquals(zone, jour(17), lignes(o, ZoneId.of(zone), du, au).single().jour)
        }
    }

    // ----- Plusieurs jours

    @Test fun `des vacances de trois jours donnent une ligne Journee par jour, numerotee`() {
        val l = lignes(journee("Vacances à Annecy", 20, 22), paris, du, au)
        assertEquals(listOf(jour(20), jour(21), jour(22)), l.map { it.jour })
        assertTrue(l.all { it.horaire == Horaire.JOURNEE })
        assertEquals(listOf(1, 2, 3), l.map { it.rang })
        assertTrue(l.all { it.total == 3 })
    }

    @Test fun `un train de nuit donne debut le soir et fin le matin`() {
        val l = lignes(evenement("Train de nuit Paris → Nice", 17, h(22), 18, h(7, 30)), paris, du, au)
        assertEquals(2, l.size)
        assertEquals(Horaire.DEBUT, l[0].horaire)
        assertEquals(jour(17), l[0].jour)
        assertEquals(h(22), l[0].heure)
        assertNull(l[0].heureFin)
        assertEquals(Horaire.FIN, l[1].horaire)
        assertEquals(jour(18), l[1].jour)
        assertEquals(h(7, 30), l[1].heure)
        assertEquals(listOf(1, 2), l.map { it.rang })
        assertTrue(l.all { it.total == 2 })
    }

    @Test fun `les jours du milieu d'un evenement long sont des jours entiers`() {
        val l = lignes(evenement("Salon du vélo", 18, h(9), 20, h(18)), paris, du, au)
        assertEquals(listOf(Horaire.DEBUT, Horaire.JOURNEE, Horaire.FIN), l.map { it.horaire })
        assertEquals(listOf(jour(18), jour(19), jour(20)), l.map { it.jour })
        assertNull(l[1].heure)
    }

    @Test fun `un evenement long qui finit a minuit s'arrete la veille`() {
        val l = lignes(evenement("Festival", 19, h(18), 21, h(0)), paris, du, au)
        assertEquals(listOf(jour(19), jour(20)), l.map { it.jour })
        assertEquals(listOf(Horaire.DEBUT, Horaire.FIN), l.map { it.horaire })
        assertEquals(h(0), l[1].heure)
    }

    @Test fun `seuls les jours de la periode demandee sont gardes, sans fausser la numerotation`() {
        val o = journee("Vacances d'été", 28, 30).copy(
            fin = LocalDate.of(2026, 7, 5).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        val l = lignes(o, paris, du, au)
        assertEquals(listOf(jour(28), jour(29), jour(30)), l.map { it.jour })
        assertEquals(listOf(1, 2, 3), l.map { it.rang })
        assertTrue(l.all { it.total == 7 })
    }

    @Test fun `un evenement commence avant la periode garde son rang`() {
        val o = journee("Stage", 1, 3).copy(
            debut = LocalDate.of(2026, 5, 30).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        val l = lignes(o, paris, du, au)
        assertEquals(listOf(jour(1), jour(2), jour(3)), l.map { it.jour })
        assertEquals(listOf(3, 4, 5), l.map { it.rang })
    }

    @Test fun `le passage a l'heure d'ete ne cree pas de jour en trop`() {
        // Nuit du 28 au 29 mars 2026 : à Paris, 2 h devient 3 h.
        val debut = LocalDateTime.of(2026, 3, 28, 23, 0).atZone(paris).toInstant().toEpochMilli()
        val fin = LocalDateTime.of(2026, 3, 29, 4, 0).atZone(paris).toInstant().toEpochMilli()
        val o = Occurrence(1, debut, fin, false, "Garde de nuit", "", 1)
        val l = lignes(o, paris, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31))
        assertEquals(listOf(LocalDate.of(2026, 3, 28), LocalDate.of(2026, 3, 29)), l.map { it.jour })
        assertEquals(h(4), l[1].heure)
    }

    // ----- Les jours de la vue Agenda

    @Test fun `les jours sans evenement sont sautes`() {
        val j = jours(
            evenement("Dentiste", 16, h(8, 30), 16, h(9, 30)),
            evenement("Point d'équipe", 17, h(9), 17, h(9, 30)),
            evenement("Démo client", 19, h(11), 19, h(12)),
        )
        assertEquals(listOf(jour(16), jour(17), jour(19)), j.map { it.jour })
    }

    @Test fun `aujourd'hui est toujours la, meme vide`() {
        val j = jours(evenement("Démo client", 19, h(11), 19, h(12)))
        assertEquals(listOf(jour(17), jour(19)), j.map { it.jour })
        assertTrue(j[0].lignes.isEmpty())
    }

    @Test fun `aujourd'hui n'est pas ajoute hors de la periode demandee`() {
        val j = joursAgenda(emptyList(), paris, mercredi17, LocalDate.of(2026, 7, 1), LocalDate.of(2026, 7, 31))
        assertTrue(j.isEmpty())
    }

    @Test fun `dans un jour, Journee vient d'abord, puis l'ordre des heures`() {
        val j = jours(
            evenement("Sport", 17, h(18), 17, h(19)),
            evenement("Point d'équipe", 17, h(9), 17, h(9, 30)),
            journee("Anniversaire de Léa", 17),
            evenement("Revue de sprint", 17, h(10), 17, h(11, 30)),
        ).single()
        assertEquals(listOf("Anniversaire de Léa", "Point d'équipe", "Revue de sprint", "Sport"), j.lignes.map { it.occurrence.titre })
    }

    @Test fun `la fin d'un evenement de la veille se range a son heure de fin`() {
        val j = jours(
            evenement("Conférence Mobilis", 18, h(10, 30), 18, h(17)),
            evenement("Train de nuit Paris → Nice", 17, h(22), 18, h(7, 30)),
        )
        val jeudi = j.first { it.jour == jour(18) }
        assertEquals(listOf(Horaire.FIN, Horaire.HEURES), jeudi.lignes.map { it.horaire })
        assertEquals(listOf(h(7, 30), h(10, 30)), jeudi.lignes.map { it.heure })
    }

    @Test fun `deux evenements a la meme heure sont ranges par titre, toujours pareil`() {
        val a = evenement("Atelier produit", 17, h(14), 17, h(16))
        val b = evenement("Bilan hebdo", 17, h(14), 17, h(16))
        assertEquals(listOf("Atelier produit", "Bilan hebdo"), jours(b, a).single().lignes.map { it.occurrence.titre })
        assertEquals(listOf("Atelier produit", "Bilan hebdo"), jours(a, b).single().lignes.map { it.occurrence.titre })
    }

    @Test fun `un evenement repete garde une ligne par repetition`() {
        val lundi = evenement("Point d'équipe", 15, h(9), 15, h(9, 30)).copy(idEvenement = 7)
        val mercredi = evenement("Point d'équipe", 17, h(9), 17, h(9, 30)).copy(idEvenement = 7)
        assertEquals(listOf(jour(15), jour(17)), jours(lundi, mercredi).map { it.jour })
    }

    // ----- La ligne de l'heure qu'il est

    private fun aujourdHui(vararg o: Occurrence) = jours(*o).first { it.jour == mercredi17 }.lignes

    @Test fun `la ligne de l'heure se place entre ce qui a commence et ce qui vient`() {
        val l = aujourdHui(
            evenement("Point d'équipe", 17, h(9), 17, h(9, 30)),
            evenement("Revue de sprint", 17, h(10), 17, h(11, 30)),
            evenement("Appel fournisseur", 17, h(15), 17, h(15, 30)),
            evenement("Sport", 17, h(18), 17, h(19)),
        )
        assertEquals(2, placeDeMaintenant(l, h(13, 42)))
    }

    @Test fun `avant le premier evenement, la ligne de l'heure est tout en haut`() {
        val l = aujourdHui(evenement("Point d'équipe", 17, h(9), 17, h(9, 30)))
        assertEquals(0, placeDeMaintenant(l, h(7)))
    }

    @Test fun `apres le dernier evenement, la ligne de l'heure est tout en bas`() {
        val l = aujourdHui(evenement("Point d'équipe", 17, h(9), 17, h(9, 30)))
        assertEquals(1, placeDeMaintenant(l, h(23)))
    }

    @Test fun `un evenement qui commence a l'instant est au-dessus de la ligne de l'heure`() {
        val l = aujourdHui(evenement("Appel fournisseur", 17, h(15), 17, h(15, 30)))
        assertEquals(1, placeDeMaintenant(l, h(15)))
    }

    @Test fun `les evenements Journee restent au-dessus de la ligne de l'heure`() {
        val l = aujourdHui(journee("Anniversaire de Léa", 17), evenement("Sport", 17, h(18), 17, h(19)))
        assertEquals(1, placeDeMaintenant(l, h(7)))
    }

    @Test fun `pas de ligne de l'heure un jour vide`() {
        assertNull(placeDeMaintenant(emptyList(), h(13, 42)))
    }

    // ----- « Rien de prévu. »

    @Test fun `il reste quelque chose a venir s'il y a un evenement aujourd'hui ou plus tard`() {
        assertTrue(aQuelqueChoseAVenir(jours(evenement("Sport", 17, h(18), 17, h(19))), mercredi17))
        assertTrue(aQuelqueChoseAVenir(jours(evenement("Démo client", 19, h(11), 19, h(12))), mercredi17))
    }

    @Test fun `rien a venir quand tout est passe`() {
        assertFalse(aQuelqueChoseAVenir(jours(evenement("Dentiste", 16, h(8, 30), 16, h(9, 30))), mercredi17))
        assertFalse(aQuelqueChoseAVenir(jours(), mercredi17))
    }

    // ----- Durées

    @Test fun `une duree se decoupe en heures et minutes`() {
        assertEquals(Duree(0, 30), duree(30))
        assertEquals(Duree(1, 0), duree(60))
        assertEquals(Duree(1, 30), duree(90))
        assertEquals(Duree(6, 30), duree(390))
        assertEquals(Duree(0, 0), duree(0))
    }
}

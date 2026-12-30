package io.github.auborddulit.mardimcfly.calcul

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

/** Quels rappels sonnent, et quand. Données fictives : on est le mercredi 17 juin 2026, à Paris. */
class RappelsTest {
    private val paris = ZoneId.of("Europe/Paris")
    private val vide = MemoireDesRappels()

    /** « 17 09:50 » : l'instant de juin 2026. */
    private fun a(quand: String): Long {
        val (jour, heure) = quand.split(' ')
        return LocalDateTime.parse("2026-06-%02dT%s".format(jour.toInt(), heure)).atZone(paris).toInstant().toEpochMilli()
    }

    private fun evenement(id: Long, debut: String, fin: String) = Occurrence(id, a(debut), a(fin), false, "Revue de sprint", "", 1)

    private fun journee(id: Long, premier: LocalDate, jours: Long = 1) = Occurrence(
        id, premier.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        premier.plusDays(jours).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(), true, "Anniversaire", "", 1,
    )

    private val revue = Rappel(evenement(1, "17 10:00", "17 11:30"), 10)

    private fun verifier(quand: String, memoire: MemoireDesRappels, vararg rappels: Rappel) =
        verifierLesRappels(rappels.toList(), memoire, a(quand), paris)

    // ----- L'heure d'un rappel

    @Test fun `un rappel sonne ses minutes avant le debut, ou apres s'il est regle ainsi`() {
        assertEquals(a("17 09:50"), quandSonne(revue, paris))
        assertEquals(a("17 10:00"), quandSonne(revue.copy(minutes = 0), paris))
        assertEquals(a("16 10:00"), quandSonne(revue.copy(minutes = 24 * 60), paris))
        assertEquals(a("17 10:10"), quandSonne(revue.copy(minutes = -10), paris))
    }

    @Test fun `le rappel d'une Journee sonne a l'heure de la montre, pas en temps universel`() {
        val anniversaire = journee(2, LocalDate.of(2026, 6, 17))
        assertEquals(a("17 09:00"), quandSonne(Rappel(anniversaire, -9 * 60), paris))
        assertEquals(a("16 18:00"), quandSonne(Rappel(anniversaire, 6 * 60), paris))
    }

    @Test fun `le jour du changement d'heure, le rappel de 9 h sonne a 9 h`() {
        for (jour in listOf(LocalDate.of(2026, 3, 29), LocalDate.of(2026, 10, 25))) {
            val attendu = jour.atTime(9, 0).atZone(paris).toInstant().toEpochMilli()
            assertEquals(attendu, quandSonne(Rappel(journee(2, jour), -9 * 60), paris))
        }
    }

    @Test fun `une Journee va de minuit a minuit la ou est le telephone`() {
        val anniversaire = journee(2, LocalDate.of(2026, 6, 17))
        assertEquals(a("17 00:00"), vraiDebut(anniversaire, paris))
        assertEquals(a("18 00:00"), vraieFin(anniversaire, paris))
    }

    // ----- Sonner une fois, et une seule

    @Test fun `avant l'heure, rien ne sonne, et l'app sait quand sera le prochain`() {
        val v = verifier("17 09:49", vide, revue)
        assertTrue(v.aSonner.isEmpty())
        assertEquals(a("17 09:50"), v.prochain)
        assertEquals(setOf(revue.cle), v.memoire.attendus)
    }

    @Test fun `a l'heure, il sonne, puis plus jamais`() {
        val v = verifier("17 09:50", verifier("17 08:00", vide, revue).memoire, revue)
        assertEquals(listOf(revue), v.aSonner)
        assertEquals(listOf(RappelAffiche(1, a("17 10:00"), a("17 09:50"))), v.memoire.affiches)
        assertNull(v.prochain)
        // Le téléphone annonce deux fois, un agenda change, l'app s'ouvre : rien de plus.
        for (quand in listOf("17 09:50", "17 09:51", "17 10:30", "17 14:00", "19 08:00")) {
            assertTrue(quand, verifier(quand, v.memoire, revue).aSonner.isEmpty())
        }
    }

    @Test fun `vu ou pas, un rappel sonne ne revient pas dans la liste a sonner`() {
        val v = verifier("17 09:50", vide, revue)
        val vu = v.memoire.copy(affiches = emptyList())
        val apres = verifier("17 09:55", vu, revue)
        assertTrue(apres.aSonner.isEmpty())
        assertTrue(apres.memoire.affiches.isEmpty())
    }

    @Test fun `pas encore vu, il reste affiche apres la fin de l'evenement`() {
        val v = verifier("17 09:50", vide, revue)
        assertEquals(v.memoire.affiches, verifier("17 12:00", v.memoire, revue).memoire.affiches)
        assertEquals(v.memoire.affiches, verifier("30 12:00", v.memoire).memoire.affiches)
    }

    @Test fun `un evenement deplace sonne de nouveau, a sa nouvelle heure`() {
        val v = verifier("17 09:50", vide, revue)
        val deplacee = Rappel(evenement(1, "17 15:00", "17 16:30"), 10)
        assertTrue(verifier("17 09:52", v.memoire, deplacee).aSonner.isEmpty())
        assertEquals(listOf(deplacee), verifier("17 14:50", v.memoire, deplacee).aSonner)
    }

    @Test fun `un passage mis a part ne sonne pas une deuxieme fois`() {
        val v = verifier("17 09:50", vide, revue)
        // Sa note a été modifiée « Seulement celui-ci » : le téléphone lui donne un nouveau numéro.
        val aPart = Rappel(revue.passage.copy(idEvenement = 99), 10, serie = 1)
        assertTrue(verifier("17 09:52", v.memoire, aPart).aSonner.isEmpty())
    }

    // ----- Ne rien perdre

    @Test fun `telephone eteint, un rappel attendu sonne au redemarrage, meme si l'evenement est fini`() {
        val avant = verifier("16 22:00", vide, revue).memoire
        assertEquals(listOf(revue), verifier("17 14:00", avant, revue).aSonner)
        assertEquals(listOf(revue), verifier("19 08:00", avant, revue).aSonner)
    }

    @Test fun `telephone eteint la nuit, le rappel de la veille au soir sonne le matin`() {
        val train = Rappel(evenement(3, "18 23:00", "18 23:30"), 24 * 60)
        val avant = verifier("17 20:00", vide, train).memoire
        // Le téléphone, lui, l'oublie : il ne revient pas plus de deux heures en arrière.
        assertEquals(listOf(train), verifier("18 07:00", avant, train).aSonner)
    }

    @Test fun `deux rappels manques du meme evenement ne font qu'une notification`() {
        val veille = revue.copy(minutes = 24 * 60)
        val avant = verifier("16 08:00", vide, revue, veille).memoire
        val v = verifier("17 09:55", avant, revue, veille)
        assertEquals(listOf(revue), v.aSonner)
        assertEquals(1, v.memoire.affiches.size)
        assertTrue(verifier("17 09:56", v.memoire, revue, veille).aSonner.isEmpty())
    }

    @Test fun `le deuxieme rappel d'un evenement sonne aussi, a la place du premier`() {
        val veille = revue.copy(minutes = 24 * 60)
        val v = verifier("16 10:00", vide, revue, veille)
        assertEquals(listOf(veille), v.aSonner)
        val ensuite = verifier("17 09:50", v.memoire, revue, veille)
        assertEquals(listOf(revue), ensuite.aSonner)
        assertEquals(listOf(a("17 09:50")), ensuite.memoire.affiches.map { it.sonneA })
    }

    @Test fun `deux evenements a la meme heure sonnent tous les deux`() {
        val autre = Rappel(evenement(2, "17 10:00", "17 10:30"), 10)
        assertEquals(setOf(revue, autre), verifier("17 09:50", vide, revue, autre).aSonner.toSet())
    }

    @Test fun `un evenement supprime pendant que le telephone etait eteint ne sonne pas`() {
        val avant = verifier("16 22:00", vide, revue).memoire
        assertTrue(verifier("17 09:55", avant).aSonner.isEmpty())
    }

    // ----- Ne pas sonner pour rien

    @Test fun `ajoute en retard, il sonne si l'evenement n'est pas fini`() {
        val demiHeure = revue.copy(minutes = 30)
        assertEquals(listOf(demiHeure), verifier("17 09:45", vide, demiHeure).aSonner)
        assertEquals(listOf(demiHeure), verifier("17 11:00", vide, demiHeure).aSonner)
    }

    @Test fun `ajouter un evenement deja fini ne fait rien sonner`() {
        assertTrue(verifier("17 11:31", vide, revue).aSonner.isEmpty())
    }

    @Test fun `ajouter pour demain un rappel d'une semaine avant ne fait rien sonner`() {
        val semaine = Rappel(evenement(4, "18 10:00", "18 11:00"), 7 * 24 * 60)
        val v = verifier("17 09:00", vide, semaine)
        assertTrue(v.aSonner.isEmpty())
        assertTrue(verifier("17 15:00", v.memoire, semaine).aSonner.isEmpty())
    }

    @Test fun `a l'installation, les vieux rappels ne sonnent pas`() {
        val anciens = (1..16).map { Rappel(evenement(it.toLong(), "$it 10:00", "$it 11:00"), 30) }
        assertTrue(verifierLesRappels(anciens, vide, a("17 09:00"), paris).aSonner.isEmpty())
    }

    @Test fun `un rappel regle apres la fin sonne quand meme`() {
        val apres = Rappel(evenement(5, "17 10:00", "17 10:15"), -30)
        assertEquals(listOf(apres), verifier("17 10:30", vide, apres).aSonner)
    }

    // ----- La mémoire reste petite

    @Test fun `les vieux rappels sonnes sont oublies, sans pouvoir sonner de nouveau`() {
        val v = verifier("17 09:50", vide, revue)
        val plusTard = verifier("26 09:50", v.memoire, revue)
        assertTrue(plusTard.memoire.sonnes.isEmpty())
        assertTrue(plusTard.aSonner.isEmpty())
        assertTrue(verifier("26 09:51", plusTard.memoire, revue).aSonner.isEmpty())
    }
}

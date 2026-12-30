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

/** Données fictives : le déjeuner du vendredi 19 juin 2026 de la maquette 07, à Paris. */
class FormulaireTest {
    private val paris = ZoneId.of("Europe/Paris")
    private val mercredi17 = LocalDate.of(2026, 6, 17)
    private val vendredi19 = LocalDate.of(2026, 6, 19)
    private val maintenant = LocalDateTime.of(mercredi17, LocalTime.of(13, 42))
    private fun le(jour: Int, heure: String) = LocalDateTime.of(LocalDate.of(2026, 6, jour), LocalTime.parse(heure))
    private fun ms(jour: Int, heure: String, zone: ZoneId = paris) = le(jour, heure).atZone(zone).toInstant().toEpochMilli()
    private fun minuitUTC(jour: Int, mois: Int = 6) = LocalDate.of(2026, mois, jour).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    private val dejeuner = Saisie("Déjeuner avec Inès", false, le(19, "12:30"), le(19, "13:30"), "Le Bouchon", "", 3)

    // ----- Ce que le formulaire propose au départ

    @Test fun `un nouvel evenement dure une heure et recoit le rappel 30 min avant`() {
        val s = nouvelleSaisie(vendredi19, null, maintenant, idAgenda = 3)
        assertEquals(le(19, "09:00"), s.debut)
        assertEquals(le(19, "10:00"), s.fin)
        assertEquals(listOf(30), s.rappelsChoisis)
        assertEquals("", s.titre)
        assertFalse(s.journee)
        assertEquals(3L, s.idAgenda)
    }

    @Test fun `aujourd'hui, il commence a la prochaine demi-heure`() {
        assertEquals(le(17, "14:00"), nouvelleSaisie(mercredi17, null, maintenant, 1).debut)
        assertEquals(le(17, "10:30"), nouvelleSaisie(mercredi17, null, le(17, "10:00"), 1).debut)
        assertEquals(le(17, "10:30"), nouvelleSaisie(mercredi17, null, le(17, "10:29"), 1).debut)
        assertEquals(le(17, "00:30"), nouvelleSaisie(mercredi17, null, le(17, "00:00"), 1).debut)
    }

    @Test fun `tard le soir, il reste aujourd'hui, a 23 h`() {
        val s = nouvelleSaisie(mercredi17, null, le(17, "23:50"), 1)
        assertEquals(le(17, "23:00"), s.debut)
        assertEquals(le(18, "00:00"), s.fin)
    }

    @Test fun `apres un appui long sur la mini-grille, il commence a l'heure touchee`() {
        val s = nouvelleSaisie(vendredi19, LocalTime.of(15, 30), maintenant, 1)
        assertEquals(le(19, "15:30"), s.debut)
        assertEquals(le(19, "16:30"), s.fin)
        // Même aujourd'hui, et même pour une heure déjà passée : c'est l'heure touchée qui compte.
        assertEquals(le(17, "08:00"), nouvelleSaisie(mercredi17, LocalTime.of(8, 0), maintenant, 1).debut)
    }

    // ----- Quand une date ou une heure change

    @Test fun `changer l'heure du debut deplace la fin, la duree ne change pas`() {
        val s = dejeuner.avecHeureDeDebut(LocalTime.of(19, 0))
        assertEquals(le(19, "19:00"), s.debut)
        assertEquals(le(19, "20:00"), s.fin)
    }

    @Test fun `un debut tard le soir pousse la fin au lendemain`() {
        val s = dejeuner.avecHeureDeDebut(LocalTime.of(23, 30))
        assertEquals(le(20, "00:30"), s.fin)
        assertFalse(s.finAvantDebut)
    }

    @Test fun `changer la date du debut deplace la fin d'autant de jours`() {
        val s = dejeuner.copy(fin = le(21, "18:00")).avecDateDeDebut(LocalDate.of(2026, 6, 29))
        assertEquals(le(29, "12:30"), s.debut)
        assertEquals(LocalDateTime.of(2026, 7, 1, 18, 0), s.fin)
    }

    @Test fun `changer la fin ne touche pas au debut`() {
        val s = dejeuner.avecHeureDeFin(LocalTime.of(15, 0)).avecDateDeFin(LocalDate.of(2026, 6, 20))
        assertEquals(le(19, "12:30"), s.debut)
        assertEquals(le(20, "15:00"), s.fin)
    }

    @Test fun `une fin avant le debut est une erreur, pas une fin egale au debut`() {
        assertTrue(dejeuner.avecHeureDeFin(LocalTime.of(11, 30)).finAvantDebut)
        assertTrue(dejeuner.avecDateDeFin(LocalDate.of(2026, 6, 18)).finAvantDebut)
        assertFalse(dejeuner.avecHeureDeFin(LocalTime.of(12, 30)).finAvantDebut)
        assertFalse(dejeuner.finAvantDebut)
    }

    @Test fun `tant que la fin est avant le debut, changer le debut ne la deplace pas`() {
        val fautif = dejeuner.avecHeureDeFin(LocalTime.of(11, 30))
        val corrige = fautif.avecHeureDeDebut(LocalTime.of(10, 0))
        assertEquals(le(19, "11:30"), corrige.fin)
        assertFalse(corrige.finAvantDebut)
    }

    @Test fun `pour une Journee, seules les dates comptent`() {
        val anniversaire = dejeuner.copy(journee = true, debut = le(17, "09:00"), fin = le(17, "08:00"))
        // La fin est le même jour : pas d'erreur, même si son heure gardée est avant.
        assertFalse(anniversaire.finAvantDebut)
        assertTrue(anniversaire.avecDateDeFin(LocalDate.of(2026, 6, 16)).finAvantDebut)
        // Trois jours restent trois jours.
        val vacances = anniversaire.avecDateDeFin(vendredi19).avecDateDeDebut(LocalDate.of(2026, 6, 22))
        assertEquals(LocalDate.of(2026, 6, 22), vacances.debut.toLocalDate())
        assertEquals(LocalDate.of(2026, 6, 24), vacances.fin.toLocalDate())
    }

    // ----- Les rappels

    @Test fun `allumer Toute la journee montre le rappel du jour meme a 9 h, l'eteindre rend les 30 min`() {
        val journee = dejeuner.copy(journee = true)
        assertEquals(listOf(-540), journee.rappelsChoisis)
        assertEquals(listOf(30), journee.copy(journee = false).rappelsChoisis)
    }

    @Test fun `les rappels coches pour une sorte d'evenement ne touchent pas l'autre`() {
        val s = dejeuner.avecRappels(listOf(1440, 30, 30))
        assertEquals(listOf(30, 1440), s.rappelsChoisis)
        assertEquals(listOf(-540), s.copy(journee = true).rappelsChoisis)
        val journee = s.copy(journee = true).avecRappels(emptyList())
        assertEquals(emptyList<Int>(), journee.rappelsChoisis)
        assertEquals(listOf(30, 1440), journee.copy(journee = false).rappelsChoisis)
    }

    @Test fun `la boite propose la liste de la maquette, plus les delais deja choisis`() {
        assertEquals(listOf(0, 10, 30, 60, 1440), rappelsAProposer(false, listOf(30)))
        assertEquals(listOf(0, 10, 30, 60, 120, 1440, 2880), rappelsAProposer(false, listOf(120, 2880, 30)))
        assertEquals(listOf(-540, 360, 900, 9540), rappelsAProposer(true, emptyList()))
        assertEquals(listOf(-540, 360, 900, 1440, 9540), rappelsAProposer(true, listOf(1440)))
    }

    @Test fun `Autre rappel, 2 heures font 120 minutes`() {
        assertEquals(120, rappelSaisi("2", UniteDeRappel.HEURES, false))
        assertEquals(45, rappelSaisi(" 45 ", UniteDeRappel.MINUTES, false))
        assertEquals(4320, rappelSaisi("3", UniteDeRappel.JOURS, false))
        assertEquals(0, rappelSaisi("0", UniteDeRappel.MINUTES, false))
        assertEquals(listOf(UniteDeRappel.MINUTES, UniteDeRappel.HEURES, UniteDeRappel.JOURS), unitesDeRappel(false))
    }

    @Test fun `Autre rappel d'une Journee, a 9 h, des jours ou des semaines avant`() {
        // 3 jours avant à 9:00 : 3 jours avant minuit, moins 9 heures.
        assertEquals(3 * 1440 - 540, rappelSaisi("3", UniteDeRappel.JOURS, true))
        assertEquals(RappelDeJournee(3, LocalTime.of(9, 0)), rappelDeJournee(3 * 1440 - 540))
        assertEquals(14 * 1440 - 540, rappelSaisi("2", UniteDeRappel.SEMAINES, true))
        assertEquals(-540, rappelSaisi("0", UniteDeRappel.JOURS, true))
        assertEquals(listOf(UniteDeRappel.JOURS, UniteDeRappel.SEMAINES), unitesDeRappel(true))
    }

    @Test fun `Autre rappel, une saisie qui n'est pas un nombre ne donne rien`() {
        assertNull(rappelSaisi("", UniteDeRappel.HEURES, false))
        assertNull(rappelSaisi("deux", UniteDeRappel.HEURES, false))
        assertNull(rappelSaisi("-5", UniteDeRappel.MINUTES, false))
        assertNull(rappelSaisi("1,5", UniteDeRappel.HEURES, false))
        assertNull(rappelSaisi("1000", UniteDeRappel.MINUTES, false))
        // Plus d'un an d'avance : refusé.
        assertNull(rappelSaisi("999", UniteDeRappel.SEMAINES, true))
    }

    @Test fun `le rappel d'une Journee se lit en jours avant et en heure`() {
        assertEquals(RappelDeJournee(0, LocalTime.of(9, 0)), rappelDeJournee(-540))
        assertEquals(RappelDeJournee(1, LocalTime.of(18, 0)), rappelDeJournee(360))
        assertEquals(RappelDeJournee(1, LocalTime.of(9, 0)), rappelDeJournee(900))
        assertEquals(RappelDeJournee(7, LocalTime.of(9, 0)), rappelDeJournee(9540))
        // Des rappels créés ailleurs : à minuit pile, 30 min avant minuit, 1 jour avant minuit.
        assertEquals(RappelDeJournee(0, LocalTime.MIDNIGHT), rappelDeJournee(0))
        assertEquals(RappelDeJournee(1, LocalTime.of(23, 30)), rappelDeJournee(30))
        assertEquals(RappelDeJournee(1, LocalTime.MIDNIGHT), rappelDeJournee(1440))
        assertEquals(RappelDeJournee(2, LocalTime.of(23, 59)), rappelDeJournee(1441))
        // Un rappel après le premier jour ne se dit pas ainsi.
        assertNull(rappelDeJournee(-1440))
    }

    @Test fun `les rappels proposes pour une Journee sont ceux annonces`() {
        assertEquals(
            listOf(RappelDeJournee(0, LocalTime.of(9, 0)), RappelDeJournee(1, LocalTime.of(18, 0)), RappelDeJournee(1, LocalTime.of(9, 0)), RappelDeJournee(7, LocalTime.of(9, 0))),
            RAPPELS_PROPOSES_JOURNEE.map { rappelDeJournee(it) },
        )
        assertEquals(RappelDeJournee(0, LocalTime.of(9, 0)), rappelDeJournee(RAPPEL_D_OFFICE_JOURNEE))
    }

    // ----- Ce qui est écrit dans l'agenda

    @Test fun `un evenement a heures est ecrit dans le fuseau du telephone`() {
        val e = dejeuner.copy(titre = "  Déjeuner avec Inès ", note = " Réserver pour deux.\n").aEcrire(paris)
        assertEquals(ms(19, "12:30"), e.debut)
        assertEquals(ms(19, "13:30"), e.fin)
        assertEquals("Europe/Paris", e.fuseau)
        assertFalse(e.journee)
        assertEquals("Déjeuner avec Inès", e.titre)
        assertEquals("Le Bouchon", e.lieu)
        assertEquals("Réserver pour deux.", e.note)
        assertEquals(3L, e.idAgenda)
        assertEquals(listOf(30), e.rappels)
    }

    @Test fun `la meme saisie, dans un autre fuseau, donne un autre instant`() {
        val montreal = ZoneId.of("America/Montreal")
        assertEquals(ms(19, "12:30", montreal), dejeuner.aEcrire(montreal).debut)
        assertEquals(6 * 3600_000L, dejeuner.aEcrire(montreal).debut - dejeuner.aEcrire(paris).debut)
    }

    @Test fun `une Journee va de minuit a minuit en temps universel, le lendemain du dernier jour`() {
        val anniversaire = dejeuner.copy(journee = true, debut = le(17, "09:00"), fin = le(17, "10:00"))
        val e = anniversaire.aEcrire(paris)
        assertEquals(minuitUTC(17), e.debut)
        assertEquals(minuitUTC(18), e.fin)
        assertEquals("UTC", e.fuseau)
        assertTrue(e.journee)
        assertEquals(listOf(-540), e.rappels)
        // Trois jours, du 29 juin au 1er juillet : la fin écrite est le 2 juillet à minuit.
        val vacances = anniversaire.copy(debut = le(29, "09:00"), fin = LocalDateTime.of(2026, 7, 1, 9, 0)).aEcrire(paris)
        assertEquals(minuitUTC(29), vacances.debut)
        assertEquals(minuitUTC(2, mois = 7), vacances.fin)
    }

    @Test fun `la nuit du changement d'heure, une heure qui n'existe pas est decalee, sans planter`() {
        // Le 29 mars 2026 à Paris, on passe de 2:00 à 3:00 : 2:30 n'existe pas.
        val s = Saisie("Veille", false, LocalDateTime.of(2026, 3, 29, 2, 30), LocalDateTime.of(2026, 3, 29, 3, 30), idAgenda = 1)
        val e = s.aEcrire(paris)
        assertEquals(LocalDateTime.of(2026, 3, 29, 3, 30).atZone(paris).toInstant().toEpochMilli(), e.debut)
        assertTrue(e.fin >= e.debut)
    }

    // ----- Modifier ou dupliquer un événement qui existe

    @Test fun `modifier un evenement a heures remplit le formulaire avec ce qu'il contient`() {
        val s = saisieDepuis("Déjeuner avec Inès", "Le Bouchon", "Réserver pour deux.", false, ms(19, "12:30"), ms(19, "13:30"), 3, listOf(1440, 30), paris)
        assertEquals(dejeuner.copy(note = "Réserver pour deux.", rappels = listOf(30, 1440)), s)
        // Rien n'a changé : ce qui serait écrit est ce qui était déjà là.
        val e = s.aEcrire(paris)
        assertEquals(ms(19, "12:30"), e.debut)
        assertEquals(ms(19, "13:30"), e.fin)
        assertEquals(listOf(30, 1440), e.rappels)
    }

    @Test fun `modifier une Journee de trois jours retrouve son dernier jour`() {
        val s = saisieDepuis("Séminaire", "", "", true, minuitUTC(17), minuitUTC(20), 1, listOf(900), paris)
        assertTrue(s.journee)
        assertEquals(LocalDate.of(2026, 6, 17), s.debut.toLocalDate())
        assertEquals(LocalDate.of(2026, 6, 19), s.fin.toLocalDate())
        assertEquals(listOf(900), s.rappelsChoisis)
        // Écrit à nouveau, c'est la même chose.
        assertEquals(minuitUTC(17), s.aEcrire(paris).debut)
        assertEquals(minuitUTC(20), s.aEcrire(paris).fin)
        // Repassée à heures : de 9:00 à 10:00, avec le rappel d'office.
        val aHeures = s.copy(journee = false)
        assertEquals(le(17, "09:00"), aHeures.debut)
        assertEquals(listOf(30), aHeures.rappelsChoisis)
        assertFalse(aHeures.finAvantDebut)
    }

    @Test fun `une Journee rangee a minuit dans un fuseau lointain garde son jour`() {
        // Le téléphone range une « Journée » en temps universel : à Los Angeles, c'est toujours le 17.
        val s = saisieDepuis("Anniversaire de Léa", "", "", true, minuitUTC(17), minuitUTC(18), 1, emptyList(), ZoneId.of("America/Los_Angeles"))
        assertEquals(LocalDate.of(2026, 6, 17), s.debut.toLocalDate())
        assertEquals(LocalDate.of(2026, 6, 17), s.fin.toLocalDate())
    }

    @Test fun `un evenement sans rappel n'en recoit aucun, meme en changeant de sorte`() {
        val s = saisieDepuis("Marché", "", "", false, ms(20, "10:00"), ms(20, "11:00"), 1, emptyList(), paris)
        assertEquals(emptyList<Int>(), s.rappelsChoisis)
        assertEquals(emptyList<Int>(), s.copy(journee = true).rappelsChoisis)
    }

    @Test fun `un evenement dont la fin est avant le debut s'ouvre sans erreur`() {
        val s = saisieDepuis("Cassé", "", "", false, ms(19, "12:30"), ms(19, "11:00"), 1, emptyList(), paris)
        assertFalse(s.finAvantDebut)
        assertEquals(s.debut, s.fin)
    }

    // ----- Le calendrier où l'on choisit une date

    @Test fun `juin 2026 commence un lundi, cinq lignes pleines`() {
        val cases = casesDuMois(YearMonth.of(2026, 6), DayOfWeek.MONDAY)
        assertEquals(35, cases.size)
        assertEquals(LocalDate.of(2026, 6, 1), cases[0])
        assertEquals(LocalDate.of(2026, 6, 30), cases[29])
        assertEquals(listOf(null, null, null, null, null), cases.drop(30))
    }

    @Test fun `avec le dimanche en premier, juin 2026 commence dans la deuxieme case`() {
        val cases = casesDuMois(YearMonth.of(2026, 6), DayOfWeek.SUNDAY)
        assertNull(cases[0])
        assertEquals(LocalDate.of(2026, 6, 1), cases[1])
        // Le dimanche 7 est en tête de la deuxième ligne.
        assertEquals(LocalDate.of(2026, 6, 7), cases[7])
        assertEquals(35, cases.size)
    }

    @Test fun `un mois qui deborde prend six lignes, fevrier 2027 en prend quatre`() {
        // Août 2026 commence un samedi : 5 cases vides, 31 jours, donc 6 lignes.
        val aout = casesDuMois(YearMonth.of(2026, 8), DayOfWeek.MONDAY)
        assertEquals(42, aout.size)
        assertEquals(31, aout.count { it != null })
        // Février 2027 : 28 jours, du lundi 1er au dimanche 28.
        val fevrier = casesDuMois(YearMonth.of(2027, 2), DayOfWeek.MONDAY)
        assertEquals(28, fevrier.size)
        assertTrue(fevrier.all { it != null })
    }

    // ----- Qui peut modifier

    @Test fun `un agenda en lecture seule reste en lecture seule`() {
        assertFalse(peutEtreModifie(lectureSeule = true, aDesInvites = false, organisateur = null, proprietaire = "camille@exemple.fr", invitesPeuventModifier = true))
    }

    @Test fun `un evenement sans invites se modifie, quel que soit l'organisateur ecrit`() {
        assertTrue(peutEtreModifie(false, aDesInvites = false, organisateur = "import@exemple.fr", proprietaire = "camille@exemple.fr", invitesPeuventModifier = false))
        assertTrue(peutEtreModifie(false, aDesInvites = true, organisateur = "", proprietaire = "camille@exemple.fr", invitesPeuventModifier = false))
    }

    @Test fun `un evenement que j'organise se modifie, meme avec des invites`() {
        assertTrue(peutEtreModifie(false, aDesInvites = true, organisateur = "Camille@Exemple.fr ", proprietaire = "camille@exemple.fr", invitesPeuventModifier = false))
    }

    @Test fun `un evenement organise par quelqu'un d'autre ne se modifie pas, sauf permission`() {
        assertFalse(peutEtreModifie(false, aDesInvites = true, organisateur = "ines@exemple.fr", proprietaire = "camille@exemple.fr", invitesPeuventModifier = false))
        assertFalse(peutEtreModifie(false, aDesInvites = true, organisateur = "ines@exemple.fr", proprietaire = null, invitesPeuventModifier = false))
        assertTrue(peutEtreModifie(false, aDesInvites = true, organisateur = "ines@exemple.fr", proprietaire = "camille@exemple.fr", invitesPeuventModifier = true))
    }

    // ----- La répétition (morceau 7)

    private val chaqueVendredi = Repetition.Simple(Frequence.SEMAINE, jours = listOf(JourDeRepetition(DayOfWeek.FRIDAY)))

    @Test fun `un nouvel evenement ne se repete pas`() {
        assertNull(nouvelleSaisie(vendredi19, null, maintenant, 3).repetition)
        assertNull(dejeuner.aEcrire(paris).regle)
    }

    @Test fun `la repetition choisie est ecrite comme une regle`() {
        assertEquals("FREQ=WEEKLY;WKST=MO;BYDAY=FR", dejeuner.copy(repetition = chaqueVendredi).aEcrire(paris).regle)
        // La fin d'une Journée répétée s'écrit en date seule.
        val journee = dejeuner.copy(journee = true, repetition = Repetition.Simple(Frequence.JOUR, jusquAu = LocalDate.of(2026, 6, 30)))
        assertEquals("FREQ=DAILY;UNTIL=20260630", journee.aEcrire(paris).regle)
        assertEquals("FREQ=DAILY;UNTIL=20260630T215959Z", journee.copy(journee = false).aEcrire(paris).regle)
    }

    @Test fun `une regle creee ailleurs est gardee telle quelle quand le formulaire ne sait pas la changer`() {
        assertEquals("FREQ=MONTHLY;BYDAY=MO,TU;BYSETPOS=-1", dejeuner.aEcrire(paris, "FREQ=MONTHLY;BYDAY=MO,TU;BYSETPOS=-1").regle)
        // Une répétition choisie dans le formulaire passe avant.
        assertEquals("FREQ=WEEKLY;WKST=MO;BYDAY=FR", dejeuner.copy(repetition = chaqueVendredi).aEcrire(paris, "FREQ=DAILY").regle)
    }

    @Test fun `changer la date du debut fait suivre la repetition`() {
        val samedi = dejeuner.copy(repetition = chaqueVendredi).avecDateDeDebut(LocalDate.of(2026, 6, 20))
        assertEquals(Repetition.Simple(Frequence.SEMAINE, jours = listOf(JourDeRepetition(DayOfWeek.SATURDAY))), samedi.repetition)
        val le20 = dejeuner.copy(repetition = Repetition.Simple(Frequence.MOIS, joursDuMois = listOf(19))).avecDateDeDebut(LocalDate.of(2026, 6, 20))
        assertEquals(Repetition.Simple(Frequence.MOIS, joursDuMois = listOf(20)), le20.repetition)
        // Changer seulement l'heure ne touche pas à la répétition.
        assertEquals(chaqueVendredi, dejeuner.copy(repetition = chaqueVendredi).avecHeureDeDebut(LocalTime.of(14, 0)).repetition)
    }

    @Test fun `le formulaire d'un evenement repete est rempli avec sa repetition`() {
        val s = saisieDepuis("Revue", "", "", false, ms(17, "10:00"), ms(17, "11:30"), 2, listOf(10), paris, Repetition.Simple(Frequence.JOUR, 2))
        assertEquals(Repetition.Simple(Frequence.JOUR, 2), s.repetition)
    }

    @Test fun `une repetition qui s'arrete avant le debut se voit`() {
        val jusquAu19 = dejeuner.copy(repetition = Repetition.Simple(Frequence.JOUR, jusquAu = vendredi19))
        assertEquals(false, jusquAu19.repetitionFinieAvantDebut)
        assertEquals(true, jusquAu19.avecDateDeDebut(LocalDate.of(2026, 6, 20)).repetitionFinieAvantDebut)
        assertEquals(false, dejeuner.repetitionFinieAvantDebut)
        assertEquals(false, dejeuner.copy(repetition = Repetition.Simple(Frequence.JOUR, fois = 3)).repetitionFinieAvantDebut)
    }
}

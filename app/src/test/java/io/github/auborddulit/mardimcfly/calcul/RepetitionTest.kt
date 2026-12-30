package io.github.auborddulit.mardimcfly.calcul

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.LocalDateTime
import java.time.ZoneId

/** Données fictives : un événement dont le premier passage est le mercredi 17 juin 2026, à Paris. */
class RepetitionTest {
    private val paris = ZoneId.of("Europe/Paris")
    private val mercredi17 = LocalDate.of(2026, 6, 17)

    private fun lire(regle: String?, datesEnPlus: String? = null, debut: LocalDate = mercredi17) =
        lireRepetition(regle, datesEnPlus, debut, paris)

    private fun jours(vararg jours: DayOfWeek) = jours.map { JourDeRepetition(it) }

    // ----- Pas de répétition

    @Test fun `sans regle, l'evenement ne se repete pas`() {
        assertNull(lire(null))
        assertNull(lire(""))
        assertNull(lire("   "))
    }

    // ----- Chaque jour

    @Test fun `chaque jour`() {
        assertEquals(Repetition.Simple(Frequence.JOUR), lire("FREQ=DAILY"))
    }

    @Test fun `tous les 3 jours`() {
        assertEquals(Repetition.Simple(Frequence.JOUR, intervalle = 3), lire("FREQ=DAILY;INTERVAL=3"))
    }

    @Test fun `chaque jour, 10 fois`() {
        assertEquals(Repetition.Simple(Frequence.JOUR, fois = 10), lire("FREQ=DAILY;COUNT=10"))
    }

    @Test fun `chaque jour mais seulement certains jours est une repetition particuliere`() {
        assertEquals(Repetition.Particuliere, lire("FREQ=DAILY;BYDAY=MO,TU,WE,TH,FR"))
    }

    // ----- Chaque semaine

    @Test fun `chaque semaine, le jour ecrit`() {
        assertEquals(Repetition.Simple(Frequence.SEMAINE, jours = jours(DayOfWeek.WEDNESDAY)), lire("FREQ=WEEKLY;BYDAY=WE"))
    }

    @Test fun `chaque semaine sans jour ecrit, c'est le jour du premier passage`() {
        assertEquals(Repetition.Simple(Frequence.SEMAINE, jours = jours(DayOfWeek.WEDNESDAY)), lire("FREQ=WEEKLY"))
        assertEquals(
            Repetition.Simple(Frequence.SEMAINE, jours = jours(DayOfWeek.SATURDAY)),
            lire("FREQ=WEEKLY", debut = LocalDate.of(2026, 6, 20)),
        )
    }

    @Test fun `toutes les 2 semaines, le mercredi, comme sur la maquette 06`() {
        assertEquals(
            Repetition.Simple(Frequence.SEMAINE, intervalle = 2, jours = jours(DayOfWeek.WEDNESDAY)),
            lire("FREQ=WEEKLY;INTERVAL=2;BYDAY=WE;WKST=MO"),
        )
    }

    @Test fun `plusieurs jours de la semaine sont ranges du lundi au dimanche, sans doublon`() {
        assertEquals(
            Repetition.Simple(Frequence.SEMAINE, jours = jours(DayOfWeek.MONDAY, DayOfWeek.THURSDAY, DayOfWeek.SUNDAY)),
            lire("FREQ=WEEKLY;BYDAY=TH,SU,MO,TH"),
        )
    }

    @Test fun `la regle peut commencer par son nom, en minuscules, avec des espaces`() {
        assertEquals(
            Repetition.Simple(Frequence.SEMAINE, intervalle = 2, jours = jours(DayOfWeek.WEDNESDAY)),
            lire("RRULE:freq=weekly; interval=2 ;byday=we"),
        )
    }

    @Test fun `un rang devant un jour, chaque semaine, est une repetition particuliere`() {
        assertEquals(Repetition.Particuliere, lire("FREQ=WEEKLY;BYDAY=2WE"))
    }

    // ----- Chaque mois

    @Test fun `chaque mois sans jour ecrit, c'est le numero du premier passage`() {
        assertEquals(Repetition.Simple(Frequence.MOIS, joursDuMois = listOf(17)), lire("FREQ=MONTHLY"))
    }

    @Test fun `chaque mois, le 1er et le 15`() {
        assertEquals(Repetition.Simple(Frequence.MOIS, joursDuMois = listOf(1, 15)), lire("FREQ=MONTHLY;BYMONTHDAY=15,1"))
    }

    @Test fun `chaque mois, le dernier jour, range apres les numeros`() {
        assertEquals(Repetition.Simple(Frequence.MOIS, joursDuMois = listOf(-1)), lire("FREQ=MONTHLY;BYMONTHDAY=-1"))
        assertEquals(Repetition.Simple(Frequence.MOIS, joursDuMois = listOf(15, -1)), lire("FREQ=MONTHLY;BYMONTHDAY=-1,15"))
    }

    @Test fun `chaque mois, l'avant-dernier jour est une repetition particuliere`() {
        assertEquals(Repetition.Particuliere, lire("FREQ=MONTHLY;BYMONTHDAY=-2"))
        assertEquals(Repetition.Particuliere, lire("FREQ=MONTHLY;BYMONTHDAY=32"))
    }

    @Test fun `chaque mois, le 2e mardi`() {
        assertEquals(
            Repetition.Simple(Frequence.MOIS, jours = listOf(JourDeRepetition(DayOfWeek.TUESDAY, 2))),
            lire("FREQ=MONTHLY;BYDAY=2TU"),
        )
        assertEquals(
            Repetition.Simple(Frequence.MOIS, jours = listOf(JourDeRepetition(DayOfWeek.TUESDAY, 2))),
            lire("FREQ=MONTHLY;BYDAY=+2TU"),
        )
    }

    @Test fun `chaque mois, le dernier vendredi`() {
        assertEquals(
            Repetition.Simple(Frequence.MOIS, jours = listOf(JourDeRepetition(DayOfWeek.FRIDAY, -1))),
            lire("FREQ=MONTHLY;BYDAY=-1FR"),
        )
    }

    @Test fun `tous les 3 mois, le 17, jusqu'au 30 juin 2027`() {
        assertEquals(
            Repetition.Simple(Frequence.MOIS, intervalle = 3, joursDuMois = listOf(17), jusquAu = LocalDate.of(2027, 6, 30)),
            lire("FREQ=MONTHLY;INTERVAL=3;BYMONTHDAY=17;UNTIL=20270630"),
        )
    }

    @Test fun `chaque mois, des cas que l'app ne sait pas dire`() {
        // Tous les mardis du mois, deux jours avec un rang, l'avant-dernier lundi, un jour et un numéro, certains mois.
        assertEquals(Repetition.Particuliere, lire("FREQ=MONTHLY;BYDAY=TU"))
        assertEquals(Repetition.Particuliere, lire("FREQ=MONTHLY;BYDAY=1MO,3MO"))
        assertEquals(Repetition.Particuliere, lire("FREQ=MONTHLY;BYDAY=-2MO"))
        assertEquals(Repetition.Particuliere, lire("FREQ=MONTHLY;BYDAY=2TU;BYMONTHDAY=10"))
        assertEquals(Repetition.Particuliere, lire("FREQ=MONTHLY;BYMONTH=6"))
        assertEquals(Repetition.Particuliere, lire("FREQ=MONTHLY;BYDAY=MO,TU,WE,TH,FR;BYSETPOS=-1"))
    }

    // ----- Chaque année

    @Test fun `chaque annee`() {
        assertEquals(Repetition.Simple(Frequence.ANNEE), lire("FREQ=YEARLY"))
        assertEquals(Repetition.Simple(Frequence.ANNEE, intervalle = 2), lire("FREQ=YEARLY;INTERVAL=2"))
    }

    @Test fun `chaque annee, avec la date du premier passage redite`() {
        assertEquals(Repetition.Simple(Frequence.ANNEE), lire("FREQ=YEARLY;BYMONTH=6;BYMONTHDAY=17"))
        assertEquals(Repetition.Simple(Frequence.ANNEE), lire("FREQ=YEARLY;BYMONTH=6"))
    }

    @Test fun `chaque annee a une autre date que le premier passage est une repetition particuliere`() {
        assertEquals(Repetition.Particuliere, lire("FREQ=YEARLY;BYMONTH=7;BYMONTHDAY=17"))
        assertEquals(Repetition.Particuliere, lire("FREQ=YEARLY;BYMONTH=6;BYMONTHDAY=18"))
        assertEquals(Repetition.Particuliere, lire("FREQ=YEARLY;BYMONTH=6,12"))
        assertEquals(Repetition.Particuliere, lire("FREQ=YEARLY;BYDAY=3WE;BYMONTH=6"))
        assertEquals(Repetition.Particuliere, lire("FREQ=YEARLY;BYMONTHDAY=17"))
    }

    // ----- La fin

    @Test fun `la fin ecrite en temps universel est un jour du telephone`() {
        // Le 30 juin 2027 à 21:59:59 en temps universel, c'est encore le 30 juin à Paris (23:59:59).
        assertEquals(
            Repetition.Simple(Frequence.JOUR, jusquAu = LocalDate.of(2027, 6, 30)),
            lire("FREQ=DAILY;UNTIL=20270630T215959Z"),
        )
        // À 22:00:00 en temps universel, il est minuit à Paris : c'est le 1er juillet.
        assertEquals(
            Repetition.Simple(Frequence.JOUR, jusquAu = LocalDate.of(2027, 7, 1)),
            lire("FREQ=DAILY;UNTIL=20270630T220000Z"),
        )
    }

    @Test fun `la fin ecrite sans fuseau est prise telle quelle`() {
        assertEquals(
            Repetition.Simple(Frequence.JOUR, jusquAu = LocalDate.of(2027, 6, 30)),
            lire("FREQ=DAILY;UNTIL=20270630T235959"),
        )
    }

    @Test fun `une fin illisible, ou deux fins, font une repetition particuliere`() {
        assertEquals(Repetition.Particuliere, lire("FREQ=DAILY;UNTIL=bientot"))
        assertEquals(Repetition.Particuliere, lire("FREQ=DAILY;UNTIL=20271340"))
        assertEquals(Repetition.Particuliere, lire("FREQ=DAILY;COUNT=10;UNTIL=20270630"))
        assertEquals(Repetition.Particuliere, lire("FREQ=DAILY;COUNT=0"))
        assertEquals(Repetition.Particuliere, lire("FREQ=DAILY;COUNT=dix"))
    }

    // ----- Ce que l'app ne sait pas dire

    @Test fun `une regle que l'app ne comprend pas est une repetition particuliere, jamais une phrase fausse`() {
        assertEquals(Repetition.Particuliere, lire("FREQ=HOURLY"))
        assertEquals(Repetition.Particuliere, lire("FREQ=WEEKLY;BYDAY=XX"))
        assertEquals(Repetition.Particuliere, lire("FREQ=WEEKLY;INTERVAL=0"))
        assertEquals(Repetition.Particuliere, lire("FREQ=WEEKLY;INTERVAL=deux"))
        assertEquals(Repetition.Particuliere, lire("FREQ=YEARLY;BYWEEKNO=20"))
        assertEquals(Repetition.Particuliere, lire("FREQ=YEARLY;BYYEARDAY=100"))
        assertEquals(Repetition.Particuliere, lire("FREQ=DAILY;BYHOUR=9,15"))
        assertEquals(Repetition.Particuliere, lire("INTERVAL=2"))
        assertEquals(Repetition.Particuliere, lire("n'importe quoi"))
        assertEquals(Repetition.Particuliere, lire("FREQ=DAILY;FREQ=WEEKLY"))
        assertEquals(Repetition.Particuliere, lire("FREQ=DAILY\nFREQ=WEEKLY;BYDAY=MO"))
    }

    @Test fun `des dates ajoutees a la main font une repetition particuliere`() {
        assertEquals(Repetition.Particuliere, lire("FREQ=WEEKLY;BYDAY=WE", datesEnPlus = "20260701T080000Z"))
        assertEquals(Repetition.Particuliere, lire(null, datesEnPlus = "20260701T080000Z,20260708T080000Z"))
    }

    // ----- Écrire une répétition (morceau 7)

    private fun ms(annee: Int, mois: Int, jour: Int, heure: Int = 0, minute: Int = 0, zone: ZoneId = paris) =
        LocalDateTime.of(annee, mois, jour, heure, minute).atZone(zone).toInstant().toEpochMilli()

    private fun ecrire(r: Repetition.Simple, journee: Boolean = false) = ecrireRegle(r, journee, paris)

    @Test fun `les repetitions toutes faites suivent le jour du debut`() {
        assertEquals(
            listOf(
                Repetition.Simple(Frequence.JOUR),
                Repetition.Simple(Frequence.SEMAINE, jours = jours(DayOfWeek.WEDNESDAY)),
                Repetition.Simple(Frequence.MOIS, joursDuMois = listOf(17)),
                Repetition.Simple(Frequence.ANNEE),
            ),
            repetitionsProposees(mercredi17),
        )
    }

    @Test fun `la regle ecrite est celle que le telephone attend`() {
        assertEquals("FREQ=DAILY", ecrire(Repetition.Simple(Frequence.JOUR)))
        assertEquals("FREQ=WEEKLY;WKST=MO;BYDAY=WE", ecrire(Repetition.Simple(Frequence.SEMAINE, jours = jours(DayOfWeek.WEDNESDAY))))
        assertEquals(
            "FREQ=WEEKLY;INTERVAL=2;WKST=MO;BYDAY=MO,WE,FR",
            ecrire(Repetition.Simple(Frequence.SEMAINE, 2, jours = jours(DayOfWeek.FRIDAY, DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY))),
        )
        assertEquals("FREQ=MONTHLY;BYMONTHDAY=17", ecrire(Repetition.Simple(Frequence.MOIS, joursDuMois = listOf(17))))
        assertEquals("FREQ=MONTHLY;COUNT=10;BYDAY=3WE", ecrire(Repetition.Simple(Frequence.MOIS, jours = listOf(JourDeRepetition(DayOfWeek.WEDNESDAY, 3)), fois = 10)))
        assertEquals("FREQ=MONTHLY;BYDAY=-1WE", ecrire(Repetition.Simple(Frequence.MOIS, jours = listOf(JourDeRepetition(DayOfWeek.WEDNESDAY, -1)))))
        assertEquals("FREQ=YEARLY;INTERVAL=3", ecrire(Repetition.Simple(Frequence.ANNEE, 3)))
    }

    @Test fun `jusqu'au compte le jour dit en entier`() {
        val r = Repetition.Simple(Frequence.JOUR, jusquAu = LocalDate.of(2026, 6, 30))
        // 23:59:59 à Paris en été, c'est 21:59:59 en temps universel.
        assertEquals("FREQ=DAILY;UNTIL=20260630T215959Z", ecrire(r))
        // En hiver, une heure de décalage seulement.
        assertEquals("FREQ=DAILY;UNTIL=20261215T225959Z", ecrire(r.copy(jusquAu = LocalDate.of(2026, 12, 15))))
        // Une Journée n'a pas d'heure : la date seule.
        assertEquals("FREQ=DAILY;UNTIL=20260630", ecrire(r, journee = true))
    }

    @Test fun `une regle ecrite puis relue redonne la meme repetition`() {
        val toutes = repetitionsProposees(mercredi17) + listOf(
            Repetition.Simple(Frequence.JOUR, 3, fois = 5),
            Repetition.Simple(Frequence.SEMAINE, 2, jours = jours(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), jusquAu = LocalDate.of(2026, 6, 30)),
            Repetition.Simple(Frequence.MOIS, jours = listOf(JourDeRepetition(DayOfWeek.WEDNESDAY, 3)), fois = 10),
            Repetition.Simple(Frequence.MOIS, 2, joursDuMois = listOf(17), jusquAu = LocalDate.of(2027, 1, 17)),
            Repetition.Simple(Frequence.ANNEE, 2, jusquAu = LocalDate.of(2030, 6, 17)),
        )
        for (r in toutes) {
            assertEquals(r, lire(ecrire(r)))
            assertEquals(r, lire(ecrire(r, journee = true)))
        }
    }

    @Test fun `le rang d'un jour dans le mois, le cinquieme se dit le dernier`() {
        assertEquals(JourDeRepetition(DayOfWeek.WEDNESDAY, 3), rangDansLeMois(mercredi17))
        assertEquals(JourDeRepetition(DayOfWeek.MONDAY, 1), rangDansLeMois(LocalDate.of(2026, 6, 1)))
        assertEquals(JourDeRepetition(DayOfWeek.SUNDAY, 1), rangDansLeMois(LocalDate.of(2026, 6, 7)))
        assertEquals(JourDeRepetition(DayOfWeek.MONDAY, 2), rangDansLeMois(LocalDate.of(2026, 6, 8)))
        assertEquals(JourDeRepetition(DayOfWeek.SUNDAY, 4), rangDansLeMois(LocalDate.of(2026, 6, 28)))
        assertEquals(JourDeRepetition(DayOfWeek.MONDAY, -1), rangDansLeMois(LocalDate.of(2026, 6, 29)))
    }

    @Test fun `ce que l'ecran Personnaliser sait changer`() {
        assertEquals(true, Repetition.Simple(Frequence.JOUR, 3, fois = 5).modifiableIci(mercredi17))
        assertEquals(true, Repetition.Simple(Frequence.SEMAINE, jours = jours(DayOfWeek.MONDAY, DayOfWeek.FRIDAY)).modifiableIci(mercredi17))
        assertEquals(true, Repetition.Simple(Frequence.MOIS, joursDuMois = listOf(17)).modifiableIci(mercredi17))
        assertEquals(true, Repetition.Simple(Frequence.MOIS, jours = listOf(JourDeRepetition(DayOfWeek.WEDNESDAY, 3))).modifiableIci(mercredi17))
        assertEquals(true, Repetition.Simple(Frequence.ANNEE).modifiableIci(mercredi17))
        // Créé ailleurs, et trop particulier pour l'écran : affiché en toutes lettres, pas modifié.
        assertEquals(false, Repetition.Simple(Frequence.MOIS, joursDuMois = listOf(1, 15)).modifiableIci(mercredi17))
        assertEquals(false, Repetition.Simple(Frequence.MOIS, joursDuMois = listOf(-1)).modifiableIci(mercredi17))
        assertEquals(false, Repetition.Simple(Frequence.MOIS, joursDuMois = listOf(20)).modifiableIci(mercredi17))
        assertEquals(false, Repetition.Simple(Frequence.MOIS, jours = listOf(JourDeRepetition(DayOfWeek.TUESDAY, 2))).modifiableIci(mercredi17))
        assertEquals(false, Repetition.Simple(Frequence.JOUR, 120).modifiableIci(mercredi17))
        assertEquals(false, Repetition.Simple(Frequence.JOUR, fois = 5000).modifiableIci(mercredi17))
    }

    @Test fun `la repetition suit le premier jour quand on le deplace`() {
        val jeudi18 = LocalDate.of(2026, 6, 18)
        assertEquals(
            Repetition.Simple(Frequence.SEMAINE, jours = jours(DayOfWeek.THURSDAY)),
            Repetition.Simple(Frequence.SEMAINE, jours = jours(DayOfWeek.WEDNESDAY)).suivre(mercredi17, jeudi18),
        )
        // Les autres jours cochés restent.
        assertEquals(
            Repetition.Simple(Frequence.SEMAINE, jours = jours(DayOfWeek.MONDAY, DayOfWeek.THURSDAY)),
            Repetition.Simple(Frequence.SEMAINE, jours = jours(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)).suivre(mercredi17, jeudi18),
        )
        assertEquals(
            Repetition.Simple(Frequence.MOIS, joursDuMois = listOf(18)),
            Repetition.Simple(Frequence.MOIS, joursDuMois = listOf(17)).suivre(mercredi17, jeudi18),
        )
        assertEquals(
            Repetition.Simple(Frequence.MOIS, jours = listOf(JourDeRepetition(DayOfWeek.THURSDAY, 3))),
            Repetition.Simple(Frequence.MOIS, jours = listOf(JourDeRepetition(DayOfWeek.WEDNESDAY, 3))).suivre(mercredi17, jeudi18),
        )
        val chaqueJour = Repetition.Simple(Frequence.JOUR, 2, fois = 4)
        assertEquals(chaqueJour, chaqueJour.suivre(mercredi17, jeudi18))
        assertEquals(Repetition.Simple(Frequence.ANNEE), Repetition.Simple(Frequence.ANNEE).suivre(mercredi17, jeudi18))
    }

    // ----- Couper et décaler une série

    @Test fun `couper une serie l'arrete une seconde avant le passage`() {
        // Le passage du mercredi 1er juillet à 10:00 à Paris, soit 8:00 en temps universel.
        val passage = ms(2026, 7, 1, 10)
        assertEquals("FREQ=WEEKLY;BYDAY=WE;UNTIL=20260701T075959Z", regleCoupeeAvant("FREQ=WEEKLY;BYDAY=WE", passage, false))
        // Un nombre de fois ou une ancienne fin sont remplacés.
        assertEquals("FREQ=WEEKLY;BYDAY=WE;UNTIL=20260701T075959Z", regleCoupeeAvant("FREQ=WEEKLY;COUNT=10;BYDAY=WE", passage, false))
        assertEquals("FREQ=DAILY;INTERVAL=2;UNTIL=20260701T075959Z", regleCoupeeAvant("RRULE:FREQ=DAILY;UNTIL=20270101T000000Z;INTERVAL=2", passage, false))
        // Une règle que l'app ne sait pas lire est coupée de la même façon, le reste est gardé.
        assertEquals("FREQ=MONTHLY;BYDAY=MO,TU;BYSETPOS=-1;UNTIL=20260701T075959Z", regleCoupeeAvant("FREQ=MONTHLY;BYDAY=MO,TU;BYSETPOS=-1", passage, false))
    }

    @Test fun `couper une serie de Journees l'arrete la veille`() {
        val passage = ms(2026, 7, 1, zone = ZoneOffset.UTC)
        assertEquals("FREQ=YEARLY;UNTIL=20260630", regleCoupeeAvant("FREQ=YEARLY", passage, true))
    }

    @Test fun `la suite d'une serie garde sa regle, sauf un nombre de fois qui devient une date`() {
        assertEquals("FREQ=WEEKLY;BYDAY=WE", regleDeLaSuite("FREQ=WEEKLY;BYDAY=WE", null, false, paris))
        assertEquals("FREQ=WEEKLY;UNTIL=20260930T215959Z", regleDeLaSuite("RRULE:FREQ=WEEKLY;UNTIL=20260930T215959Z", LocalDate.of(2026, 9, 30), false, paris))
        // « 10 fois » : la suite s'arrête le jour du dernier passage de la série d'origine, compris en entier.
        assertEquals("FREQ=WEEKLY;BYDAY=WE;UNTIL=20260819T215959Z", regleDeLaSuite("FREQ=WEEKLY;COUNT=10;BYDAY=WE", LocalDate.of(2026, 8, 19), false, paris))
        assertEquals("FREQ=YEARLY;UNTIL=20300617", regleDeLaSuite("FREQ=YEARLY;COUNT=5", LocalDate.of(2030, 6, 17), true, paris))
        // Sans connaître le dernier passage, l'app ne devine pas.
        assertNull(regleDeLaSuite("FREQ=WEEKLY;COUNT=10", null, false, paris))
    }

    @Test fun `decaler toute la serie deplace son premier passage d'autant`() {
        val premier = ms(2026, 6, 3, 10)
        // Le passage du 17 juin passe de 10:00 à 11:30 : le premier aussi.
        assertEquals(ms(2026, 6, 3, 11, 30), debutDeSerieDecale(premier, ms(2026, 6, 17, 10), ms(2026, 6, 17, 11, 30), false, paris))
        // Du mercredi au jeudi : le premier passage avance d'un jour.
        assertEquals(ms(2026, 6, 4, 10), debutDeSerieDecale(premier, ms(2026, 6, 17, 10), ms(2026, 6, 18, 10), false, paris))
        // Rien ne bouge si le passage ne bouge pas.
        assertEquals(premier, debutDeSerieDecale(premier, ms(2026, 6, 17, 10), ms(2026, 6, 17, 10), false, paris))
    }

    @Test fun `decaler une serie a cheval sur le changement d'heure garde l'heure affichee`() {
        // Premier passage en hiver (10:00 à Paris), passage affiché en été : 10:00 → 11:00.
        val premier = ms(2026, 2, 4, 10)
        assertEquals(ms(2026, 2, 4, 11), debutDeSerieDecale(premier, ms(2026, 6, 17, 10), ms(2026, 6, 17, 11), false, paris))
    }

    @Test fun `decaler une serie de Journees se compte en jours`() {
        val utc = ZoneOffset.UTC
        assertEquals(
            ms(2026, 6, 4, zone = utc),
            debutDeSerieDecale(ms(2026, 6, 3, zone = utc), ms(2026, 6, 17, zone = utc), ms(2026, 6, 18, zone = utc), true, paris),
        )
        // Un événement à heures qui devient une Journée : le premier passage commence à minuit, en temps universel.
        assertEquals(
            ms(2026, 6, 3, zone = utc),
            debutDeSerieDecale(ms(2026, 6, 3, zone = utc), ms(2026, 6, 17, zone = utc), ms(2026, 6, 17, zone = utc), true, paris),
        )
    }

    @Test fun `la duree d'un evenement repete`() {
        assertEquals("P5400S", ecrireDuree(ms(2026, 6, 17, 10), ms(2026, 6, 17, 11, 30), false))
        assertEquals("P0S", ecrireDuree(ms(2026, 6, 17, 10), ms(2026, 6, 17, 10), false))
        assertEquals("P1D", ecrireDuree(ms(2026, 6, 17, zone = ZoneOffset.UTC), ms(2026, 6, 18, zone = ZoneOffset.UTC), true))
        assertEquals("P3D", ecrireDuree(ms(2026, 6, 17, zone = ZoneOffset.UTC), ms(2026, 6, 20, zone = ZoneOffset.UTC), true))
    }

    // ----- Pour quels événements

    private val serie = Serie("FREQ=WEEKLY;BYDAY=WE", premierDebut = 0)

    @Test fun `les choix proposes au moment d'enregistrer`() {
        assertEquals(listOf(Portee.SEUL, Portee.SUIVANTS, Portee.TOUS), porteesPourEnregistrer(serie, false, false, true))
        // La répétition change, ou l'événement devient une Journée : « Seulement celui-ci » n'a pas de sens.
        assertEquals(listOf(Portee.SUIVANTS, Portee.TOUS), porteesPourEnregistrer(serie, true, false, true))
        assertEquals(listOf(Portee.SUIVANTS, Portee.TOUS), porteesPourEnregistrer(serie, false, true, true))
        // Une série que l'app ne sait pas arrêter à une date, ou dont elle ne connaît pas la suite.
        assertEquals(listOf(Portee.SEUL, Portee.TOUS), porteesPourEnregistrer(serie.copy(coupable = false), false, false, true))
        assertEquals(listOf(Portee.SEUL, Portee.TOUS), porteesPourEnregistrer(serie, false, false, false))
        assertEquals(listOf(Portee.TOUS), porteesPourEnregistrer(serie.copy(coupable = false), true, false, true))
        // Avec des invités, la suite ne serait qu'une copie sans eux : pas proposé.
        assertEquals(listOf(Portee.SEUL, Portee.TOUS), porteesPourEnregistrer(serie.copy(aDesInvites = true), false, false, true))
    }

    @Test fun `les choix proposes avant de supprimer`() {
        assertEquals(listOf(Portee.SEUL, Portee.SUIVANTS, Portee.TOUS), porteesPourSupprimer(serie))
        assertEquals(listOf(Portee.SEUL, Portee.SUIVANTS, Portee.TOUS), porteesPourSupprimer(serie.copy(aDesInvites = true)))
        assertEquals(listOf(Portee.SEUL, Portee.TOUS), porteesPourSupprimer(serie.copy(coupable = false)))
    }

    @Test fun `le dernier mercredi du mois est garde tel qu'il est ecrit`() {
        // Le mercredi 24 juin 2026 est le 4ᵉ et le dernier mercredi de juin.
        val mercredi24 = LocalDate.of(2026, 6, 24)
        val dernier = Repetition.Simple(Frequence.MOIS, jours = listOf(JourDeRepetition(DayOfWeek.WEDNESDAY, -1)))
        assertEquals(true, dernier.modifiableIci(mercredi24))
        assertEquals(dernier, personnalisationDe(dernier, mercredi24).repetition(mercredi24))
        assertEquals(JourDeRepetition(DayOfWeek.WEDNESDAY, 4), personnalisationDe(null, mercredi24).rangPropose(mercredi24))
        // Le 17 n'est pas le dernier mercredi : cette répétition-là ne se change pas ici.
        assertEquals(false, dernier.modifiableIci(mercredi17))
    }

    // ----- L'écran « Personnaliser »

    @Test fun `Personnaliser s'ouvre sur chaque semaine, le jour du debut`() {
        assertEquals(Personnalisation(Frequence.SEMAINE, 1, setOf(DayOfWeek.WEDNESDAY), false, FinDeRepetition.Jamais), personnalisationDe(null, mercredi17))
    }

    @Test fun `Personnaliser se remplit avec la repetition deja choisie`() {
        assertEquals(
            Personnalisation(Frequence.SEMAINE, 2, setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), false, FinDeRepetition.Le(LocalDate.of(2026, 6, 30))),
            personnalisationDe(Repetition.Simple(Frequence.SEMAINE, 2, jours = jours(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), jusquAu = LocalDate.of(2026, 6, 30)), mercredi17),
        )
        assertEquals(
            // Le rang déjà écrit (« le 3ᵉ mercredi ») est gardé.
            Personnalisation(Frequence.MOIS, 1, setOf(DayOfWeek.WEDNESDAY), true, FinDeRepetition.Apres(10), rang = JourDeRepetition(DayOfWeek.WEDNESDAY, 3)),
            personnalisationDe(Repetition.Simple(Frequence.MOIS, jours = listOf(JourDeRepetition(DayOfWeek.WEDNESDAY, 3)), fois = 10), mercredi17),
        )
        assertEquals(
            Personnalisation(Frequence.MOIS, 3, setOf(DayOfWeek.WEDNESDAY), false, FinDeRepetition.Jamais),
            personnalisationDe(Repetition.Simple(Frequence.MOIS, 3, joursDuMois = listOf(17)), mercredi17),
        )
    }

    @Test fun `ce que dit l'ecran Personnaliser, maquettes 46 et 47`() {
        assertEquals(
            Repetition.Simple(Frequence.SEMAINE, 2, jours = jours(DayOfWeek.WEDNESDAY), jusquAu = LocalDate.of(2026, 6, 30)),
            Personnalisation(Frequence.SEMAINE, 2, setOf(DayOfWeek.WEDNESDAY), false, FinDeRepetition.Le(LocalDate.of(2026, 6, 30))).repetition(mercredi17),
        )
        assertEquals(
            Repetition.Simple(Frequence.MOIS, jours = listOf(JourDeRepetition(DayOfWeek.WEDNESDAY, 3)), fois = 10),
            Personnalisation(Frequence.MOIS, 1, setOf(DayOfWeek.WEDNESDAY), true, FinDeRepetition.Apres(10)).repetition(mercredi17),
        )
        assertEquals(
            Repetition.Simple(Frequence.MOIS, joursDuMois = listOf(17)),
            Personnalisation(Frequence.MOIS, 1, setOf(DayOfWeek.WEDNESDAY), false, FinDeRepetition.Jamais).repetition(mercredi17),
        )
        assertEquals(Repetition.Simple(Frequence.JOUR, 3), Personnalisation(Frequence.JOUR, 3, emptySet(), false, FinDeRepetition.Jamais).repetition(mercredi17))
        assertEquals(Repetition.Simple(Frequence.ANNEE), Personnalisation(Frequence.ANNEE, 1, emptySet(), true, FinDeRepetition.Jamais).repetition(mercredi17))
    }

    @Test fun `le jour du debut fait toujours partie des jours de la semaine`() {
        assertEquals(
            Repetition.Simple(Frequence.SEMAINE, jours = jours(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)),
            Personnalisation(Frequence.SEMAINE, 1, setOf(DayOfWeek.MONDAY), false, FinDeRepetition.Jamais).repetition(mercredi17),
        )
    }

    @Test fun `une saisie qui ne tient pas ne donne aucune repetition`() {
        val base = Personnalisation(Frequence.JOUR, 1, emptySet(), false, FinDeRepetition.Jamais)
        assertNull(base.copy(intervalle = null).repetition(mercredi17))
        assertNull(base.copy(intervalle = 0).repetition(mercredi17))
        assertNull(base.copy(intervalle = 100).repetition(mercredi17))
        assertNull(base.copy(fin = FinDeRepetition.Apres(null)).repetition(mercredi17))
        assertNull(base.copy(fin = FinDeRepetition.Apres(0)).repetition(mercredi17))
        assertNull(base.copy(fin = FinDeRepetition.Apres(1000)).repetition(mercredi17))
        // Une fin avant le début.
        assertNull(base.copy(fin = FinDeRepetition.Le(LocalDate.of(2026, 6, 16))).repetition(mercredi17))
        assertEquals(Repetition.Simple(Frequence.JOUR, jusquAu = mercredi17), base.copy(fin = FinDeRepetition.Le(mercredi17)).repetition(mercredi17))
    }
}

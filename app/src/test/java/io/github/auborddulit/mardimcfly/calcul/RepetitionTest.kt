package io.github.auborddulit.mardimcfly.calcul

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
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
}

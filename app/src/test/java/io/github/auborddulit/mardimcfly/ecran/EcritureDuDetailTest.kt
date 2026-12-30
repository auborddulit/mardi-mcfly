package io.github.auborddulit.mardimcfly.ecran

import android.content.res.Resources
import io.github.auborddulit.mardimcfly.calcul.DureeEcrite
import io.github.auborddulit.mardimcfly.calcul.Echeance
import io.github.auborddulit.mardimcfly.calcul.Frequence
import io.github.auborddulit.mardimcfly.calcul.JourDeRepetition
import io.github.auborddulit.mardimcfly.calcul.Occurrence
import io.github.auborddulit.mardimcfly.calcul.Repetition
import io.github.auborddulit.mardimcfly.calcul.Unite
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale

/**
 * Les phrases du détail d'un événement, mot pour mot, avec les vrais textes de l'app en français
 * et en anglais. Données fictives : on est le mercredi 17 juin 2026, à Paris.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "fr-rFR")
class EcritureDuDetailTest {
    private val paris = ZoneId.of("Europe/Paris")
    private val mercredi17 = LocalDate.of(2026, 6, 17)
    private val textes: Resources get() = RuntimeEnvironment.getApplication().resources
    private val francais = Ecriture(Locale.FRANCE, heures24 = true)
    private val anglais = Ecriture(Locale.US, heures24 = false)

    // Les textes de l'app collent les nombres à leur unité par une espace insécable : ici, on compare avec des espaces ordinaires.
    private fun String.lisible() = replace('\u00A0', ' ').replace('\u202F', ' ')

    private fun jour(n: Int, mois: Int = 6, annee: Int = 2026) = LocalDate.of(annee, mois, n)

    private fun evenement(jour: LocalDate, debut: String, jourFin: LocalDate, fin: String) = Occurrence(
        idEvenement = 1,
        debut = LocalDateTime.of(jour, LocalTime.parse(debut)).atZone(paris).toInstant().toEpochMilli(),
        fin = LocalDateTime.of(jourFin, LocalTime.parse(fin)).atZone(paris).toInstant().toEpochMilli(),
        journee = false, titre = "Revue de sprint", lieu = "", idAgenda = 1,
    )

    private fun journee(premier: LocalDate, dernier: LocalDate = premier) = Occurrence(
        idEvenement = 2,
        debut = premier.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        fin = dernier.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        journee = true, titre = "Vacances à Annecy", lieu = "", idAgenda = 1,
    )

    private fun quand(o: Occurrence, ecriture: Ecriture = francais) = ecrireQuand(o, paris, mercredi17, ecriture, textes).map { it.lisible() }
    private fun repetition(r: Repetition, ecriture: Ecriture = francais) = ecrireRepetition(r, ecriture, textes).lisible()
    private fun echeance(e: Echeance) = ecrireEcheance(e, textes).lisible()
    private fun rappel(minutes: Int) = ecrireRappel(minutes, textes).lisible()

    private fun jours(vararg jours: DayOfWeek) = jours.map { JourDeRepetition(it) }

    // ----- La date et les heures

    @Test fun `un evenement d'un jour, comme sur la maquette 06`() {
        assertEquals(listOf("Mercredi 17 juin · 10:00 – 11:30"), quand(evenement(jour(17), "10:00", jour(17), "11:30")))
    }

    @Test fun `une Journee, comme sur la maquette 26`() {
        assertEquals(listOf("Dimanche 21 juin · Journée"), quand(journee(jour(21))))
    }

    @Test fun `un evenement sur deux jours tient sur deux lignes, comme sur la maquette 27`() {
        assertEquals(
            listOf("Du mardi 16 juin, 22:00", "au mercredi 17 juin, 07:30"),
            quand(evenement(jour(16), "22:00", jour(17), "07:30")),
        )
    }

    @Test fun `des vacances de plusieurs jours`() {
        assertEquals(listOf("Du samedi 20 juin", "au lundi 22 juin"), quand(journee(jour(20), jour(22))))
    }

    @Test fun `un evenement sans duree n'ecrit que son heure`() {
        assertEquals(listOf("Mercredi 17 juin · 10:00"), quand(evenement(jour(17), "10:00", jour(17), "10:00")))
    }

    @Test fun `une soiree qui finit a minuit pile reste sur un jour`() {
        assertEquals(listOf("Mardi 16 juin · 20:00 – 00:00"), quand(evenement(jour(16), "20:00", jour(17), "00:00")))
    }

    @Test fun `un evenement de plusieurs jours qui finit a minuit ecrit son vrai dernier jour`() {
        assertEquals(
            listOf("Du mardi 16 juin, 09:00", "au jeudi 18 juin, 00:00"),
            quand(evenement(jour(16), "09:00", jour(18), "00:00")),
        )
    }

    @Test fun `l'annee est ecrite quand ce n'est pas celle d'aujourd'hui`() {
        assertEquals(
            listOf("Jeudi 17 juin 2027 · 10:00 – 11:30"),
            quand(evenement(jour(17, annee = 2027), "10:00", jour(17, annee = 2027), "11:30")),
        )
        assertEquals(
            listOf("Du jeudi 31 décembre 2026", "au samedi 2 janvier 2027"),
            quand(journee(jour(31, 12), jour(2, 1, 2027))),
        )
    }

    @Test @Config(qualifiers = "en-rUS")
    fun `la date et les heures en anglais, sur 12 heures`() {
        assertEquals(listOf("Wednesday, June 17 · 10:00 AM – 11:30 AM"), quand(evenement(jour(17), "10:00", jour(17), "11:30"), anglais))
        assertEquals(listOf("Sunday, June 21 · All day"), quand(journee(jour(21)), anglais))
        assertEquals(
            listOf("From Tuesday, June 16, 10:00 PM", "to Wednesday, June 17, 7:30 AM"),
            quand(evenement(jour(16), "22:00", jour(17), "07:30"), anglais),
        )
    }

    // ----- La pastille

    @Test fun `la pastille, cas par cas, comme sur la planche validee`() {
        assertEquals("Aujourd'hui · dans 20 min", echeance(Echeance.AujourdHuiDans(20)))
        assertEquals("Aujourd'hui · dans 3 h", echeance(Echeance.AujourdHuiDans(180)))
        assertEquals("Aujourd'hui · dans 1 h 05", echeance(Echeance.AujourdHuiDans(65)))
        assertEquals("En cours · finit dans 40 min", echeance(Echeance.EnCours(40)))
        assertEquals("Aujourd'hui · terminé", echeance(Echeance.Terminee))
        assertEquals("Demain", echeance(Echeance.Demain))
        assertEquals("Dans 4 jours", echeance(Echeance.Dans(4, Unite.JOURS)))
        assertEquals("Dans 3 semaines", echeance(Echeance.Dans(3, Unite.SEMAINES)))
        assertEquals("Dans 2 mois", echeance(Echeance.Dans(2, Unite.MOIS)))
        assertEquals("Dans 1 mois", echeance(Echeance.Dans(1, Unite.MOIS)))
        assertEquals("Dans 1 an", echeance(Echeance.Dans(1, Unite.ANS)))
        assertEquals("Dans 2 ans", echeance(Echeance.Dans(2, Unite.ANS)))
        assertEquals("Hier", echeance(Echeance.Hier))
        assertEquals("Il y a 4 jours", echeance(Echeance.IlYA(4, Unite.JOURS)))
        assertEquals("Il y a 2 semaines", echeance(Echeance.IlYA(2, Unite.SEMAINES)))
        assertEquals("Il y a 2 mois", echeance(Echeance.IlYA(2, Unite.MOIS)))
        assertEquals("Il y a 1 an", echeance(Echeance.IlYA(1, Unite.ANS)))
        assertEquals("Aujourd'hui", echeance(Echeance.AujourdHui))
        assertEquals("En cours · jour 2 sur 3", echeance(Echeance.EnCoursJour(2, 3)))
    }

    @Test @Config(qualifiers = "en-rUS")
    fun `la pastille en anglais`() {
        assertEquals("Today · in 20 min", echeance(Echeance.AujourdHuiDans(20)))
        assertEquals("In progress · ends in 40 min", echeance(Echeance.EnCours(40)))
        assertEquals("In progress · day 2 of 3", echeance(Echeance.EnCoursJour(2, 3)))
        assertEquals("Today · finished", echeance(Echeance.Terminee))
        assertEquals("Tomorrow", echeance(Echeance.Demain))
        assertEquals("In 4 days", echeance(Echeance.Dans(4, Unite.JOURS)))
        assertEquals("In 1 month", echeance(Echeance.Dans(1, Unite.MOIS)))
        assertEquals("Yesterday", echeance(Echeance.Hier))
        assertEquals("4 days ago", echeance(Echeance.IlYA(4, Unite.JOURS)))
        assertEquals("1 year ago", echeance(Echeance.IlYA(1, Unite.ANS)))
    }

    // ----- La durée et les rappels

    @Test fun `la duree apres la pastille`() {
        assertEquals("1 h 30", ecrireDureeDuDetail(DureeEcrite.Minutes(90), textes).lisible())
        assertEquals("9 h 30", ecrireDureeDuDetail(DureeEcrite.Minutes(570), textes).lisible())
        assertEquals("3 jours", ecrireDureeDuDetail(DureeEcrite.Jours(3), textes).lisible())
    }

    @Test fun `les rappels`() {
        assertEquals("À l'heure", rappel(0))
        assertEquals("10 min avant", rappel(10))
        assertEquals("30 min avant", rappel(30))
        assertEquals("1 h avant", rappel(60))
        assertEquals("1 h 30 avant", rappel(90))
        assertEquals("1 jour avant", rappel(1440))
        assertEquals("2 jours avant", rappel(2880))
        assertEquals("7 jours avant", rappel(10080))
        assertEquals("25 h avant", rappel(1500))
        // Un rappel qui sonne après le début de l'événement.
        assertEquals("10 min après", rappel(-10))
    }

    @Test @Config(qualifiers = "en-rUS")
    fun `les rappels en anglais`() {
        assertEquals("At start time", rappel(0))
        assertEquals("10 min before", rappel(10))
        assertEquals("1 day before", rappel(1440))
        assertEquals("10 min after", rappel(-10))
    }

    // ----- La répétition, en toutes lettres

    @Test fun `la repetition, cas par cas, comme sur la planche validee`() {
        assertEquals("Chaque semaine, le mercredi", repetition(Repetition.Simple(Frequence.SEMAINE, jours = jours(DayOfWeek.WEDNESDAY))))
        assertEquals(
            "Toutes les 2 semaines, le lundi et le jeudi",
            repetition(Repetition.Simple(Frequence.SEMAINE, intervalle = 2, jours = jours(DayOfWeek.MONDAY, DayOfWeek.THURSDAY))),
        )
        assertEquals(
            "Chaque mois, le 17, jusqu'au 30 juin 2027",
            repetition(Repetition.Simple(Frequence.MOIS, joursDuMois = listOf(17), jusquAu = jour(30, 6, 2027))),
        )
        assertEquals(
            "Chaque mois, le 2ᵉ mardi",
            repetition(Repetition.Simple(Frequence.MOIS, jours = listOf(JourDeRepetition(DayOfWeek.TUESDAY, 2)))),
        )
        assertEquals("Chaque jour, 10 fois", repetition(Repetition.Simple(Frequence.JOUR, fois = 10)))
        assertEquals("Répétition particulière, créée dans une autre app", repetition(Repetition.Particuliere))
    }

    @Test fun `la repetition de la maquette 06, en chiffres`() {
        assertEquals(
            "Toutes les 2 semaines, le mercredi",
            repetition(Repetition.Simple(Frequence.SEMAINE, intervalle = 2, jours = jours(DayOfWeek.WEDNESDAY))),
        )
    }

    @Test fun `les rythmes simples`() {
        assertEquals("Chaque jour", repetition(Repetition.Simple(Frequence.JOUR)))
        assertEquals("Tous les 3 jours", repetition(Repetition.Simple(Frequence.JOUR, intervalle = 3)))
        assertEquals("Chaque année", repetition(Repetition.Simple(Frequence.ANNEE)))
        assertEquals("Tous les 2 ans", repetition(Repetition.Simple(Frequence.ANNEE, intervalle = 2)))
        assertEquals("Tous les 3 mois, le 17", repetition(Repetition.Simple(Frequence.MOIS, intervalle = 3, joursDuMois = listOf(17))))
    }

    @Test fun `plusieurs jours, le premier du mois, le dernier jour, le dernier vendredi`() {
        assertEquals(
            "Chaque semaine, le lundi, le mercredi et le vendredi",
            repetition(Repetition.Simple(Frequence.SEMAINE, jours = jours(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY))),
        )
        assertEquals("Chaque mois, le 1ᵉʳ et le 15", repetition(Repetition.Simple(Frequence.MOIS, joursDuMois = listOf(1, 15))))
        assertEquals("Chaque mois, le dernier jour", repetition(Repetition.Simple(Frequence.MOIS, joursDuMois = listOf(-1))))
        assertEquals(
            "Chaque mois, le 1ᵉʳ lundi",
            repetition(Repetition.Simple(Frequence.MOIS, jours = listOf(JourDeRepetition(DayOfWeek.MONDAY, 1)))),
        )
        assertEquals(
            "Chaque mois, le dernier vendredi",
            repetition(Repetition.Simple(Frequence.MOIS, jours = listOf(JourDeRepetition(DayOfWeek.FRIDAY, -1)))),
        )
        assertEquals("Chaque semaine, le mercredi, 1 fois", repetition(Repetition.Simple(Frequence.SEMAINE, jours = jours(DayOfWeek.WEDNESDAY), fois = 1)))
    }

    @Test @Config(qualifiers = "en-rUS")
    fun `la repetition en anglais`() {
        assertEquals("Every week, on Wednesday", repetition(Repetition.Simple(Frequence.SEMAINE, jours = jours(DayOfWeek.WEDNESDAY)), anglais))
        assertEquals(
            "Every 2 weeks, on Monday and Thursday",
            repetition(Repetition.Simple(Frequence.SEMAINE, intervalle = 2, jours = jours(DayOfWeek.MONDAY, DayOfWeek.THURSDAY)), anglais),
        )
        assertEquals(
            "Every month, on the 17th, until June 30, 2027",
            repetition(Repetition.Simple(Frequence.MOIS, joursDuMois = listOf(17), jusquAu = jour(30, 6, 2027)), anglais),
        )
        assertEquals(
            "Every month, on the 2nd Tuesday",
            repetition(Repetition.Simple(Frequence.MOIS, jours = listOf(JourDeRepetition(DayOfWeek.TUESDAY, 2))), anglais),
        )
        assertEquals("Every month, on the 1st and the 22nd", repetition(Repetition.Simple(Frequence.MOIS, joursDuMois = listOf(1, 22)), anglais))
        assertEquals("Every month, on the last day", repetition(Repetition.Simple(Frequence.MOIS, joursDuMois = listOf(-1)), anglais))
        assertEquals("Every day, 10 times", repetition(Repetition.Simple(Frequence.JOUR, fois = 10), anglais))
        assertEquals("Every year", repetition(Repetition.Simple(Frequence.ANNEE), anglais))
        assertEquals("Custom repeat, created in another app", repetition(Repetition.Particuliere, anglais))
    }

    @Test fun `les rangs en francais et en anglais`() {
        assertEquals(listOf("1ᵉʳ", "2ᵉ", "3ᵉ", "5ᵉ"), listOf(1, 2, 3, 5).map { ordinal(it, Locale.FRANCE) })
        assertEquals(
            listOf("1st", "2nd", "3rd", "4th", "11th", "12th", "13th", "21st", "22nd", "23rd", "31st"),
            listOf(1, 2, 3, 4, 11, 12, 13, 21, 22, 23, 31).map { ordinal(it, Locale.US) },
        )
    }
}

package io.github.auborddulit.mardimcfly.ecran

import io.github.auborddulit.mardimcfly.calcul.Repetition
import io.github.auborddulit.mardimcfly.calcul.Portee
import io.github.auborddulit.mardimcfly.calcul.JourDeRepetition
import io.github.auborddulit.mardimcfly.calcul.Frequence
import java.time.DayOfWeek
import android.content.res.Resources
import io.github.auborddulit.kit.Accent
import io.github.auborddulit.mardimcfly.AgendaAffiche
import io.github.auborddulit.mardimcfly.DetailEvenement
import io.github.auborddulit.mardimcfly.calcul.Occurrence
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale

/** Les textes du formulaire, mot pour mot, en français et en anglais. Données fictives. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "fr-rFR")
class EcritureDuFormulaireTest {
    private val paris = ZoneId.of("Europe/Paris")
    private val mercredi17 = LocalDate.of(2026, 6, 17)
    private val textes: Resources get() = RuntimeEnvironment.getApplication().resources
    private val francais get() = Ecriture(Locale.FRANCE, heures24 = true)
    private val anglais get() = Ecriture(Locale.US, heures24 = false)

    // Les textes de l'app collent les nombres à leur unité par une espace insécable : ici, on compare avec des espaces ordinaires.
    private fun String.lisible() = replace('\u00A0', ' ').replace('\u202F', ' ')
    private fun ecrireRappelDe(minutes: Int, journee: Boolean, e: Ecriture, t: Resources) =
        io.github.auborddulit.mardimcfly.ecran.ecrireRappelDe(minutes, journee, e, t).lisible()
    private fun ecrireLesRappels(rappels: List<Int>, journee: Boolean, e: Ecriture, t: Resources) =
        io.github.auborddulit.mardimcfly.ecran.ecrireLesRappels(rappels, journee, e, t).lisible()
    private fun ecrireCeQueFeraLeRappel(minutes: Int, journee: Boolean, e: Ecriture, t: Resources) =
        io.github.auborddulit.mardimcfly.ecran.ecrireCeQueFeraLeRappel(minutes, journee, e, t).lisible()
    private fun ecrirePartage(d: DetailEvenement, zone: ZoneId, jour: LocalDate, e: Ecriture, t: Resources) =
        io.github.auborddulit.mardimcfly.ecran.ecrirePartage(d, zone, jour, e, t).lisible()

    private fun detail(titre: String = "Déjeuner avec Inès", lieu: String = "Le Bouchon", local: Boolean = false, journee: Boolean = false) = DetailEvenement(
        occurrence = if (journee) {
            Occurrence(
                1, mercredi17.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
                mercredi17.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(), true, titre, lieu, 3,
            )
        } else {
            Occurrence(
                1, LocalDateTime.of(2026, 6, 19, 12, 30).atZone(paris).toInstant().toEpochMilli(),
                LocalDateTime.of(2026, 6, 19, 13, 30).atZone(paris).toInstant().toEpochMilli(), false, titre, lieu, 3,
            )
        },
        note = "Réserver pour deux.", repetition = null, agenda = AgendaAffiche("Perso", Accent.ABRICOT), compte = "Nextcloud · camille",
        lectureSeule = false, rappels = listOf(30), invites = listOf("Inès"), local = local,
    )

    @Test fun `la date d'un champ, avec l'annee seulement si ce n'est pas celle en cours`() {
        assertEquals("ven. 19 juin", ecrireDateDuChamp(LocalDate.of(2026, 6, 19), mercredi17, Locale.FRANCE))
        assertEquals("mar. 5 janv. 2027".replace("janv.", "janvier"), ecrireDateDuChamp(LocalDate.of(2027, 1, 5), mercredi17, Locale.FRANCE))
    }

    @Test fun `un rappel d'un evenement a heures`() {
        assertEquals("À l'heure", ecrireRappelDe(0, false, francais, textes))
        assertEquals("30 min avant", ecrireRappelDe(30, false, francais, textes))
        assertEquals("1 jour avant", ecrireRappelDe(1440, false, francais, textes))
    }

    @Test fun `un rappel d'une Journee se dit en jour et en heure`() {
        assertEquals("Le jour même à 9:00", ecrireRappelDe(-540, true, francais, textes))
        assertEquals("La veille à 18:00", ecrireRappelDe(360, true, francais, textes))
        assertEquals("La veille à 9:00", ecrireRappelDe(900, true, francais, textes))
        assertEquals("1 semaine avant à 9:00", ecrireRappelDe(9540, true, francais, textes))
        assertEquals("3 jours avant à 9:00", ecrireRappelDe(3 * 1440 - 540, true, francais, textes))
        assertEquals("2 semaines avant à 9:00", ecrireRappelDe(14 * 1440 - 540, true, francais, textes))
        // Un rappel créé ailleurs, un jour avant minuit.
        assertEquals("La veille à 0:00", ecrireRappelDe(1440, true, francais, textes))
    }

    @Test fun `la ligne Rappel du formulaire`() {
        assertEquals("Aucun", ecrireLesRappels(emptyList(), false, francais, textes))
        assertEquals("30 min avant", ecrireLesRappels(listOf(30), false, francais, textes))
        // Maquette 35.
        assertEquals("30 min · 1 jour avant", ecrireLesRappels(listOf(30, 1440), false, francais, textes))
        assertEquals("3 rappels", ecrireLesRappels(listOf(10, 30, 1440), false, francais, textes))
        // « À l'heure » ne se range pas sous un « avant » commun.
        assertEquals("2 rappels", ecrireLesRappels(listOf(0, 30), false, francais, textes))
        // Maquette 36.
        assertEquals("Le jour même à 9:00", ecrireLesRappels(listOf(-540), true, francais, textes))
        assertEquals("2 rappels", ecrireLesRappels(listOf(-540, 360), true, francais, textes))
    }

    @Test fun `la phrase d'Autre rappel dit quand il sonnera`() {
        // Maquette 42.
        assertEquals("Le rappel sonnera 2 h avant le début.", ecrireCeQueFeraLeRappel(120, false, francais, textes))
        assertEquals("Le rappel sonnera à l'heure du début.", ecrireCeQueFeraLeRappel(0, false, francais, textes))
        assertEquals("Rappel : 3 jours avant à 9:00.", ecrireCeQueFeraLeRappel(3 * 1440 - 540, true, francais, textes))
        assertEquals("Rappel : le jour même à 9:00.", ecrireCeQueFeraLeRappel(-540, true, francais, textes))
    }

    @Test fun `Partager envoie le titre, la date et le lieu, ni la note ni les invites`() {
        assertEquals(
            "Déjeuner avec Inès\nVendredi 19 juin · 12:30 – 13:30\nLe Bouchon",
            ecrirePartage(detail(), paris, mercredi17, francais, textes),
        )
        assertEquals("Sans titre\nVendredi 19 juin · 12:30 – 13:30", ecrirePartage(detail(titre = "", lieu = ""), paris, mercredi17, francais, textes))
        assertEquals("Anniversaire de Léa\nMercredi 17 juin · Journée", ecrirePartage(detail("Anniversaire de Léa", "", journee = true), paris, mercredi17, francais, textes))
    }

    @Test fun `la question avant de supprimer dit ce qui sera efface, et ou`() {
        // Maquette 44.
        assertEquals(
            "« Déjeuner avec Inès » sera effacé de l'agenda Perso, sur ce téléphone et partout où cet agenda est synchronisé.",
            ecrireCeQuiSeraSupprime(detail(), textes),
        )
        assertEquals("« Déjeuner avec Inès » sera effacé de l'agenda Perso.", ecrireCeQuiSeraSupprime(detail(local = true), textes))
        assertEquals("Cet événement sera effacé de l'agenda Perso.", ecrireCeQuiSeraSupprime(detail(titre = "", local = true), textes))
        assertEquals(
            "Cet événement sera effacé de l'agenda Perso, sur ce téléphone et partout où cet agenda est synchronisé.",
            ecrireCeQuiSeraSupprime(detail(titre = ""), textes),
        )
    }

    @Test fun `les nombres restent colles a leur unite par une espace insecable`() {
        assertEquals("30\u00A0min avant", io.github.auborddulit.mardimcfly.ecran.ecrireRappelDe(30, false, francais, textes))
        assertEquals("30\u00A0min · 1\u00A0jour avant", io.github.auborddulit.mardimcfly.ecran.ecrireLesRappels(listOf(30, 1440), false, francais, textes))
    }

    @Test @Config(qualifiers = "en-rUS")
    fun `en anglais`() {
        assertEquals("Fri, June 19", ecrireDateDuChamp(LocalDate.of(2026, 6, 19), mercredi17, Locale.US))
        assertEquals("On the day at 9:00 AM", ecrireRappelDe(-540, true, anglais, textes))
        assertEquals("The day before at 6:00 PM", ecrireRappelDe(360, true, anglais, textes))
        assertEquals("1 week before at 9:00 AM", ecrireRappelDe(9540, true, anglais, textes))
        assertEquals("None", ecrireLesRappels(emptyList(), false, anglais, textes))
        assertEquals("30 min · 1 day before", ecrireLesRappels(listOf(30, 1440), false, anglais, textes))
        assertEquals("3 reminders", ecrireLesRappels(listOf(10, 30, 1440), false, anglais, textes))
        assertEquals("The reminder will ring 2 h before the start.", ecrireCeQueFeraLeRappel(120, false, anglais, textes))
        assertEquals("Reminder: on the day at 9:00 AM.", ecrireCeQueFeraLeRappel(-540, true, anglais, textes))
        assertEquals("“Déjeuner avec Inès” will be erased from the Perso calendar.", ecrireCeQuiSeraSupprime(detail(local = true), textes))
    }

    // ----- Les répétitions (morceau 7)

    private val tousLes15Jours = Repetition.Simple(Frequence.SEMAINE, 2, jours = listOf(JourDeRepetition(DayOfWeek.WEDNESDAY)))
    private val vendredi19 = LocalDate.of(2026, 6, 19)

    private fun revue(titre: String = "Revue de sprint", local: Boolean = false, repetition: Repetition = tousLes15Jours) = DetailEvenement(
        occurrence = Occurrence(
            1, LocalDateTime.of(2026, 6, 17, 10, 0).atZone(paris).toInstant().toEpochMilli(),
            LocalDateTime.of(2026, 6, 17, 11, 30).atZone(paris).toInstant().toEpochMilli(), false, titre, "Salle Rhône", 2,
        ),
        note = "", repetition = repetition, agenda = AgendaAffiche("Projet", Accent.SAPIN), compte = "Nextcloud · camille",
        lectureSeule = false, rappels = listOf(10), invites = emptyList(), local = local,
    )

    @Test fun `la ligne Repetition du formulaire`() {
        fun ligne(choisie: Repetition.Simple?, fixe: Repetition? = null) = ecrireLaRepetitionChoisie(choisie, fixe, mercredi17, francais, textes).lisible()
        assertEquals("Jamais", ligne(null))
        assertEquals("Chaque semaine, le vendredi", ligne(Repetition.Simple(Frequence.SEMAINE, jours = listOf(JourDeRepetition(DayOfWeek.FRIDAY)))))
        // Dans le formulaire, une fin dans l'année en cours s'écrit sans l'année (maquette 46).
        assertEquals("Toutes les 2 semaines, le mercredi, jusqu'au 30 juin", ligne(tousLes15Jours.copy(jusquAu = LocalDate.of(2026, 6, 30))))
        assertEquals("Toutes les 2 semaines, le mercredi, jusqu'au 30 juin 2027", ligne(tousLes15Jours.copy(jusquAu = LocalDate.of(2027, 6, 30))))
        // Une répétition que l'app ne sait pas changer (maquette 50).
        assertEquals("Particulière", ligne(null, Repetition.Particuliere))
        assertEquals("Chaque mois, le 1ᵉʳ et le 15", ligne(null, Repetition.Simple(Frequence.MOIS, joursDuMois = listOf(1, 15))))
    }

    @Test fun `le petit texte des repetitions toutes faites suit le jour du debut, maquette 45`() {
        val (jour, semaine, mois, annee) = io.github.auborddulit.mardimcfly.calcul.repetitionsProposees(vendredi19)
        assertEquals(null, ecrireLeJourDeLaRepetition(jour, vendredi19, francais, textes))
        assertEquals("le vendredi", ecrireLeJourDeLaRepetition(semaine, vendredi19, francais, textes))
        assertEquals("le 19", ecrireLeJourDeLaRepetition(mois, vendredi19, francais, textes))
        assertEquals("le 19 juin", ecrireLeJourDeLaRepetition(annee, vendredi19, francais, textes))
    }

    @Test fun `ce qui change, selon le choix de la boite Enregistrer pour, maquette 48`() {
        assertEquals(
            "Seul l'événement du mercredi 17 juin change. Les autres restent comme avant.",
            ecrireCeQuiChange(Portee.SEUL, mercredi17, francais, textes),
        )
        assertEquals(
            "L'événement du mercredi 17 juin et tous les suivants changent. Ceux d'avant restent comme avant.",
            ecrireCeQuiChange(Portee.SUIVANTS, mercredi17, francais, textes),
        )
        assertEquals("Tous les événements de la série changent, ceux d'avant aussi.", ecrireCeQuiChange(Portee.TOUS, mercredi17, francais, textes))
    }

    @Test fun `la question de suppression dit d'abord que l'evenement se repete, maquette 49`() {
        assertEquals("« Revue de sprint » se répète toutes les 2 semaines, le mercredi.", ecrireQuIlSeRepete(revue(), mercredi17, francais, textes).lisible())
        assertEquals("Cet événement se répète toutes les 2 semaines, le mercredi.", ecrireQuIlSeRepete(revue(titre = ""), mercredi17, francais, textes).lisible())
        // Une répétition trop particulière : l'app dit qu'il se répète, sans inventer comment.
        assertEquals("« Revue de sprint » se répète.", ecrireQuIlSeRepete(revue(repetition = Repetition.Particuliere), mercredi17, francais, textes))
        assertEquals("Cet événement se répète.", ecrireQuIlSeRepete(revue(titre = "", repetition = Repetition.Particuliere), mercredi17, francais, textes))
    }

    @Test fun `ce qui sera supprime d'une serie, selon le choix, maquette 49`() {
        fun dit(portee: Portee, local: Boolean = false) = ecrireCeQuiSeraSupprimeDeLaSerie(revue(local = local), portee, paris, francais, textes)
        assertEquals(
            "Seul l'événement du mercredi 17 juin sera effacé de l'agenda Projet, sur ce téléphone et partout où cet agenda est synchronisé.",
            dit(Portee.SEUL),
        )
        assertEquals(
            "L'événement du mercredi 17 juin et tous les suivants seront effacés de l'agenda Projet, sur ce téléphone et partout où cet agenda est synchronisé.",
            dit(Portee.SUIVANTS),
        )
        assertEquals(
            "Tous les événements de la série, ceux d'avant aussi, seront effacés de l'agenda Projet, sur ce téléphone et partout où cet agenda est synchronisé.",
            dit(Portee.TOUS),
        )
        // Un agenda rangé sur le téléphone seul : l'app ne parle pas de synchronisation.
        assertEquals("Seul l'événement du mercredi 17 juin sera effacé de l'agenda Projet.", dit(Portee.SEUL, local = true))
        assertEquals("L'événement du mercredi 17 juin et tous les suivants seront effacés de l'agenda Projet.", dit(Portee.SUIVANTS, local = true))
        assertEquals("Tous les événements de la série, ceux d'avant aussi, seront effacés de l'agenda Projet.", dit(Portee.TOUS, local = true))
    }

    @Test @Config(qualifiers = "en-rUS") fun `les phrases des repetitions en anglais`() {
        assertEquals("Never", ecrireLaRepetitionChoisie(null, null, mercredi17, anglais, textes))
        assertEquals("Every 2 weeks, on Wednesday, until June 30", ecrireLaRepetitionChoisie(tousLes15Jours.copy(jusquAu = LocalDate.of(2026, 6, 30)), null, mercredi17, anglais, textes).lisible())
        assertEquals("on June 19", ecrireLeJourDeLaRepetition(Repetition.Simple(Frequence.ANNEE), vendredi19, anglais, textes))
        assertEquals("Only the event on Wednesday, June 17 changes. The others stay as they were.", ecrireCeQuiChange(Portee.SEUL, mercredi17, anglais, textes))
        assertEquals("“Revue de sprint” repeats every 2 weeks, on Wednesday.", ecrireQuIlSeRepete(revue(), mercredi17, anglais, textes).lisible())
        assertEquals(
            "Only the event on Wednesday, June 17 will be removed from the Projet calendar, on this phone and everywhere this calendar is synced.",
            ecrireCeQuiSeraSupprimeDeLaSerie(revue(), Portee.SEUL, paris, anglais, textes),
        )
    }
}

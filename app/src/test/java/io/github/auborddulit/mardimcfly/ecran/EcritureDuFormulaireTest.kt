package io.github.auborddulit.mardimcfly.ecran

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
        note = "Réserver pour deux.", repetition = null, agenda = AgendaAffiche("Perso", Accent.CUIVRE), compte = "Nextcloud · camille",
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
}

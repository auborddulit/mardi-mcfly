package io.github.auborddulit.mardimcfly.ecran

import io.github.auborddulit.mardimcfly.calcul.Occurrence
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale

/** Le texte des notifications de rappel, mot pour mot (maquettes 51 et 52). Données fictives : on est le mercredi 17 juin 2026. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "fr-rFR")
class EcritureDuRappelTest {
    private val paris = ZoneId.of("Europe/Paris")
    private val francais = Ecriture(Locale.FRANCE, heures24 = true)
    private val anglais = Ecriture(Locale.US, heures24 = false)

    private fun a(quand: String) = LocalDateTime.parse("2026-$quand").atZone(paris).toInstant().toEpochMilli()
    private fun evenement(debut: String, fin: String, lieu: String = "") = Occurrence(1, a(debut), a(fin), false, "Titre", lieu, 1)
    private fun journee(premier: LocalDate, dernier: LocalDate = premier, lieu: String = "") = Occurrence(
        1, premier.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        dernier.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(), true, "Titre", lieu, 1,
    )

    private fun ligne(o: Occurrence, ecriture: Ecriture = francais) =
        ecrireLigneDuRappel(o, paris, LocalDate.of(2026, 6, 17), ecriture, RuntimeEnvironment.getApplication().resources)
            .replace('\u00A0', ' ').replace('\u202F', ' ')

    @Test fun `aujourd'hui, les heures et le lieu`() {
        assertEquals("10:00 – 11:30 · Visio", ligne(evenement("06-17T10:00", "06-17T11:30", "Visio")))
        assertEquals("10:00 – 11:30", ligne(evenement("06-17T10:00", "06-17T11:30")))
        assertEquals("10:00", ligne(evenement("06-17T10:00", "06-17T10:00")))
    }

    @Test fun `un autre jour, la date en plus`() {
        assertEquals("Jeudi 18 juin · 08:00 – 10:00 · Gare de Lyon", ligne(evenement("06-18T08:00", "06-18T10:00", "Gare de Lyon")))
        // Lu le lendemain, un rappel resté affiché dit de quel jour il parle.
        assertEquals("Mardi 16 juin · 08:00 – 10:00", ligne(evenement("06-16T08:00", "06-16T10:00")))
    }

    @Test fun `une Journee, puis plusieurs`() {
        assertEquals("Mercredi 17 juin · Journée", ligne(journee(LocalDate.of(2026, 6, 17))))
        assertEquals("Du jeudi 18 au samedi 20 juin · Journée · Lyon", ligne(journee(LocalDate.of(2026, 6, 18), LocalDate.of(2026, 6, 20), "Lyon")))
        assertEquals("Du mardi 30 juin au jeudi 2 juillet · Journée", ligne(journee(LocalDate.of(2026, 6, 30), LocalDate.of(2026, 7, 2))))
        assertEquals(
            "Du jeudi 31 décembre 2026 au samedi 2 janvier 2027 · Journée",
            ligne(journee(LocalDate.of(2026, 12, 31), LocalDate.of(2027, 1, 2))),
        )
    }

    @Test fun `des heures sur deux jours`() {
        assertEquals("Du mercredi 17 juin, 22:00 au jeudi 18 juin, 07:30", ligne(evenement("06-17T22:00", "06-18T07:30")))
    }

    @Test fun `le nom de l'endroit suffit, une adresse seule est ecrite telle quelle`() {
        assertEquals("10:00 – 11:30 · Visio", ligne(evenement("06-17T10:00", "06-17T11:30", "Visio\nhttps://exemple.fr/sprint-12")))
        assertEquals("10:00 – 11:30 · https://exemple.fr/sprint-12", ligne(evenement("06-17T10:00", "06-17T11:30", "https://exemple.fr/sprint-12")))
    }

    @Test @Config(qualifiers = "en-rUS") fun `en anglais`() {
        assertEquals("10:00 AM – 11:30 AM · Visio", ligne(evenement("06-17T10:00", "06-17T11:30", "Visio"), anglais))
        assertEquals("Wednesday, June 17 · All day", ligne(journee(LocalDate.of(2026, 6, 17)), anglais))
        assertEquals("Thursday, June 18 – Saturday, June 20 · All day", ligne(journee(LocalDate.of(2026, 6, 18), LocalDate.of(2026, 6, 20)), anglais))
    }
}

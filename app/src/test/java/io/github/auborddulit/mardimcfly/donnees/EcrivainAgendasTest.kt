package io.github.auborddulit.mardimcfly.donnees

import android.provider.CalendarContract
import io.github.auborddulit.mardimcfly.calcul.AEcrire
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Ce que l'app écrit dans le calendrier du téléphone, vérifié contre un faux calendrier : ce qui
 * est écrit, et surtout ce que l'app répond quand le téléphone refuse ou range autre chose.
 * Données fictives.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EcrivainAgendasTest {
    private lateinit var telephone: FauxCalendrier
    private lateinit var ecrivain: EcrivainAgendas

    private val dejeuner = AEcrire(
        titre = "Déjeuner avec Inès", lieu = "Le Bouchon", note = "", journee = false,
        debut = 1_781_865_000_000, fin = 1_781_868_600_000, fuseau = "Europe/Paris", idAgenda = 3, rappels = listOf(30),
    )

    @Before fun preparer() {
        telephone = Robolectric.buildContentProvider(FauxCalendrier::class.java).create(CalendarContract.AUTHORITY).get()
        ecrivain = EcrivainAgendas(RuntimeEnvironment.getApplication())
    }

    private fun minutesDe(id: Long) = telephone.rappels.filter { it.getAsLong(CalendarContract.Reminders.EVENT_ID) == id }
        .map { it.getAsInteger(CalendarContract.Reminders.MINUTES) }.sorted()

    // ----- Créer

    @Test fun `creer range l'evenement et son rappel, et rend son numero`() {
        val id = ecrivain.creer(dejeuner)
        assertNotNull(id)
        val ecrit = telephone.evenements.getValue(id!!)
        assertEquals("Déjeuner avec Inès", ecrit.getAsString(CalendarContract.Events.TITLE))
        assertEquals("Le Bouchon", ecrit.getAsString(CalendarContract.Events.EVENT_LOCATION))
        assertEquals(3L, ecrit.getAsLong(CalendarContract.Events.CALENDAR_ID))
        assertEquals(dejeuner.debut, ecrit.getAsLong(CalendarContract.Events.DTSTART))
        assertEquals(dejeuner.fin, ecrit.getAsLong(CalendarContract.Events.DTEND))
        assertEquals("Europe/Paris", ecrit.getAsString(CalendarContract.Events.EVENT_TIMEZONE))
        assertEquals(0, ecrit.getAsInteger(CalendarContract.Events.ALL_DAY))
        assertEquals(1, ecrit.getAsInteger(CalendarContract.Events.HAS_ALARM))
        assertEquals(listOf(30), minutesDe(id))
        // Le rappel est une notification du téléphone, jamais un mail.
        assertEquals(CalendarContract.Reminders.METHOD_ALERT, telephone.rappels.single().getAsInteger(CalendarContract.Reminders.METHOD))
    }

    @Test fun `creer n'ecrit ni invite ni organisateur, l'app n'invite personne`() {
        val id = ecrivain.creer(dejeuner)!!
        val colonnes = telephone.evenements.getValue(id).keySet()
        assertFalse(CalendarContract.Events.ORGANIZER in colonnes)
        assertFalse(CalendarContract.Events.HAS_ATTENDEE_DATA in colonnes)
        // Une écriture pour l'événement, une pour son rappel : rien d'autre.
        assertEquals(2, telephone.ecritures)
    }

    @Test fun `une Journee sans rappel est rangee comme telle`() {
        val id = ecrivain.creer(dejeuner.copy(journee = true, fuseau = "UTC", rappels = emptyList()))!!
        val ecrit = telephone.evenements.getValue(id)
        assertEquals(1, ecrit.getAsInteger(CalendarContract.Events.ALL_DAY))
        assertEquals("UTC", ecrit.getAsString(CalendarContract.Events.EVENT_TIMEZONE))
        assertEquals(0, ecrit.getAsInteger(CalendarContract.Events.HAS_ALARM))
        assertTrue(telephone.rappels.isEmpty())
    }

    @Test fun `plusieurs rappels sont tous ranges`() {
        val id = ecrivain.creer(dejeuner.copy(rappels = listOf(30, 1440)))!!
        assertEquals(listOf(30, 1440), minutesDe(id))
    }

    @Test fun `si le telephone refuse, creer ne rend rien`() {
        telephone.refuse = true
        assertNull(ecrivain.creer(dejeuner))
        assertTrue(telephone.evenements.isEmpty())
    }

    @Test fun `si le telephone dit oui mais ne range rien, creer ne rend rien`() {
        telephone.oublie = true
        assertNull(ecrivain.creer(dejeuner))
    }

    @Test fun `si le telephone perd le rappel, creer ne rend rien, l'app ne promet pas un rappel qui ne sonnera pas`() {
        telephone.perdLesRappels = true
        assertNull(ecrivain.creer(dejeuner))
    }

    // ----- Modifier

    @Test fun `modifier le titre n'ecrit que le titre`() {
        val id = ecrivain.creer(dejeuner)!!
        assertTrue(ecrivain.modifier(id, dejeuner, dejeuner.copy(titre = "Déjeuner avec Inès et Léa")))
        assertEquals(listOf(setOf(CalendarContract.Events.TITLE)), telephone.modifications)
        assertEquals("Déjeuner avec Inès et Léa", telephone.evenements.getValue(id).getAsString(CalendarContract.Events.TITLE))
        // Ni les dates, ni le fuseau, ni les rappels n'ont été touchés.
        assertEquals("Europe/Paris", telephone.evenements.getValue(id).getAsString(CalendarContract.Events.EVENT_TIMEZONE))
        assertEquals(listOf(30), minutesDe(id))
        assertEquals(3, telephone.ecritures)
    }

    @Test fun `modifier l'heure ecrit le debut et la fin, et garde le fuseau d'origine`() {
        val id = ecrivain.creer(dejeuner.copy(fuseau = "America/Montreal"))!!
        val decale = dejeuner.copy(debut = dejeuner.debut + 3_600_000, fin = dejeuner.fin + 3_600_000)
        assertTrue(ecrivain.modifier(id, dejeuner, decale))
        val ecrit = telephone.evenements.getValue(id)
        assertEquals(decale.debut, ecrit.getAsLong(CalendarContract.Events.DTSTART))
        assertEquals(decale.fin, ecrit.getAsLong(CalendarContract.Events.DTEND))
        assertEquals("America/Montreal", ecrit.getAsString(CalendarContract.Events.EVENT_TIMEZONE))
        assertFalse(CalendarContract.Events.EVENT_TIMEZONE in telephone.modifications.single())
        assertFalse(CalendarContract.Events.TITLE in telephone.modifications.single())
    }

    @Test fun `passer en Journee ecrit aussi le fuseau`() {
        val id = ecrivain.creer(dejeuner)!!
        val journee = dejeuner.copy(journee = true, debut = 1_781_827_200_000, fin = 1_781_913_600_000, fuseau = "UTC")
        assertTrue(ecrivain.modifier(id, dejeuner, journee))
        val ecrit = telephone.evenements.getValue(id)
        assertEquals(1, ecrit.getAsInteger(CalendarContract.Events.ALL_DAY))
        assertEquals("UTC", ecrit.getAsString(CalendarContract.Events.EVENT_TIMEZONE))
    }

    @Test fun `changer les rappels remplace ceux de cet evenement seulement`() {
        val id = ecrivain.creer(dejeuner)!!
        val autre = ecrivain.creer(dejeuner.copy(titre = "Sport", rappels = listOf(10)))!!
        assertTrue(ecrivain.modifier(id, dejeuner, dejeuner.copy(rappels = listOf(60, 1440))))
        assertEquals(listOf(60, 1440), minutesDe(id))
        assertEquals(listOf(10), minutesDe(autre))
        // Tous les rappels retirés : l'événement dit qu'il n'en a plus.
        assertTrue(ecrivain.modifier(id, dejeuner.copy(rappels = listOf(60, 1440)), dejeuner.copy(rappels = emptyList())))
        assertEquals(emptyList<Int>(), minutesDe(id))
        assertEquals(0, telephone.evenements.getValue(id).getAsInteger(CalendarContract.Events.HAS_ALARM))
    }

    @Test fun `enregistrer sans rien changer n'ecrit rien`() {
        val id = ecrivain.creer(dejeuner)!!
        val avant = telephone.ecritures
        assertTrue(ecrivain.modifier(id, dejeuner, dejeuner))
        assertEquals(avant, telephone.ecritures)
    }

    @Test fun `un titre range avec des espaces autour n'empeche pas de changer le lieu`() {
        val id = ecrivain.creer(dejeuner)!!
        telephone.evenements.getValue(id).put(CalendarContract.Events.TITLE, " Déjeuner avec Inès ")
        assertTrue(ecrivain.modifier(id, dejeuner, dejeuner.copy(lieu = "Chez Paulette")))
        assertEquals(" Déjeuner avec Inès ", telephone.evenements.getValue(id).getAsString(CalendarContract.Events.TITLE))
    }

    @Test fun `si le telephone refuse ou ne range pas le changement, modifier dit non`() {
        val id = ecrivain.creer(dejeuner)!!
        telephone.oublie = true
        assertFalse(ecrivain.modifier(id, dejeuner, dejeuner.copy(titre = "Dîner")))
        telephone.oublie = false
        telephone.refuse = true
        assertFalse(ecrivain.modifier(id, dejeuner, dejeuner.copy(titre = "Dîner")))
        assertEquals("Déjeuner avec Inès", telephone.evenements.getValue(id).getAsString(CalendarContract.Events.TITLE))
    }

    @Test fun `modifier un evenement qui n'existe plus dit non`() {
        assertFalse(ecrivain.modifier(999, dejeuner, dejeuner.copy(titre = "Dîner")))
    }

    // ----- Supprimer

    @Test fun `supprimer enleve l'evenement`() {
        val id = ecrivain.creer(dejeuner)!!
        assertTrue(ecrivain.supprimer(id))
        assertTrue(telephone.evenements.isEmpty())
    }

    @Test fun `un evenement marque supprime en attendant la synchronisation compte comme supprime`() {
        val id = ecrivain.creer(dejeuner)!!
        telephone.marqueSupprime = true
        assertTrue(ecrivain.supprimer(id))
    }

    @Test fun `si l'evenement est toujours la, supprimer dit non`() {
        val id = ecrivain.creer(dejeuner)!!
        telephone.gardeTout = true
        assertFalse(ecrivain.supprimer(id))
        telephone.gardeTout = false
        telephone.refuse = true
        assertFalse(ecrivain.supprimer(id))
        assertEquals(1, telephone.evenements.size)
    }
}

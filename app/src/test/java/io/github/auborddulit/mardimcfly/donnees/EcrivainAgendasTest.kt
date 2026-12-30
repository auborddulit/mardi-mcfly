package io.github.auborddulit.mardimcfly.donnees

import android.content.ContentValues
import android.provider.CalendarContract
import io.github.auborddulit.mardimcfly.calcul.AEcrire
import io.github.auborddulit.mardimcfly.calcul.Serie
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

    // ----- Les événements répétés (morceau 7). Une revue fictive, un mercredi sur deux, de 10:00 à 11:30 à Paris.

    private val heure = 3_600_000L
    private val jour = 24 * heure

    /** Le mercredi 3 juin 2026 à 10:00 à Paris. */
    private val mercredi3 = 1_780_473_600_000
    private val regle = "FREQ=WEEKLY;INTERVAL=2;WKST=MO;BYDAY=WE"
    private val revue = AEcrire(
        titre = "Revue de sprint", lieu = "Salle Rhône", note = "", journee = false,
        debut = mercredi3, fin = mercredi3 + 90 * 60_000, fuseau = "Europe/Paris", idAgenda = 3, rappels = listOf(10, 60), regle = regle,
    )
    private val serie = Serie(regle, premierDebut = mercredi3, fuseau = "Europe/Paris", statut = CalendarContract.Events.STATUS_CONFIRMED)

    /** Le passage du mercredi 17 juin, tel que le formulaire le montre avant tout changement. */
    private val le17 = revue.copy(debut = mercredi3 + 14 * jour, fin = mercredi3 + 14 * jour + 90 * 60_000)

    private fun ecrit(id: Long) = telephone.evenements.getValue(id)

    @Test fun `creer un evenement repete ecrit une duree et une regle, pas de fin`() {
        val id = ecrivain.creer(revue)!!
        assertEquals(regle, ecrit(id).getAsString(CalendarContract.Events.RRULE))
        assertEquals("P5400S", ecrit(id).getAsString(CalendarContract.Events.DURATION))
        assertFalse(ecrit(id).containsKey(CalendarContract.Events.DTEND))
        assertEquals(mercredi3, ecrit(id).getAsLong(CalendarContract.Events.DTSTART))
        assertEquals(listOf(10, 60), minutesDe(id))
    }

    @Test fun `une Journee repetee dure un jour`() {
        val anniversaire = revue.copy(journee = true, debut = 1_781_654_400_000, fin = 1_781_654_400_000 + jour, fuseau = "UTC", regle = "FREQ=YEARLY")
        val id = ecrivain.creer(anniversaire)!!
        assertEquals("P1D", ecrit(id).getAsString(CalendarContract.Events.DURATION))
        assertEquals("FREQ=YEARLY", ecrit(id).getAsString(CalendarContract.Events.RRULE))
    }

    @Test fun `un evenement repete dont la regle n'est pas rangee n'est pas dit enregistre`() {
        telephone.oublie = true
        assertNull(ecrivain.creer(revue))
    }

    // Seulement celui-ci

    @Test fun `modifier seulement ce passage en fait un evenement a part, la serie ne bouge pas`() {
        val id = ecrivain.creer(revue)!!
        val avant = ContentValues(ecrit(id))
        val passage = ecrivain.modifierCePassage(id, le17, le17.copy(titre = "Revue de sprint (déplacée)", lieu = "Salle Saône"), serie.statut)
        assertNotNull(passage)
        assertEquals(avant, ecrit(id))
        val p = ecrit(passage!!)
        assertEquals("Revue de sprint (déplacée)", p.getAsString(CalendarContract.Events.TITLE))
        assertEquals("Salle Saône", p.getAsString(CalendarContract.Events.EVENT_LOCATION))
        assertEquals(id, p.getAsLong(CalendarContract.Events.ORIGINAL_ID))
        assertEquals(le17.debut, p.getAsLong(CalendarContract.Events.ORIGINAL_INSTANCE_TIME))
        assertEquals(le17.debut, p.getAsLong(CalendarContract.Events.DTSTART))
        assertEquals(le17.fin, p.getAsLong(CalendarContract.Events.DTEND))
        assertFalse(p.containsKey(CalendarContract.Events.RRULE))
        // Les rappels de la série sont repris tels quels.
        assertEquals(listOf(10, 60), minutesDe(passage))
        assertEquals(listOf(10, 60), minutesDe(id))
    }

    @Test fun `un passage mis a part garde l'etat de la serie, il ne devient pas provisoire`() {
        val id = ecrivain.creer(revue)!!
        val confirme = ecrivain.modifierCePassage(id, le17, le17.copy(titre = "Autre"), CalendarContract.Events.STATUS_CONFIRMED)!!
        assertEquals(CalendarContract.Events.STATUS_CONFIRMED, ecrit(confirme).getAsInteger(CalendarContract.Events.STATUS))
        // Une série sans état connu : « confirmé », plutôt que le « provisoire » que le téléphone mettrait de lui-même.
        val sansEtat = ecrivain.modifierCePassage(id, le17.copy(debut = le17.debut + 14 * jour, fin = le17.fin + 14 * jour), le17.copy(debut = le17.debut + 14 * jour, fin = le17.fin + 14 * jour, titre = "Autre"), null)!!
        assertEquals(CalendarContract.Events.STATUS_CONFIRMED, ecrit(sansEtat).getAsInteger(CalendarContract.Events.STATUS))
    }

    @Test fun `deplacer seulement ce passage ecrit sa nouvelle heure et sa duree`() {
        val id = ecrivain.creer(revue)!!
        val apres = le17.copy(debut = le17.debut + 4 * heure, fin = le17.debut + 5 * heure)
        val passage = ecrivain.modifierCePassage(id, le17, apres, serie.statut)!!
        assertEquals(apres.debut, ecrit(passage).getAsLong(CalendarContract.Events.DTSTART))
        assertEquals(apres.fin, ecrit(passage).getAsLong(CalendarContract.Events.DTEND))
        // Il remplace bien le passage de 10:00.
        assertEquals(le17.debut, ecrit(passage).getAsLong(CalendarContract.Events.ORIGINAL_INSTANCE_TIME))
    }

    @Test fun `changer les rappels de ce passage ne touche pas ceux de la serie`() {
        val id = ecrivain.creer(revue)!!
        val passage = ecrivain.modifierCePassage(id, le17, le17.copy(rappels = listOf(30)), serie.statut)!!
        assertEquals(listOf(30), minutesDe(passage))
        assertEquals(listOf(10, 60), minutesDe(id))
        assertEquals(1, ecrit(passage).getAsInteger(CalendarContract.Events.HAS_ALARM))
    }

    @Test fun `un passage que le telephone refuse de mettre a part n'est pas dit enregistre`() {
        val id = ecrivain.creer(revue)!!
        telephone.refuseLesPassages = true
        assertNull(ecrivain.modifierCePassage(id, le17, le17.copy(titre = "Autre"), serie.statut))
        telephone.refuseLesPassages = false
        telephone.oublie = true
        assertNull(ecrivain.modifierCePassage(id, le17, le17.copy(titre = "Autre"), serie.statut))
        telephone.oublie = false
        telephone.perdLesRappels = true
        assertNull(ecrivain.modifierCePassage(id, le17, le17.copy(rappels = listOf(30)), serie.statut))
        telephone.perdLesRappels = false
        telephone.refuse = true
        assertNull(ecrivain.modifierCePassage(id, le17, le17.copy(titre = "Autre"), serie.statut))
    }

    // Tous

    @Test fun `modifier tous les passages sans toucher aux heures n'ecrit ni dates ni regle`() {
        val id = ecrivain.creer(revue)!!
        assertTrue(ecrivain.modifierLaSerie(id, serie, le17, le17.copy(titre = "Revue", note = "Apporter les chiffres.")))
        assertEquals(setOf(CalendarContract.Events.TITLE, CalendarContract.Events.DESCRIPTION), telephone.modifications.single())
        assertEquals("Revue", ecrit(id).getAsString(CalendarContract.Events.TITLE))
        assertEquals(mercredi3, ecrit(id).getAsLong(CalendarContract.Events.DTSTART))
        assertEquals(regle, ecrit(id).getAsString(CalendarContract.Events.RRULE))
    }

    @Test fun `changer l'heure de tous les passages deplace le premier d'autant`() {
        val id = ecrivain.creer(revue)!!
        // Le passage du 17 passe de 10:00–11:30 à 14:00–15:00.
        assertTrue(ecrivain.modifierLaSerie(id, serie, le17, le17.copy(debut = le17.debut + 4 * heure, fin = le17.debut + 5 * heure)))
        assertEquals(mercredi3 + 4 * heure, ecrit(id).getAsLong(CalendarContract.Events.DTSTART))
        assertEquals("P3600S", ecrit(id).getAsString(CalendarContract.Events.DURATION))
        assertEquals(regle, ecrit(id).getAsString(CalendarContract.Events.RRULE))
        assertNull(ecrit(id).get(CalendarContract.Events.DTEND))
    }

    @Test fun `changer la repetition de tous les passages ecrit la nouvelle regle`() {
        val id = ecrivain.creer(revue)!!
        assertTrue(ecrivain.modifierLaSerie(id, serie, le17, le17.copy(regle = "FREQ=WEEKLY;WKST=MO;BYDAY=WE")))
        assertEquals("FREQ=WEEKLY;WKST=MO;BYDAY=WE", ecrit(id).getAsString(CalendarContract.Events.RRULE))
        assertEquals(mercredi3, ecrit(id).getAsLong(CalendarContract.Events.DTSTART))
    }

    @Test fun `une regle ecrite par une autre app est gardee telle quelle si la repetition n'a pas change`() {
        val ailleurs = "FREQ=WEEKLY;INTERVAL=2;BYDAY=WE"
        val id = ecrivain.creer(revue.copy(regle = ailleurs))!!
        // Le formulaire écrit la même répétition à sa façon, avant comme après : rien n'a changé.
        assertTrue(ecrivain.modifierLaSerie(id, serie.copy(regle = ailleurs), le17, le17.copy(debut = le17.debut + heure, fin = le17.fin + heure)))
        assertEquals(ailleurs, ecrit(id).getAsString(CalendarContract.Events.RRULE))
    }

    @Test fun `une serie qui ne se repete plus devient un seul evenement, a la date affichee`() {
        val id = ecrivain.creer(revue)!!
        assertTrue(ecrivain.modifierLaSerie(id, serie, le17, le17.copy(regle = null)))
        assertNull(ecrit(id).get(CalendarContract.Events.RRULE))
        assertNull(ecrit(id).get(CalendarContract.Events.DURATION))
        assertEquals(le17.debut, ecrit(id).getAsLong(CalendarContract.Events.DTSTART))
        assertEquals(le17.fin, ecrit(id).getAsLong(CalendarContract.Events.DTEND))
    }

    @Test fun `un evenement simple qui devient repete recoit une duree et une regle`() {
        val id = ecrivain.creer(dejeuner)!!
        assertTrue(ecrivain.modifier(id, dejeuner, dejeuner.copy(regle = "FREQ=DAILY")))
        assertEquals("FREQ=DAILY", ecrit(id).getAsString(CalendarContract.Events.RRULE))
        assertEquals("P3600S", ecrit(id).getAsString(CalendarContract.Events.DURATION))
        assertNull(ecrit(id).get(CalendarContract.Events.DTEND))
    }

    @Test fun `une serie que le telephone ne modifie pas n'est pas dite enregistree`() {
        val id = ecrivain.creer(revue)!!
        telephone.oublie = true
        assertFalse(ecrivain.modifierLaSerie(id, serie, le17, le17.copy(titre = "Revue")))
        assertFalse(ecrivain.modifierLaSerie(id, serie, le17, le17.copy(debut = le17.debut + heure, fin = le17.fin + heure)))
        telephone.oublie = false
        telephone.refuse = true
        assertFalse(ecrivain.modifierLaSerie(id, serie, le17, le17.copy(titre = "Revue")))
    }

    // Celui-ci et les suivants

    @Test fun `modifier celui-ci et les suivants arrete la serie juste avant et cree la suite`() {
        val id = ecrivain.creer(revue)!!
        val suite = le17.copy(titre = "Revue de sprint, nouvelle formule", lieu = "Salle Saône")
        val nouveau = ecrivain.modifierLaSuite(id, serie, le17.debut, journee = false, suite)
        assertNotNull(nouveau)
        // La série d'origine s'arrête une seconde avant le passage du 17 juin, 10:00 à Paris (8:00 en temps universel).
        assertEquals("FREQ=WEEKLY;INTERVAL=2;WKST=MO;BYDAY=WE;UNTIL=20260617T075959Z", ecrit(id).getAsString(CalendarContract.Events.RRULE))
        assertEquals(mercredi3, ecrit(id).getAsLong(CalendarContract.Events.DTSTART))
        assertEquals("Revue de sprint", ecrit(id).getAsString(CalendarContract.Events.TITLE))
        // La suite est un nouvel événement, qui commence au passage et porte la règle.
        val n = ecrit(nouveau!!)
        assertEquals("Revue de sprint, nouvelle formule", n.getAsString(CalendarContract.Events.TITLE))
        assertEquals(le17.debut, n.getAsLong(CalendarContract.Events.DTSTART))
        assertEquals(regle, n.getAsString(CalendarContract.Events.RRULE))
        assertEquals("P5400S", n.getAsString(CalendarContract.Events.DURATION))
        assertEquals(3L, n.getAsLong(CalendarContract.Events.CALENDAR_ID))
        assertEquals(listOf(10, 60), minutesDe(nouveau))
        assertEquals(listOf(10, 60), minutesDe(id))
    }

    @Test fun `une suite qui n'est pas relue telle quelle n'est pas dite enregistree`() {
        val id = ecrivain.creer(revue)!!
        telephone.oublie = true
        assertNull(ecrivain.modifierLaSuite(id, serie, le17.debut, journee = false, le17))
        telephone.oublie = false
        telephone.perdLesRappels = true
        assertNull(ecrivain.modifierLaSuite(id, serie, le17.debut, journee = false, le17))
        telephone.perdLesRappels = false
        telephone.refuse = true
        assertNull(ecrivain.modifierLaSuite(id, serie, le17.debut, journee = false, le17))
    }

    // Supprimer

    @Test fun `supprimer seulement ce passage l'annule, la serie reste entiere`() {
        val id = ecrivain.creer(revue)!!
        val avant = ContentValues(ecrit(id))
        assertTrue(ecrivain.supprimerCePassage(id, le17.debut))
        assertEquals(avant, ecrit(id))
        val annule = telephone.evenements.values.single { it.getAsLong(CalendarContract.Events.ORIGINAL_ID) == id }
        assertEquals(CalendarContract.Events.STATUS_CANCELED, annule.getAsInteger(CalendarContract.Events.STATUS))
        assertEquals(le17.debut, annule.getAsLong(CalendarContract.Events.ORIGINAL_INSTANCE_TIME))
    }

    @Test fun `un passage que le telephone n'annule pas n'est pas dit supprime`() {
        val id = ecrivain.creer(revue)!!
        telephone.refuseLesPassages = true
        assertFalse(ecrivain.supprimerCePassage(id, le17.debut))
        telephone.refuseLesPassages = false
        telephone.oublie = true
        assertFalse(ecrivain.supprimerCePassage(id, le17.debut))
        telephone.oublie = false
        telephone.refuse = true
        assertFalse(ecrivain.supprimerCePassage(id, le17.debut))
    }

    @Test fun `supprimer celui-ci et les suivants arrete la serie, sans rien effacer d'autre`() {
        val id = ecrivain.creer(revue)!!
        assertTrue(ecrivain.supprimerLaSuite(id, serie, le17.debut, journee = false))
        assertEquals("FREQ=WEEKLY;INTERVAL=2;WKST=MO;BYDAY=WE;UNTIL=20260617T075959Z", ecrit(id).getAsString(CalendarContract.Events.RRULE))
        assertEquals(1, telephone.evenements.size)
        assertEquals(listOf(10, 60), minutesDe(id))
    }

    @Test fun `supprimer celui-ci et les suivants depuis le premier passage supprime toute la serie`() {
        val id = ecrivain.creer(revue)!!
        assertTrue(ecrivain.supprimerLaSuite(id, serie, mercredi3, journee = false))
        assertTrue(telephone.evenements.isEmpty())
    }

    @Test fun `une serie que le telephone n'arrete pas n'est pas dite supprimee`() {
        val id = ecrivain.creer(revue)!!
        telephone.oublie = true
        assertFalse(ecrivain.supprimerLaSuite(id, serie, le17.debut, journee = false))
        telephone.oublie = false
        telephone.refuse = true
        assertFalse(ecrivain.supprimerLaSuite(id, serie, le17.debut, journee = false))
    }

    @Test fun `supprimer un passage deja modifie a part l'annule, il n'est pas efface`() {
        val id = ecrivain.creer(revue)!!
        val passage = ecrivain.modifierCePassage(id, le17, le17.copy(titre = "Autre"), serie.statut)!!
        assertTrue(ecrivain.annuler(passage))
        // Effacé, le passage d'origine reviendrait dans la série : il reste donc là, annulé.
        assertEquals(CalendarContract.Events.STATUS_CANCELED, ecrit(passage).getAsInteger(CalendarContract.Events.STATUS))
        assertEquals(id, ecrit(passage).getAsLong(CalendarContract.Events.ORIGINAL_ID))
        telephone.oublie = true
        val autre = le17.copy(debut = le17.debut + 14 * jour, fin = le17.fin + 14 * jour)
        telephone.oublie = false
        val second = ecrivain.modifierCePassage(id, autre, autre.copy(titre = "Autre"), serie.statut)!!
        telephone.oublie = true
        assertFalse(ecrivain.annuler(second))
    }
}

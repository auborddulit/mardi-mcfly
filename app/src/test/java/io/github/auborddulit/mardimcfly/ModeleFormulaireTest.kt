package io.github.auborddulit.mardimcfly

import java.time.DayOfWeek
import io.github.auborddulit.mardimcfly.calcul.avecHeureDeDebut
import io.github.auborddulit.mardimcfly.calcul.Serie
import io.github.auborddulit.mardimcfly.calcul.Repetition
import io.github.auborddulit.mardimcfly.calcul.Portee
import io.github.auborddulit.mardimcfly.calcul.JourDeRepetition
import io.github.auborddulit.mardimcfly.calcul.Frequence
import android.content.ContentValues
import android.Manifest
import android.os.Looper
import android.provider.CalendarContract
import io.github.auborddulit.kit.Accent
import io.github.auborddulit.mardimcfly.calcul.Occurrence
import io.github.auborddulit.mardimcfly.donnees.Agenda
import io.github.auborddulit.mardimcfly.donnees.FauxCalendrier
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
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Le formulaire, de l'ouverture à l'annonce, contre un faux calendrier de téléphone : ce qui est
 * proposé, ce qui est écrit, et ce que l'app annonce quand le téléphone refuse. Données fictives.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ModeleFormulaireTest {
    private val paris = ZoneId.of("Europe/Paris")
    private val vendredi19 = LocalDate.of(2026, 6, 19)
    private val maintenant = LocalDateTime.of(2026, 6, 17, 13, 42)
    private lateinit var telephone: FauxCalendrier
    private lateinit var modele: ModeleFormulaire

    @Before fun preparer() {
        val app = RuntimeEnvironment.getApplication()
        shadowOf(app).grantPermissions(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
        telephone = Robolectric.buildContentProvider(FauxCalendrier::class.java).create(CalendarContract.AUTHORITY).get()
        telephone.agenda(1, "Travail")
        telephone.agenda(2, "Jours fériés", lectureSeule = true)
        telephone.agenda(3, "Perso")
        telephone.agenda(4, "Archives", affiche = false)
        modele = ModeleFormulaire(app)
    }

    /** Laisse finir la lecture ou l'écriture en cours, qui se fait hors de l'écran. */
    private fun attendre(quoi: () -> Boolean) {
        val limite = System.currentTimeMillis() + 10_000
        while (!quoi() && System.currentTimeMillis() < limite) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(10)
        }
        assertTrue("rien ne s'est passé en 10 secondes", quoi())
    }

    private fun agenda(id: Long, affiche: Boolean = true, lectureSeule: Boolean = false) = Agenda(id, "Agenda $id", "camille", 0, affiche, lectureSeule)

    private fun detail(serie: Boolean = false, lectureSeule: Boolean = false, modifiable: Boolean = !lectureSeule, idAgenda: Long = 3) = DetailEvenement(
        occurrence = Occurrence(
            40, LocalDateTime.of(vendredi19, LocalTime.of(12, 30)).atZone(paris).toInstant().toEpochMilli(),
            LocalDateTime.of(vendredi19, LocalTime.of(13, 30)).atZone(paris).toInstant().toEpochMilli(), false, "Déjeuner avec Inès", "Le Bouchon", idAgenda,
        ),
        note = "Réserver pour deux.", repetition = null, agenda = AgendaAffiche("Perso", Accent.ABRICOT), compte = "Nextcloud · camille",
        lectureSeule = lectureSeule, rappels = listOf(30, 1440), invites = emptyList(), modifiable = modifiable, serie = serie,
    )

    // ----- Les agendas proposés

    @Test fun `seuls les agendas affiches ou l'on peut ecrire sont proposes`() {
        val agendas = listOf(agenda(1), agenda(2, lectureSeule = true), agenda(3), agenda(4, affiche = false))
        assertEquals(listOf(1L, 3L), agendasOuEcrire(agendas).map { it.id })
    }

    @Test fun `l'agenda propose est le dernier utilise, sinon le premier de la liste`() {
        val agendas = listOf(agenda(1), agenda(3))
        assertEquals(1L, agendaDOffice(agendas, dernier = null))
        assertEquals(3L, agendaDOffice(agendas, dernier = 3))
        // Le dernier utilisé a été caché ou retiré depuis : retour au premier.
        assertEquals(1L, agendaDOffice(agendas, dernier = 9))
        // Un événement dupliqué reste dans son agenda s'il accepte les écritures.
        assertEquals(3L, agendaDOffice(agendas, dernier = 1, souhaite = 3))
        assertEquals(1L, agendaDOffice(agendas, dernier = 1, souhaite = 2))
        assertNull(agendaDOffice(emptyList(), dernier = 3))
    }

    // ----- Créer

    @Test fun `un nouvel evenement est ecrit, relu, puis annonce, et son agenda devient celui d'office`() {
        modele.nouveau(vendredi19, LocalTime.of(12, 30), maintenant)
        attendre { modele.ouvert != null }
        val f = modele.ouvert!!
        assertFalse(f.modification)
        assertFalse(f.change)
        assertEquals(1L, f.saisie.idAgenda)
        assertEquals(listOf("Travail", "Perso"), f.agendas.flatMap { it.agendas }.map { it.nom })

        modele.changer(f.saisie.copy(titre = "Déjeuner avec Inès", idAgenda = 3))
        assertTrue(modele.ouvert!!.change)
        modele.enregistrer(paris)
        attendre { modele.annonce != null }

        val annonce = modele.annonce as Annonce.Enregistre
        assertTrue(annonce.cree)
        assertEquals(vendredi19, annonce.jour)
        assertNull(modele.ouvert)
        val ecrit = telephone.evenements.getValue(annonce.occurrence.idEvenement)
        assertEquals("Déjeuner avec Inès", ecrit.getAsString(CalendarContract.Events.TITLE))
        assertEquals(3L, ecrit.getAsLong(CalendarContract.Events.CALENDAR_ID))
        assertEquals(1, telephone.rappels.size)

        // Le prochain événement propose « Perso ».
        modele.annonceVue()
        modele.nouveau(vendredi19, null, maintenant)
        attendre { modele.ouvert != null }
        assertEquals(3L, modele.ouvert!!.saisie.idAgenda)
    }

    @Test fun `si le telephone refuse, le formulaire reste ouvert avec la saisie, et l'echec est annonce`() {
        modele.nouveau(vendredi19, null, maintenant)
        attendre { modele.ouvert != null }
        modele.changer(modele.ouvert!!.saisie.copy(titre = "Déjeuner avec Inès"))
        telephone.refuse = true
        modele.enregistrer(paris)
        attendre { modele.annonce != null }
        assertEquals(Annonce.PasEnregistre, modele.annonce)
        assertEquals("Déjeuner avec Inès", modele.ouvert!!.saisie.titre)
        assertFalse(modele.ouvert!!.enCours)
        assertTrue(telephone.evenements.isEmpty())
    }

    @Test fun `une fin avant le debut n'est jamais ecrite`() {
        modele.nouveau(vendredi19, LocalTime.of(12, 30), maintenant)
        attendre { modele.ouvert != null }
        val s = modele.ouvert!!.saisie
        modele.changer(s.copy(fin = s.debut.minusHours(1)))
        modele.enregistrer(paris)
        shadowOf(Looper.getMainLooper()).idle()
        assertNull(modele.annonce)
        assertNotNull(modele.ouvert)
        assertEquals(0, telephone.ecritures)
    }

    @Test fun `sans agenda ou ecrire, le formulaire ne s'ouvre pas et l'app le dit`() {
        telephone.agendas.clear()
        telephone.agenda(2, "Jours fériés", lectureSeule = true)
        modele.nouveau(vendredi19, null, maintenant)
        attendre { modele.annonce != null }
        assertEquals(Annonce.AucunAgendaOuEcrire, modele.annonce)
        assertNull(modele.ouvert)
    }

    // ----- Modifier, dupliquer, supprimer

    @Test fun `modifier ouvre le formulaire rempli, sans choix d'agenda, et l'agenda ne change jamais`() {
        modele.modifier(detail(), paris)
        val f = modele.ouvert!!
        assertTrue(f.modification)
        assertFalse(f.change)
        assertEquals("Déjeuner avec Inès", f.saisie.titre)
        assertEquals(listOf(30, 1440), f.saisie.rappelsChoisis)
        assertTrue(f.agendas.isEmpty())
        assertEquals("Perso", f.agendaFixe?.nom)
        modele.changer(f.saisie.copy(lieu = "Chez Paulette", idAgenda = 1))
        assertEquals(3L, modele.ouvert!!.saisie.idAgenda)
        assertEquals("Chez Paulette", modele.ouvert!!.saisie.lieu)
    }

    @Test fun `un evenement en lecture seule, organise par un autre, ou une serie ou l'app ne sait pas ecrire, n'ouvre pas le formulaire`() {
        modele.modifier(detail(lectureSeule = true), paris)
        assertNull(modele.ouvert)
        modele.modifier(detail(modifiable = false), paris)
        assertNull(modele.ouvert)
        modele.modifier(detail(serie = true), paris)
        assertNull(modele.ouvert)
    }

    @Test fun `dupliquer ouvre un nouvel evenement deja rempli, dans le meme agenda`() {
        modele.dupliquer(detail(), paris)
        attendre { modele.ouvert != null }
        val f = modele.ouvert!!
        assertFalse(f.modification)
        // Déjà rempli : le quitter sans enregistrer pose la question.
        assertTrue(f.change)
        assertEquals("Déjeuner avec Inès", f.saisie.titre)
        assertEquals("Réserver pour deux.", f.saisie.note)
        assertEquals(3L, f.saisie.idAgenda)
        assertEquals(listOf(30, 1440), f.saisie.rappelsChoisis)
    }

    @Test fun `dupliquer un evenement d'un agenda en lecture seule le propose dans un agenda ou ecrire`() {
        modele.dupliquer(detail(lectureSeule = true, idAgenda = 2), paris)
        attendre { modele.ouvert != null }
        assertEquals(1L, modele.ouvert!!.saisie.idAgenda)
    }

    @Test fun `supprimer annonce la suppression, ou l'echec si l'evenement est toujours la`() {
        telephone.evenements[40] = android.content.ContentValues().apply { put(CalendarContract.Events.DELETED, 0) }
        telephone.gardeTout = true
        modele.supprimer(detail())
        attendre { modele.annonce != null }
        assertEquals(Annonce.PasSupprime, modele.annonce)
        modele.annonceVue()
        telephone.gardeTout = false
        modele.supprimer(detail())
        attendre { modele.annonce != null }
        assertEquals(Annonce.Supprime, modele.annonce)
        assertTrue(telephone.evenements.isEmpty())
    }

    @Test fun `un agenda en lecture seule reste en lecture seule, rien n'y est supprime`() {
        telephone.evenements[40] = android.content.ContentValues().apply { put(CalendarContract.Events.DELETED, 0) }
        modele.supprimer(detail(lectureSeule = true))
        // Un événement répété : sans réponse à la question « lesquels ? », rien n'est supprimé non plus.
        modele.supprimer(detail(serie = true))
        shadowOf(Looper.getMainLooper()).idle()
        Thread.sleep(100)
        shadowOf(Looper.getMainLooper()).idle()
        assertNull(modele.annonce)
        assertEquals(1, telephone.evenements.size)
        assertEquals(0, telephone.ecritures)
    }

    // ----- Les événements répétés (morceau 7). Une revue fictive, un mercredi sur deux, de 10:00 à 11:30.

    private fun ms(jour: Int, heure: Int, minute: Int = 0, mois: Int = 6) = LocalDateTime.of(2026, mois, jour, heure, minute).atZone(paris).toInstant().toEpochMilli()
    private val regle = "FREQ=WEEKLY;INTERVAL=2;BYDAY=WE"
    private val tousLes15Jours = Repetition.Simple(Frequence.SEMAINE, 2, jours = listOf(JourDeRepetition(DayOfWeek.WEDNESDAY)))

    /** Range la série dans le faux téléphone : le premier passage est le mercredi 3 juin. */
    private fun rangerLaRevue(regleEcrite: String = regle) {
        telephone.evenements[40] = ContentValues().apply {
            put(CalendarContract.Events.TITLE, "Revue de sprint")
            put(CalendarContract.Events.EVENT_LOCATION, "Salle Rhône")
            put(CalendarContract.Events.DESCRIPTION, "")
            put(CalendarContract.Events.ALL_DAY, 0)
            put(CalendarContract.Events.DTSTART, ms(3, 10))
            put(CalendarContract.Events.DURATION, "P5400S")
            put(CalendarContract.Events.RRULE, regleEcrite)
            put(CalendarContract.Events.EVENT_TIMEZONE, "Europe/Paris")
            put(CalendarContract.Events.CALENDAR_ID, 2L)
            put(CalendarContract.Events.DELETED, 0)
        }
        for (minutes in listOf(10, 60)) {
            telephone.rappels.add(
                ContentValues().apply {
                    put(CalendarContract.Reminders.EVENT_ID, 40L)
                    put(CalendarContract.Reminders.MINUTES, minutes)
                },
            )
        }
    }

    /** Le passage de la revue ouvert dans le détail : celui du mercredi 17 juin, sauf autre [jour]. */
    private fun revue(jour: Int = 17, repetition: Repetition = tousLes15Jours, serie: Serie? = Serie(regle, ms(3, 10), "Europe/Paris", statut = CalendarContract.Events.STATUS_CONFIRMED)) =
        DetailEvenement(
            occurrence = Occurrence(40, ms(jour, 10), ms(jour, 11, 30), false, "Revue de sprint", "Salle Rhône", 2),
            note = "", repetition = repetition, agenda = AgendaAffiche("Projet", Accent.SAPIN), compte = "Nextcloud · camille",
            lectureSeule = false, rappels = listOf(10, 60), invites = emptyList(), origine = serie,
        )

    private fun ecrit(id: Long) = telephone.evenements.getValue(id)
    private fun lesAutres() = telephone.evenements.filterKeys { it != 40L }

    private fun enregistrer(portee: Portee?) {
        modele.enregistrer(paris, portee)
        attendre { modele.annonce != null }
    }

    @Test fun `modifier un evenement repete ouvre le formulaire avec sa repetition`() {
        modele.modifier(revue(), paris)
        val f = modele.ouvert!!
        assertEquals(tousLes15Jours, f.saisie.repetition)
        assertNotNull(f.origine)
        assertNull(f.repetitionFixe)
        assertFalse(f.change)
    }

    @Test fun `les choix proposes au moment d'enregistrer suivent ce qui a change`() {
        modele.modifier(revue(), paris)
        val depart = modele.ouvert!!.saisie
        modele.changer(depart.copy(lieu = "Salle Saône"))
        assertEquals(listOf(Portee.SEUL, Portee.SUIVANTS, Portee.TOUS), modele.ouvert!!.portees(paris))
        // La répétition change : « Seulement celui-ci » n'a plus de sens.
        modele.changer(depart.copy(repetition = tousLes15Jours.copy(intervalle = 1)))
        assertEquals(listOf(Portee.SUIVANTS, Portee.TOUS), modele.ouvert!!.portees(paris))
        modele.changer(depart.copy(repetition = null))
        assertEquals(listOf(Portee.SUIVANTS, Portee.TOUS), modele.ouvert!!.portees(paris))
        modele.changer(depart.copy(journee = true))
        assertEquals(listOf(Portee.SUIVANTS, Portee.TOUS), modele.ouvert!!.portees(paris))
    }

    @Test fun `avec des invites, ou une serie que l'app ne sait pas arreter, la suite n'est pas proposee`() {
        modele.modifier(revue(serie = Serie(regle, ms(3, 10), aDesInvites = true)), paris)
        modele.changer(modele.ouvert!!.saisie.copy(lieu = "Salle Saône"))
        assertEquals(listOf(Portee.SEUL, Portee.TOUS), modele.ouvert!!.portees(paris))
        modele.fermer()
        modele.modifier(revue(serie = Serie(regle, ms(3, 10), coupable = false)), paris)
        modele.changer(modele.ouvert!!.saisie.copy(lieu = "Salle Saône"))
        assertEquals(listOf(Portee.SEUL, Portee.TOUS), modele.ouvert!!.portees(paris))
        modele.fermer()
        // Une série « 10 fois » dont le téléphone ne dit pas la fin : l'app ne devine pas où arrêter la suite.
        modele.modifier(revue(repetition = tousLes15Jours.copy(fois = 10), serie = Serie("$regle;COUNT=10", ms(3, 10))), paris)
        modele.changer(modele.ouvert!!.saisie.copy(lieu = "Salle Saône"))
        assertEquals(listOf(Portee.SEUL, Portee.TOUS), modele.ouvert!!.portees(paris))
    }

    @Test fun `sans reponse a la question, rien n'est ecrit dans la serie`() {
        rangerLaRevue()
        modele.modifier(revue(), paris)
        modele.changer(modele.ouvert!!.saisie.copy(titre = "Revue"))
        modele.enregistrer(paris)
        shadowOf(Looper.getMainLooper()).idle()
        Thread.sleep(100)
        shadowOf(Looper.getMainLooper()).idle()
        assertNull(modele.annonce)
        assertEquals(0, telephone.ecritures)
        assertFalse(modele.ouvert!!.enCours)
    }

    @Test fun `un choix qui n'est pas propose n'ecrit rien`() {
        rangerLaRevue()
        modele.modifier(revue(), paris)
        modele.changer(modele.ouvert!!.saisie.copy(repetition = tousLes15Jours.copy(intervalle = 1)))
        modele.enregistrer(paris, Portee.SEUL)
        shadowOf(Looper.getMainLooper()).idle()
        Thread.sleep(100)
        shadowOf(Looper.getMainLooper()).idle()
        assertNull(modele.annonce)
        assertEquals(0, telephone.ecritures)
    }

    @Test fun `Seulement celui-ci met ce passage a part, la serie ne change pas`() {
        rangerLaRevue()
        val avant = ContentValues(ecrit(40))
        modele.modifier(revue(), paris)
        modele.changer(modele.ouvert!!.saisie.copy(lieu = "Salle Saône"))
        enregistrer(Portee.SEUL)

        val annonce = modele.annonce as Annonce.Enregistre
        assertFalse(annonce.cree)
        assertNull(modele.ouvert)
        assertEquals(avant, ecrit(40))
        val (id, passage) = lesAutres().entries.single().toPair()
        // L'app rouvre le passage mis à part, pas la série.
        assertEquals(id, annonce.occurrence.idEvenement)
        assertEquals(ms(17, 10), annonce.occurrence.debut)
        assertEquals("Salle Saône", passage.getAsString(CalendarContract.Events.EVENT_LOCATION))
        assertEquals(40L, passage.getAsLong(CalendarContract.Events.ORIGINAL_ID))
        assertEquals(ms(17, 10), passage.getAsLong(CalendarContract.Events.ORIGINAL_INSTANCE_TIME))
        assertEquals(CalendarContract.Events.STATUS_CONFIRMED, passage.getAsInteger(CalendarContract.Events.STATUS))
    }

    @Test fun `Celui-ci et les suivants arrete la serie avant ce passage et cree la suite`() {
        rangerLaRevue()
        modele.modifier(revue(), paris)
        val depart = modele.ouvert!!.saisie
        modele.changer(depart.copy(lieu = "Salle Saône").avecHeureDeDebut(LocalTime.of(14, 0)))
        enregistrer(Portee.SUIVANTS)

        val annonce = modele.annonce as Annonce.Enregistre
        // La série d'origine s'arrête une seconde avant le passage du 17 juin à 10:00 (8:00 en temps universel), et garde son lieu.
        assertEquals("$regle;UNTIL=20260617T075959Z", ecrit(40).getAsString(CalendarContract.Events.RRULE))
        assertEquals("Salle Rhône", ecrit(40).getAsString(CalendarContract.Events.EVENT_LOCATION))
        assertEquals(ms(3, 10), ecrit(40).getAsLong(CalendarContract.Events.DTSTART))
        val (id, suite) = lesAutres().entries.single().toPair()
        assertEquals(id, annonce.occurrence.idEvenement)
        assertEquals("Salle Saône", suite.getAsString(CalendarContract.Events.EVENT_LOCATION))
        assertEquals(ms(17, 14), suite.getAsLong(CalendarContract.Events.DTSTART))
        assertEquals("P5400S", suite.getAsString(CalendarContract.Events.DURATION))
        // La répétition n'a pas été touchée : la suite garde la règle telle que l'autre app l'a écrite.
        assertEquals(regle, suite.getAsString(CalendarContract.Events.RRULE))
        assertEquals(2L, suite.getAsLong(CalendarContract.Events.CALENDAR_ID))
        assertEquals(listOf(10, 60), telephone.rappels.filter { it.getAsLong(CalendarContract.Reminders.EVENT_ID) == id }.map { it.getAsInteger(CalendarContract.Reminders.MINUTES) }.sorted())
    }

    @Test fun `la suite d'une serie de 10 fois s'arrete le jour ou la serie s'arretait`() {
        rangerLaRevue("$regle;COUNT=10")
        // Dix passages, un mercredi sur deux à partir du 3 juin : le dernier est le mercredi 7 octobre.
        modele.modifier(revue(repetition = tousLes15Jours.copy(fois = 10), serie = Serie("$regle;COUNT=10", ms(3, 10), "Europe/Paris", dernierDebut = ms(7, 10, mois = 10))), paris)
        modele.changer(modele.ouvert!!.saisie.copy(lieu = "Salle Saône"))
        enregistrer(Portee.SUIVANTS)
        assertEquals("$regle;UNTIL=20260617T075959Z", ecrit(40).getAsString(CalendarContract.Events.RRULE))
        // Le 7 octobre compris en entier : 23:59:59 à Paris, soit 21:59:59 en temps universel.
        assertEquals("$regle;UNTIL=20261007T215959Z", lesAutres().values.single().getAsString(CalendarContract.Events.RRULE))
    }

    @Test fun `changer la repetition pour celui-ci et les suivants ecrit la nouvelle regle dans la suite`() {
        rangerLaRevue()
        modele.modifier(revue(), paris)
        modele.changer(modele.ouvert!!.saisie.copy(repetition = tousLes15Jours.copy(intervalle = 1)))
        enregistrer(Portee.SUIVANTS)
        assertEquals("$regle;UNTIL=20260617T075959Z", ecrit(40).getAsString(CalendarContract.Events.RRULE))
        assertEquals("FREQ=WEEKLY;WKST=MO;BYDAY=WE", lesAutres().values.single().getAsString(CalendarContract.Events.RRULE))
    }

    @Test fun `depuis le premier passage, les suivants, c'est toute la serie`() {
        rangerLaRevue()
        modele.modifier(revue(jour = 3), paris)
        modele.changer(modele.ouvert!!.saisie.copy(lieu = "Salle Saône"))
        enregistrer(Portee.SUIVANTS)
        assertTrue(modele.annonce is Annonce.Enregistre)
        assertTrue(lesAutres().isEmpty())
        assertEquals("Salle Saône", ecrit(40).getAsString(CalendarContract.Events.EVENT_LOCATION))
        assertEquals(regle, ecrit(40).getAsString(CalendarContract.Events.RRULE))
    }

    @Test fun `Tous change la serie entiere, et deplace son premier passage comme le passage affiche`() {
        rangerLaRevue()
        modele.modifier(revue(), paris)
        modele.changer(modele.ouvert!!.saisie.copy(titre = "Revue").avecHeureDeDebut(LocalTime.of(14, 0)))
        enregistrer(Portee.TOUS)

        val annonce = modele.annonce as Annonce.Enregistre
        assertTrue(lesAutres().isEmpty())
        assertEquals("Revue", ecrit(40).getAsString(CalendarContract.Events.TITLE))
        assertEquals(ms(3, 14), ecrit(40).getAsLong(CalendarContract.Events.DTSTART))
        assertEquals(regle, ecrit(40).getAsString(CalendarContract.Events.RRULE))
        // L'app rouvre le même passage, à sa nouvelle heure.
        assertEquals(40L, annonce.occurrence.idEvenement)
        assertEquals(ms(17, 14), annonce.occurrence.debut)
    }

    @Test fun `Tous, avec Jamais, fait de la serie un seul evenement`() {
        rangerLaRevue()
        modele.modifier(revue(), paris)
        modele.changer(modele.ouvert!!.saisie.copy(repetition = null))
        enregistrer(Portee.TOUS)
        assertTrue(modele.annonce is Annonce.Enregistre)
        assertNull(ecrit(40).get(CalendarContract.Events.RRULE))
        assertEquals(ms(17, 10), ecrit(40).getAsLong(CalendarContract.Events.DTSTART))
        assertEquals(ms(17, 11, 30), ecrit(40).getAsLong(CalendarContract.Events.DTEND))
    }

    @Test fun `un evenement repete enregistre sans changement n'ecrit rien`() {
        rangerLaRevue()
        modele.modifier(revue(), paris)
        enregistrer(null)
        assertTrue(modele.annonce is Annonce.Enregistre)
        assertEquals(0, telephone.ecritures)
    }

    @Test fun `si le telephone refuse de mettre le passage a part, l'echec est annonce et la saisie reste`() {
        rangerLaRevue()
        telephone.refuseLesPassages = true
        modele.modifier(revue(), paris)
        modele.changer(modele.ouvert!!.saisie.copy(lieu = "Salle Saône"))
        enregistrer(Portee.SEUL)
        assertEquals(Annonce.PasEnregistre, modele.annonce)
        assertEquals("Salle Saône", modele.ouvert!!.saisie.lieu)
        assertFalse(modele.ouvert!!.enCours)
    }

    @Test fun `une repetition creee ailleurs reste telle quelle, quoi que dise l'ecran`() {
        val ailleurs = "FREQ=MONTHLY;BYDAY=MO,TU,WE;BYSETPOS=-1"
        rangerLaRevue(ailleurs)
        modele.modifier(revue(repetition = Repetition.Particuliere, serie = Serie(ailleurs, ms(3, 10), "Europe/Paris")), paris)
        val f = modele.ouvert!!
        assertEquals(Repetition.Particuliere, f.repetitionFixe)
        assertNull(f.saisie.repetition)
        modele.changer(f.saisie.copy(titre = "Revue", repetition = Repetition.Simple(Frequence.JOUR)))
        assertNull(modele.ouvert!!.saisie.repetition)
        enregistrer(Portee.TOUS)
        assertTrue(modele.annonce is Annonce.Enregistre)
        assertEquals("Revue", ecrit(40).getAsString(CalendarContract.Events.TITLE))
        assertEquals(ailleurs, ecrit(40).getAsString(CalendarContract.Events.RRULE))
    }

    @Test fun `une repetition simple que l'ecran ne sait pas montrer n'est pas proposee a la modification`() {
        val deuxJours = Repetition.Simple(Frequence.MOIS, joursDuMois = listOf(3, 17))
        modele.modifier(revue(repetition = deuxJours, serie = Serie("FREQ=MONTHLY;BYMONTHDAY=3,17", ms(3, 10))), paris)
        assertEquals(deuxJours, modele.ouvert!!.repetitionFixe)
        assertNull(modele.ouvert!!.saisie.repetition)
    }

    @Test fun `un passage deja modifie a part se modifie seul, sans question`() {
        telephone.evenements[41] = ContentValues().apply {
            put(CalendarContract.Events.TITLE, "Revue de sprint")
            put(CalendarContract.Events.EVENT_LOCATION, "Salle Rhône")
            put(CalendarContract.Events.DESCRIPTION, "")
            put(CalendarContract.Events.ALL_DAY, 0)
            put(CalendarContract.Events.DTSTART, ms(17, 10))
            put(CalendarContract.Events.DTEND, ms(17, 11, 30))
            put(CalendarContract.Events.ORIGINAL_ID, 40L)
            put(CalendarContract.Events.CALENDAR_ID, 2L)
            put(CalendarContract.Events.DELETED, 0)
        }
        val passage = revue(serie = null).let { it.copy(occurrence = it.occurrence.copy(idEvenement = 41), rappels = emptyList(), exception = true) }
        modele.modifier(passage, paris)
        val f = modele.ouvert!!
        assertNull(f.origine)
        assertTrue(f.passageAPart)
        // La répétition de la série est montrée, mais ne se change pas d'ici.
        assertEquals(tousLes15Jours, f.repetitionFixe)
        assertTrue(f.portees(paris).isEmpty())
        modele.changer(f.saisie.copy(lieu = "Salle Saône"))
        enregistrer(null)
        assertTrue(modele.annonce is Annonce.Enregistre)
        assertEquals("Salle Saône", ecrit(41).getAsString(CalendarContract.Events.EVENT_LOCATION))
        assertNull(ecrit(41).get(CalendarContract.Events.RRULE))
    }

    // Supprimer un événement répété

    private fun supprimer(detail: DetailEvenement, portee: Portee?) {
        modele.supprimer(detail, portee)
        attendre { modele.annonce != null }
    }

    @Test fun `supprimer seulement celui-ci annule ce passage, la serie reste entiere`() {
        rangerLaRevue()
        val avant = ContentValues(ecrit(40))
        supprimer(revue(), Portee.SEUL)
        assertEquals(Annonce.Supprime, modele.annonce)
        assertEquals(avant, ecrit(40))
        val annule = lesAutres().values.single()
        assertEquals(CalendarContract.Events.STATUS_CANCELED, annule.getAsInteger(CalendarContract.Events.STATUS))
        assertEquals(ms(17, 10), annule.getAsLong(CalendarContract.Events.ORIGINAL_INSTANCE_TIME))
    }

    @Test fun `supprimer celui-ci et les suivants arrete la serie juste avant`() {
        rangerLaRevue()
        supprimer(revue(), Portee.SUIVANTS)
        assertEquals(Annonce.Supprime, modele.annonce)
        assertEquals("$regle;UNTIL=20260617T075959Z", ecrit(40).getAsString(CalendarContract.Events.RRULE))
        assertEquals(1, telephone.evenements.size)
    }

    @Test fun `supprimer tous efface la serie`() {
        rangerLaRevue()
        supprimer(revue(), Portee.TOUS)
        assertEquals(Annonce.Supprime, modele.annonce)
        assertTrue(telephone.evenements.isEmpty())
    }

    @Test fun `sans reponse a la question, rien n'est supprime d'une serie`() {
        rangerLaRevue()
        modele.supprimer(revue())
        // Un choix qui n'est pas proposé ne supprime rien non plus.
        modele.supprimer(revue(serie = Serie(regle, ms(3, 10), coupable = false)), Portee.SUIVANTS)
        shadowOf(Looper.getMainLooper()).idle()
        Thread.sleep(100)
        shadowOf(Looper.getMainLooper()).idle()
        assertNull(modele.annonce)
        assertEquals(0, telephone.ecritures)
        assertEquals(regle, ecrit(40).getAsString(CalendarContract.Events.RRULE))
    }

    @Test fun `un passage que le telephone n'annule pas n'est pas dit supprime`() {
        rangerLaRevue()
        telephone.refuseLesPassages = true
        supprimer(revue(), Portee.SEUL)
        assertEquals(Annonce.PasSupprime, modele.annonce)
    }

    @Test fun `supprimer un passage deja modifie a part l'annule, sans toucher a la serie`() {
        rangerLaRevue()
        telephone.evenements[41] = ContentValues().apply {
            put(CalendarContract.Events.ORIGINAL_ID, 40L)
            put(CalendarContract.Events.STATUS, CalendarContract.Events.STATUS_CONFIRMED)
            put(CalendarContract.Events.DELETED, 0)
        }
        val avant = ContentValues(ecrit(40))
        val passage = revue(serie = null).let { it.copy(occurrence = it.occurrence.copy(idEvenement = 41), exception = true) }
        assertTrue(passage.porteesDeSuppression.isEmpty())
        supprimer(passage, null)
        assertEquals(Annonce.Supprime, modele.annonce)
        assertEquals(CalendarContract.Events.STATUS_CANCELED, ecrit(41).getAsInteger(CalendarContract.Events.STATUS))
        assertEquals(avant, ecrit(40))
    }

    @Test fun `une serie sans regle ne propose que Tous, et ne se modifie pas`() {
        val sansRegle = revue(repetition = Repetition.Particuliere, serie = null)
        assertEquals(listOf(Portee.TOUS), sansRegle.porteesDeSuppression)
        modele.modifier(sansRegle, paris)
        assertNull(modele.ouvert)
    }

    @Test fun `une repetition qui s'arrete avant le debut n'est jamais ecrite`() {
        modele.nouveau(vendredi19, LocalTime.of(12, 30), maintenant)
        attendre { modele.ouvert != null }
        modele.changer(modele.ouvert!!.saisie.copy(titre = "Stage", repetition = Repetition.Simple(Frequence.JOUR, jusquAu = LocalDate.of(2026, 6, 18))))
        modele.enregistrer(paris)
        shadowOf(Looper.getMainLooper()).idle()
        Thread.sleep(100)
        shadowOf(Looper.getMainLooper()).idle()
        assertNull(modele.annonce)
        assertEquals(0, telephone.ecritures)
        assertNotNull(modele.ouvert)
    }

    @Test fun `un nouvel evenement repete est ecrit avec sa regle`() {
        modele.nouveau(vendredi19, LocalTime.of(12, 30), maintenant)
        attendre { modele.ouvert != null }
        modele.changer(modele.ouvert!!.saisie.copy(titre = "Piscine", repetition = Repetition.Simple(Frequence.SEMAINE, jours = listOf(JourDeRepetition(DayOfWeek.FRIDAY)))))
        modele.enregistrer(paris)
        attendre { modele.annonce != null }
        val annonce = modele.annonce as Annonce.Enregistre
        val ecrit = telephone.evenements.getValue(annonce.occurrence.idEvenement)
        assertEquals("FREQ=WEEKLY;WKST=MO;BYDAY=FR", ecrit.getAsString(CalendarContract.Events.RRULE))
        assertEquals("P3600S", ecrit.getAsString(CalendarContract.Events.DURATION))
        assertFalse(ecrit.containsKey(CalendarContract.Events.DTEND))
    }
}

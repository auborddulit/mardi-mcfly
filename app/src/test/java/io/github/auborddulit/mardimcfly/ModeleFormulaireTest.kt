package io.github.auborddulit.mardimcfly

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
        note = "Réserver pour deux.", repetition = null, agenda = AgendaAffiche("Perso", Accent.CUIVRE), compte = "Nextcloud · camille",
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

    @Test fun `un evenement en lecture seule, organise par un autre ou repete n'ouvre pas le formulaire`() {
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
        modele.supprimer(detail(serie = true))
        shadowOf(Looper.getMainLooper()).idle()
        Thread.sleep(100)
        shadowOf(Looper.getMainLooper()).idle()
        assertNull(modele.annonce)
        assertEquals(1, telephone.evenements.size)
        assertEquals(0, telephone.ecritures)
    }
}

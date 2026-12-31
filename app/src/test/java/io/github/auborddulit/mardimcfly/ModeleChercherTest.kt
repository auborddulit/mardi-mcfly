package io.github.auborddulit.mardimcfly

import android.Manifest
import android.app.Application
import android.content.ContentValues
import android.os.Looper
import android.provider.CalendarContract.AUTHORITY
import android.provider.CalendarContract.Events
import io.github.auborddulit.mardimcfly.donnees.FauxCalendrier
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** La recherche contre un faux calendrier de téléphone : ce qui est lu, et quand. Données fictives. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ModeleChercherTest {
    private val app: Application get() = RuntimeEnvironment.getApplication()
    private lateinit var telephone: FauxCalendrier
    private lateinit var modele: ModeleChercher
    private val maintenant = System.currentTimeMillis()
    private val heure = 3_600_000L
    private val jour = 24 * heure

    @Before fun preparer() {
        telephone = Robolectric.buildContentProvider(FauxCalendrier::class.java).create(AUTHORITY).get()
        shadowOf(app).grantPermissions(Manifest.permission.READ_CALENDAR)
        telephone.agenda(1, "Travail")
        modele = ModeleChercher(app)
    }

    @After fun ranger() = modele.fermer()

    private fun evenement(id: Long, titre: String, debut: Long, lieu: String = "", autres: ContentValues.() -> Unit = {}) {
        telephone.evenements[id] = ContentValues().apply {
            put(Events.TITLE, titre)
            put(Events.EVENT_LOCATION, lieu)
            put(Events.DTSTART, debut)
            put(Events.DTEND, debut + heure)
            put(Events.ALL_DAY, 0)
            put(Events.CALENDAR_ID, 1)
            put(Events.DELETED, 0)
            autres()
        }
    }

    private fun serie(id: Long, titre: String, debuts: List<Long>, dernier: Long? = null) {
        evenement(id, titre, debuts.first()) {
            putNull(Events.DTEND)
            put(Events.DURATION, "P3600S")
            put(Events.RRULE, "FREQ=WEEKLY")
            if (dernier != null) put(Events.LAST_DATE, dernier)
        }
        telephone.debutsDesPassages[id] = debuts
    }

    private fun attendre(condition: () -> Boolean) {
        val limite = System.currentTimeMillis() + 10_000
        while (System.currentTimeMillis() < limite) {
            shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(500))
            if (condition()) return
            Thread.sleep(5)
        }
        throw AssertionError("rien n'est venu : ${modele.etat}")
    }

    private fun chercher(saisie: String): EtatRecherche.Pret {
        if (!modele.ouvert) modele.ouvrir()
        modele.changer(saisie)
        attendre { modele.etat is EtatRecherche.Pret }
        return modele.etat as EtatRecherche.Pret
    }

    private fun EtatRecherche.Pret.aVenir() = trouves.aVenir.flatMap { it.lignes }.map { it.occurrence.titre }
    private fun EtatRecherche.Pret.passes() = trouves.passes.flatMap { it.lignes }.map { it.occurrence.titre }

    @Test fun `trouve par le titre ou le lieu, sans limite de date`() {
        evenement(1, "Salon du vélo", maintenant + 900 * jour, "Lyon, Eurexpo")
        evenement(2, "Point client Lyon", maintenant - 4000 * jour)
        evenement(3, "Sport", maintenant + jour)
        val e = chercher("lyon")
        assertEquals(listOf("Salon du vélo"), e.aVenir())
        assertEquals(listOf("Point client Lyon"), e.passes())
        assertEquals("Travail", e.agendas.getValue(1).nom)
    }

    @Test fun `ni les agendas caches, ni les evenements annules ou supprimes`() {
        evenement(1, "Lyon caché", maintenant + jour) { put(Events.VISIBLE, 0) }
        evenement(2, "Lyon annulé", maintenant + jour) { put(Events.STATUS, Events.STATUS_CANCELED) }
        evenement(3, "Lyon supprimé", maintenant + jour) { put(Events.DELETED, 1) }
        assertEquals(0, chercher("lyon").trouves.nombre)
    }

    @Test fun `une serie se montre une fois, a son prochain passage`() {
        serie(1, "Point d'équipe", (-20L..20L).map { maintenant + it * 7 * jour + jour })
        val o = chercher("equipe").trouves.aVenir.single().lignes.single().occurrence
        assertEquals(maintenant + jour, o.debut)
        assertEquals(maintenant + jour + heure, o.fin)
        assertEquals(setOf(1L), chercher("equipe").trouves.repetes)
    }

    @Test fun `une serie dont le prochain passage est loin est trouvee aussi`() {
        serie(1, "Anniversaire de Léa", listOf(maintenant - 65 * jour, maintenant + 300 * jour))
        serie(2, "Anniversaire du 29 février", listOf(maintenant - 400 * jour, maintenant + 1061 * jour))
        serie(3, "Anniversaire de mariage", listOf(maintenant + 2500 * jour))
        assertEquals(listOf("Anniversaire de Léa", "Anniversaire du 29 février", "Anniversaire de mariage"), chercher("anniversaire").aVenir())
    }

    @Test fun `une serie finie montre son dernier passage, meme vieux`() {
        serie(1, "Cours de poterie", listOf(maintenant - 3010 * jour, maintenant - 3003 * jour), dernier = maintenant - 3003 * jour + heure)
        serie(2, "Cours de chant", listOf(maintenant - 20 * jour, maintenant - 13 * jour), dernier = maintenant - 13 * jour + heure)
        val e = chercher("cours")
        assertEquals(listOf("Cours de chant", "Cours de poterie"), e.passes())
        assertEquals(maintenant - 3003 * jour, e.trouves.passes.last().lignes.single().occurrence.debut)
    }

    @Test fun `une serie sans fin mais sans suite montre son dernier passage`() {
        serie(1, "Point d'équipe", listOf(maintenant - 14 * jour, maintenant - 7 * jour))
        assertEquals(listOf("Point d'équipe"), chercher("equipe").passes())
    }

    @Test fun `taper une lettre de plus ne relit pas tout le telephone`() {
        serie(1, "Point d'équipe", listOf(maintenant + jour))
        chercher("equi")
        val avant = telephone.lectures
        modele.changer("equip")
        shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(1))
        assertEquals(1, chercher("equipe").trouves.nombre)
        assertEquals(avant, telephone.lectures)
    }

    @Test fun `un agenda qui change est relu`() {
        evenement(1, "Train pour Lyon", maintenant + jour)
        assertEquals(1, chercher("lyon").trouves.nombre)
        evenement(2, "Retour de Lyon", maintenant + 2 * jour)
        app.contentResolver.notifyChange(android.provider.CalendarContract.CONTENT_URI, null)
        attendre { (modele.etat as? EtatRecherche.Pret)?.trouves?.nombre == 2 }
    }

    @Test fun `le champ vide ne montre rien, et fermer oublie ce qui etait cherche`() {
        evenement(1, "Train pour Lyon", maintenant + jour)
        modele.ouvrir()
        assertEquals(EtatRecherche.Vide, modele.etat)
        modele.changer("lyon")
        // Pas encore de réponse : l'app n'affirme pas « Aucun événement trouvé ».
        assertEquals(EtatRecherche.EnCours, modele.etat)
        chercher("lyon")
        modele.changer("  ")
        assertEquals(EtatRecherche.Vide, modele.etat)
        modele.fermer()
        assertFalse(modele.ouvert)
        assertEquals("", modele.saisie)
    }

    @Test fun `un telephone qui ne repond pas est dit, puis reessayer marche`() {
        evenement(1, "Train pour Lyon", maintenant + jour)
        telephone.muet = true
        modele.ouvrir()
        modele.changer("lyon")
        attendre { modele.etat == EtatRecherche.LectureRatee }
        telephone.muet = false
        modele.recharger()
        attendre { modele.etat is EtatRecherche.Pret }
        assertEquals(1, (modele.etat as EtatRecherche.Pret).trouves.nombre)
    }

    @Test fun `un acces retire est dit`() {
        shadowOf(app).denyPermissions(Manifest.permission.READ_CALENDAR)
        modele.ouvrir()
        attendre { modele.etat == EtatRecherche.AccesRefuse }
        assertTrue(modele.ouvert)
    }

    @Test fun `chercher n'ecrit rien dans le telephone`() {
        evenement(1, "Train pour Lyon", maintenant + jour)
        chercher("lyon")
        assertEquals(0, telephone.ecritures)
    }
}

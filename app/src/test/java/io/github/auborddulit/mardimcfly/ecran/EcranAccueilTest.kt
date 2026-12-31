package io.github.auborddulit.mardimcfly.ecran

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import io.github.auborddulit.kit.Accent
import io.github.auborddulit.kit.KitTheme
import io.github.auborddulit.kit.ModeTheme
import io.github.auborddulit.mardimcfly.AgendaAffiche
import io.github.auborddulit.mardimcfly.EtatAccueil
import io.github.auborddulit.mardimcfly.calcul.Occurrence
import io.github.auborddulit.mardimcfly.calcul.aQuelqueChoseAVenir
import io.github.auborddulit.mardimcfly.calcul.joursAgenda
import io.github.auborddulit.mardimcfly.calcul.prochaineLigne
import io.github.auborddulit.mardimcfly.calcul.semaine
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Ce que l'accueil demande quand on veut ajouter un événement : quel jour, et à quelle heure.
 * Rien n'est écrit ici. Données fictives : la semaine du mercredi 17 juin 2026.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "fr-rFR-w412dp-h915dp-mdpi")
class EcranAccueilTest {
    @get:Rule val ecran = createComposeRule()

    private val paris = ZoneId.of("Europe/Paris")
    private val lundi15 = LocalDate.of(2026, 6, 15)
    private val mercredi17 = LocalDate.of(2026, 6, 17)
    private val instant = LocalDateTime.of(mercredi17, LocalTime.of(13, 42))
    private val ajouts = ArrayList<Pair<LocalDate, LocalTime?>>()
    private var annonce by mutableStateOf<String?>(null)
    private var jourDemande by mutableStateOf<LocalDate?>(null)

    private val evenements = listOf(
        Occurrence(
            1, LocalDateTime.of(mercredi17, LocalTime.of(9, 0)).atZone(paris).toInstant().toEpochMilli(),
            LocalDateTime.of(mercredi17, LocalTime.of(9, 30)).atZone(paris).toInstant().toEpochMilli(), false, "Point d'équipe", "", 1,
        ),
        Occurrence(
            2, LocalDateTime.of(2026, 6, 19, 11, 0).atZone(paris).toInstant().toEpochMilli(),
            LocalDateTime.of(2026, 6, 19, 12, 0).atZone(paris).toInstant().toEpochMilli(), false, "Démo client", "Visio", 1,
        ),
    )

    private var demanderLesNotifications by mutableStateOf(false)
    private var demandes = 0
    private var recherches = 0

    private fun montrer(onglet: Onglet, jour: LocalDate = mercredi17) {
        val jours = joursAgenda(evenements, paris, mercredi17, lundi15, LocalDate.of(2026, 6, 30))
        val etat = EtatAccueil.Pret(jours, mercredi17, mapOf(1L to AgendaAffiche("Travail", Accent.GENTIANE)), aQuelqueChoseAVenir(jours, mercredi17))
        ecran.setContent {
            KitTheme(mode = ModeTheme.CLAIR, accent = Accent.TORRENT) {
                EcranAccueil(
                    etat, instant,
                    semaines = mapOf(lundi15 to semaine(evenements, paris, lundi15)), mois = emptyMap(),
                    prochain = jour to prochaineLigne(evenements, paris, jour, LocalDate.of(2026, 6, 30)),
                    onVoirSemaine = {}, onVoirMois = {}, onJourVide = {}, onOngletChoisi = {}, onEvenement = {}, onReglages = {},
                    onOuvrirLesReglages = {}, onRecharger = {}, onVoirPlusTot = {}, onVoirPlusTard = {},
                    ongletDeDepart = onglet, jourDeDepart = jour,
                    onAjouter = { j, h -> ajouts.add(j to h) },
                    annonce = annonce, onAnnonceVue = { annonce = null },
                    jourDemande = jourDemande, onJourDemandeVu = { jourDemande = null },
                    onChercher = { recherches++ },
                    demanderLesNotifications = demanderLesNotifications, onAutoriserLesNotifications = { demandes++ },
                )
            }
        }
    }

    @Test fun `depuis Agenda, Ajouter propose aujourd'hui, sans heure imposee`() {
        montrer(Onglet.AGENDA)
        ecran.onNodeWithText("Ajouter", useUnmergedTree = true).performClick()
        assertEquals(listOf<Pair<LocalDate, LocalTime?>>(mercredi17 to null), ajouts)
        ecran.onAllNodesWithText("Pas encore disponible dans cette version d'essai.").assertCountEquals(0)
    }

    @Test fun `depuis Semaine, Ajouter propose le jour selectionne`() {
        montrer(Onglet.SEMAINE, LocalDate.of(2026, 6, 19))
        ecran.onNodeWithText("Ajouter", useUnmergedTree = true).performClick()
        assertEquals(listOf<Pair<LocalDate, LocalTime?>>(LocalDate.of(2026, 6, 19) to null), ajouts)
    }

    @Test fun `le bouton d'un jour sans evenement propose ce jour-la`() {
        montrer(Onglet.SEMAINE, LocalDate.of(2026, 6, 18))
        ecran.onNodeWithText("Rien de prévu ce jour-là.").assertExists()
        ecran.onNodeWithText("Ajouter un événement").performClick()
        assertEquals(listOf<Pair<LocalDate, LocalTime?>>(LocalDate.of(2026, 6, 18) to null), ajouts)
    }

    @Test fun `un appui long sur la mini-grille propose le jour et l'heure touches, a la demi-heure`() {
        montrer(Onglet.SEMAINE)
        // Le bloc « Démo client » du vendredi sert de repère : la colonne du vendredi, vers 11 h.
        ecran.onRoot().performTouchInput { longClick(Offset(width * 0.63f, 250f)) }
        assertEquals(1, ajouts.size)
        val (jour, heure) = ajouts.single()
        assertEquals(LocalDate.of(2026, 6, 19), jour)
        assertEquals(0, heure!!.minute % 30)
        assertEquals(0, heure.second)
    }

    private fun `la carte des notifications ne bloque rien`(onglet: Onglet) {
        demanderLesNotifications = true
        montrer(onglet)
        ecran.onNodeWithText("Autorise les notifications pour recevoir tes rappels").assertIsDisplayed()
        ecran.onNodeWithText("Sans elles, Mardi McFly ne peut pas te prévenir avant un événement.").assertIsDisplayed()
        ecran.onNodeWithText("Autoriser les notifications").performClick()
        assertEquals(1, demandes)
        // L'app marche comme d'habitude en attendant la réponse.
        ecran.onNodeWithText("Ajouter", useUnmergedTree = true).performClick()
        assertEquals(1, ajouts.size)
        demanderLesNotifications = false
        ecran.onAllNodesWithText("Autoriser les notifications").assertCountEquals(0)
    }

    @Test fun `la carte des notifications, sur Agenda`() = `la carte des notifications ne bloque rien`(Onglet.AGENDA)
    @Test fun `la carte des notifications, sur Semaine`() = `la carte des notifications ne bloque rien`(Onglet.SEMAINE)
    @Test fun `la carte des notifications, sur Mois`() = `la carte des notifications ne bloque rien`(Onglet.MOIS)

    private fun `la loupe ouvre la recherche`(onglet: Onglet) {
        montrer(onglet)
        ecran.onNodeWithContentDescription("Chercher").performClick()
        assertEquals(1, recherches)
        ecran.onAllNodesWithText("Pas encore disponible dans cette version d'essai.").assertCountEquals(0)
    }

    @Test fun `la loupe ouvre la recherche, depuis Agenda`() = `la loupe ouvre la recherche`(Onglet.AGENDA)
    @Test fun `la loupe ouvre la recherche, depuis Semaine`() = `la loupe ouvre la recherche`(Onglet.SEMAINE)
    @Test fun `la loupe ouvre la recherche, depuis Mois`() = `la loupe ouvre la recherche`(Onglet.MOIS)

    @Test fun `ce que l'app vient de faire est dit par un bandeau, une seule fois`() {
        montrer(Onglet.AGENDA)
        annonce = "Événement enregistré."
        ecran.onNodeWithText("Événement enregistré.").assertExists()
        assertEquals(null, annonce)
    }

    @Test fun `apres une creation, la semaine montre le jour du nouvel evenement`() {
        montrer(Onglet.SEMAINE)
        // Chaque ligne d'événement est décrite en entier : son titre se cherche dans l'arbre détaillé.
        ecran.onNodeWithText("Point d'équipe", useUnmergedTree = true).assertExists()
        jourDemande = LocalDate.of(2026, 6, 19)
        ecran.onNodeWithText("Démo client", useUnmergedTree = true).assertExists()
        ecran.onAllNodesWithText("Point d'équipe", useUnmergedTree = true).assertCountEquals(0)
        assertEquals(null, jourDemande)
    }
}

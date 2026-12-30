package io.github.auborddulit.mardimcfly.ecran

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import io.github.auborddulit.kit.Accent
import io.github.auborddulit.kit.KitTheme
import io.github.auborddulit.kit.ModeTheme
import io.github.auborddulit.mardimcfly.AgendaAffiche
import io.github.auborddulit.mardimcfly.DetailEvenement
import io.github.auborddulit.mardimcfly.EtatDetail
import io.github.auborddulit.mardimcfly.calcul.Frequence
import io.github.auborddulit.mardimcfly.calcul.JourDeRepetition
import io.github.auborddulit.mardimcfly.calcul.Occurrence
import io.github.auborddulit.mardimcfly.calcul.Repetition
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Ce que l'écran « Événement » laisse faire, vérifié en touchant le vrai écran sans téléphone.
 * Données fictives : la revue de sprint du mercredi 17 juin 2026, vue à 9 h 40.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "fr-rFR-w412dp-h915dp-mdpi")
class EcranDetailTest {
    @get:Rule val ecran = createComposeRule()

    private val paris = ZoneId.of("Europe/Paris")
    private val mercredi17 = LocalDate.of(2026, 6, 17)
    private val lieuxOuverts = ArrayList<String>()
    private val liensOuverts = ArrayList<String>()
    private var retours = 0

    private fun revueDeSprint(lectureSeule: Boolean = false) = EtatDetail.Pret(
        DetailEvenement(
            occurrence = Occurrence(
                idEvenement = 1,
                debut = LocalDateTime.of(mercredi17, LocalTime.of(10, 0)).atZone(paris).toInstant().toEpochMilli(),
                fin = LocalDateTime.of(mercredi17, LocalTime.of(11, 30)).atZone(paris).toInstant().toEpochMilli(),
                journee = false, titre = "Revue de sprint", lieu = "Visio exemple.fr/sprint-12", idAgenda = 2,
            ),
            note = "Bilan du sprint 12 : démo des tickets terminés, points bloquants, préparation du sprint 13.",
            repetition = Repetition.Simple(Frequence.SEMAINE, intervalle = 2, jours = listOf(JourDeRepetition(DayOfWeek.WEDNESDAY))),
            agenda = AgendaAffiche("Projet", Accent.VERT), compte = "camille@nuage.exemple.fr", lectureSeule = lectureSeule,
            rappels = listOf(10, 60), invites = listOf("Thomas", "Camille", "Inès", "Marc"),
        ),
    )

    private val demandes = ArrayList<String>()
    private val partages = ArrayList<String>()
    private var annonce by mutableStateOf<String?>(null)

    /** Un événement simple, sans répétition ni invités : le déjeuner de la maquette 07. */
    private fun dejeuner(modifiable: Boolean = true, local: Boolean = false, titre: String = "Déjeuner avec Inès") = EtatDetail.Pret(
        DetailEvenement(
            occurrence = Occurrence(
                idEvenement = 7,
                debut = LocalDateTime.of(2026, 6, 19, 12, 30).atZone(paris).toInstant().toEpochMilli(),
                fin = LocalDateTime.of(2026, 6, 19, 13, 30).atZone(paris).toInstant().toEpochMilli(),
                journee = false, titre = titre, lieu = "Le Bouchon", idAgenda = 3,
            ),
            note = "Réserver pour deux.", repetition = null, agenda = AgendaAffiche("Perso", Accent.CUIVRE),
            compte = "Nextcloud · camille", lectureSeule = false, rappels = listOf(30), invites = emptyList(),
            modifiable = modifiable, local = local,
        ),
    )

    private fun montrer(etat: EtatDetail, uneAppRepond: Boolean = true) {
        ecran.setContent {
            KitTheme(mode = ModeTheme.CLAIR, accent = Accent.SARCELLE) {
                EcranDetail(
                    etat, LocalDateTime.of(mercredi17, LocalTime.of(9, 40)), onRetour = { retours++ },
                    onOuvrirLeLieu = { lieuxOuverts.add(it); uneAppRepond },
                    onOuvrirLeLien = { liensOuverts.add(it); uneAppRepond },
                    onModifier = { demandes.add("modifier") },
                    onPartager = { partages.add(it); uneAppRepond },
                    onDupliquer = { demandes.add("dupliquer") },
                    onSupprimer = { demandes.add("supprimer") },
                    annonce = annonce, onAnnonceVue = { annonce = null },
                    zone = paris,
                )
            }
        }
    }

    // ----- Modifier, partager, dupliquer, supprimer (morceau 6)

    @Test fun `le crayon d'un evenement simple ouvre le formulaire`() {
        montrer(dejeuner())
        ecran.onNodeWithContentDescription("Modifier").performClick()
        assertEquals(listOf("modifier"), demandes)
        ecran.onAllNodesWithText("Pas encore disponible dans cette version d'essai.").assertCountEquals(0)
    }

    @Test fun `un evenement organise par quelqu'un d'autre n'a pas de crayon, mais garde Supprimer`() {
        montrer(dejeuner(modifiable = false))
        ecran.onAllNodesWithContentDescription("Modifier").assertCountEquals(0)
        ecran.onNodeWithContentDescription("Plus d'options").performClick()
        ecran.onNodeWithText("Supprimer").assertExists()
    }

    @OptIn(ExperimentalRoborazziApi::class)
    @Test fun `44 rien n'est supprime sans une question, qui dit ce qui sera efface`() {
        montrer(dejeuner())
        ecran.onNodeWithContentDescription("Plus d'options").performClick()
        ecran.onNodeWithText("Supprimer").performClick()
        // La question est posée, rien n'est encore supprimé.
        ecran.onNodeWithText("Supprimer cet événement ?").assertExists()
        ecran.onNodeWithText("« Déjeuner avec Inès » sera effacé de l'agenda Perso, sur ce téléphone et partout où cet agenda est synchronisé.").assertExists()
        assertEquals(emptyList<String>(), demandes)
        captureScreenRoboImage("build/captures/44-supprimer-clair.png")
        // « Annuler » ne supprime rien.
        ecran.onNodeWithText("Annuler").performClick()
        ecran.onAllNodesWithText("Supprimer cet événement ?").assertCountEquals(0)
        assertEquals(emptyList<String>(), demandes)
        // Il faut redemander, puis confirmer.
        ecran.onNodeWithContentDescription("Plus d'options").performClick()
        ecran.onNodeWithText("Supprimer").performClick()
        ecran.onNodeWithText("Supprimer").performClick()
        assertEquals(listOf("supprimer"), demandes)
        ecran.onAllNodesWithText("Supprimer cet événement ?").assertCountEquals(0)
    }

    @Test fun `pour un agenda du telephone seul, la question ne parle pas de synchronisation`() {
        montrer(dejeuner(local = true))
        ecran.onNodeWithContentDescription("Plus d'options").performClick()
        ecran.onNodeWithText("Supprimer").performClick()
        ecran.onNodeWithText("« Déjeuner avec Inès » sera effacé de l'agenda Perso.").assertExists()
    }

    @Test fun `Partager passe un texte a une autre app, Dupliquer ouvre une copie`() {
        montrer(dejeuner())
        ecran.onNodeWithContentDescription("Plus d'options").performClick()
        ecran.onNodeWithText("Partager").performClick()
        assertEquals(listOf("Déjeuner avec Inès\nVendredi 19 juin · 12:30\u00A0–\u00A013:30\nLe Bouchon"), partages)
        ecran.onNodeWithContentDescription("Plus d'options").performClick()
        ecran.onNodeWithText("Dupliquer").performClick()
        assertEquals(listOf("dupliquer"), demandes)
    }

    @Test fun `sans app pour partager, un bandeau le dit`() {
        montrer(dejeuner(), uneAppRepond = false)
        ecran.onNodeWithContentDescription("Plus d'options").performClick()
        ecran.onNodeWithText("Partager").performClick()
        ecran.onNodeWithText("Aucune app pour partager cet événement.").assertExists()
    }

    @Test fun `pour un evenement repete, Supprimer repond encore par le bandeau, sans question`() {
        montrer(revueDeSprint())
        ecran.onNodeWithContentDescription("Plus d'options").performClick()
        ecran.onNodeWithText("Supprimer").performClick()
        ecran.onNodeWithText("Pas encore disponible dans cette version d'essai.").assertExists()
        ecran.onAllNodesWithText("Supprimer cet événement ?").assertCountEquals(0)
        assertEquals(emptyList<String>(), demandes)
    }

    @Test fun `ce que l'app vient de faire est dit par un bandeau`() {
        montrer(dejeuner())
        ecran.onAllNodesWithText("Événement enregistré.").assertCountEquals(0)
        annonce = "Événement enregistré."
        ecran.onNodeWithText("Événement enregistré.").assertExists()
        assertEquals(null, annonce)
    }

    @Test fun `le rappel d'une Journee s'ecrit en jour et en heure`() {
        val d = dejeuner().detail
        montrer(EtatDetail.Pret(d.copy(occurrence = d.occurrence.copy(journee = true, debut = 1_781_654_400_000, fin = 1_781_740_800_000), rappels = listOf(-540, 360))))
        ecran.onNodeWithText("Le jour même à 9:00").assertExists()
        ecran.onNodeWithText("La veille à 18:00").assertExists()
    }

    @Test fun `l'ecran dit tout ce que l'evenement contient`() {
        montrer(revueDeSprint())
        for (texte in listOf(
            "Revue de sprint", "Mercredi 17 juin · 10:00\u00A0–\u00A011:30", "Aujourd'hui · dans 20\u00A0min", "1\u00A0h\u00A030",
            "Visio", "exemple.fr/sprint-12", "Projet", "camille@nuage.exemple.fr", "Toutes les 2\u00A0semaines, le mercredi",
            "10\u00A0min avant", "1\u00A0h avant", "4 invités", "Thomas, Camille, Inès, Marc",
        )) {
            ecran.onNodeWithText(texte).assertExists()
        }
        // Chaque icône de la carte est nommée pour le lecteur d'écran.
        for (nom in listOf("Lieu", "Agenda", "Répétition", "Rappels", "Invités", "Note")) {
            ecran.onNodeWithContentDescription(nom).assertExists()
        }
    }

    @OptIn(ExperimentalRoborazziApi::class)
    @Test fun `le menu propose Partager, Dupliquer, puis Supprimer, comme sur la maquette 28`() {
        montrer(revueDeSprint())
        ecran.onNodeWithContentDescription("Modifier").assertExists()
        ecran.onAllNodesWithText("Supprimer").assertCountEquals(0)
        ecran.onNodeWithContentDescription("Plus d'options").performClick()
        ecran.onNodeWithText("Partager").assertExists()
        ecran.onNodeWithText("Dupliquer").assertExists()
        ecran.onNodeWithText("Supprimer").assertExists()
        captureScreenRoboImage("build/captures/28-detail-menu-clair.png")
    }

    @Test fun `un agenda en lecture seule n'a ni crayon ni Supprimer`() {
        montrer(revueDeSprint(lectureSeule = true))
        ecran.onNodeWithText("camille@nuage.exemple.fr · lecture seule").assertExists()
        ecran.onAllNodesWithContentDescription("Modifier").assertCountEquals(0)
        ecran.onNodeWithContentDescription("Plus d'options").performClick()
        ecran.onNodeWithText("Partager").assertExists()
        ecran.onNodeWithText("Dupliquer").assertExists()
        ecran.onAllNodesWithText("Supprimer").assertCountEquals(0)
    }

    @Test fun `pour un evenement repete, le crayon repond encore par le bandeau, rien n'est modifie`() {
        montrer(revueDeSprint())
        ecran.onNodeWithContentDescription("Modifier").performClick()
        ecran.onNodeWithText("Pas encore disponible dans cette version d'essai.").assertExists()
        assertEquals(emptyList<String>(), demandes)
    }

    @Test fun `toucher le lieu le passe a l'app de cartes, toucher l'adresse au navigateur`() {
        montrer(revueDeSprint())
        ecran.onNodeWithText("Visio").performClick()
        assertEquals(listOf("Visio"), lieuxOuverts)
        ecran.onNodeWithText("exemple.fr/sprint-12").performClick()
        assertEquals(listOf("https://exemple.fr/sprint-12"), liensOuverts)
        ecran.onAllNodesWithText("Aucune app de cartes sur ce téléphone.").assertCountEquals(0)
        ecran.onAllNodesWithText("Aucune app pour ouvrir ce lien.").assertCountEquals(0)
    }

    @Test fun `sans app de cartes, un bandeau le dit`() {
        montrer(revueDeSprint(), uneAppRepond = false)
        ecran.onNodeWithText("Visio").performClick()
        ecran.onNodeWithText("Aucune app de cartes sur ce téléphone.").assertExists()
    }

    @Test fun `sans app pour ouvrir un lien, un bandeau le dit`() {
        montrer(revueDeSprint(), uneAppRepond = false)
        ecran.onNodeWithText("exemple.fr/sprint-12").performClick()
        ecran.onNodeWithText("Aucune app pour ouvrir ce lien.").assertExists()
    }

    @Test fun `la fleche de retour referme l'ecran`() {
        montrer(revueDeSprint())
        ecran.onNodeWithContentDescription("Retour").performClick()
        assertEquals(1, retours)
    }

    @Test fun `un evenement disparu le dit et propose Retour, sans crayon ni menu`() {
        montrer(EtatDetail.Introuvable)
        ecran.onNodeWithText("Cet événement n'existe plus").assertExists()
        ecran.onAllNodesWithContentDescription("Modifier").assertCountEquals(0)
        ecran.onAllNodesWithContentDescription("Plus d'options").assertCountEquals(0)
        ecran.onNodeWithText("Retour").performClick()
        assertEquals(1, retours)
    }
}

package io.github.auborddulit.mardimcfly.ecran

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import io.github.auborddulit.kit.Accent
import io.github.auborddulit.kit.KitTheme
import io.github.auborddulit.kit.ModeTheme
import io.github.auborddulit.mardimcfly.AgendaAffiche
import io.github.auborddulit.mardimcfly.EtatRecherche
import io.github.auborddulit.mardimcfly.calcul.Fiche
import io.github.auborddulit.mardimcfly.calcul.LigneAgenda
import io.github.auborddulit.mardimcfly.calcul.Occurrence
import io.github.auborddulit.mardimcfly.calcul.motsCherches
import io.github.auborddulit.mardimcfly.calcul.ranger
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** L'écran « Chercher », touché comme par un doigt. Données fictives : on est le mercredi 17 juin 2026. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "fr-rFR-w412dp-h915dp-mdpi")
class EcranChercherTest {
    @get:Rule val ecran = createComposeRule()

    private val paris = ZoneId.of("Europe/Paris")
    private fun instant(texte: String) = LocalDateTime.parse(texte).atZone(paris).toInstant().toEpochMilli()
    private var saisie by mutableStateOf("")
    private var etat by mutableStateOf<EtatRecherche>(EtatRecherche.Vide)
    private var annonce by mutableStateOf<String?>(null)
    private val ouverts = ArrayList<LigneAgenda>()
    private var retours = 0
    private var relectures = 0
    private var reglages = 0

    private fun montrer() = ecran.setContent {
        KitTheme(mode = ModeTheme.CLAIR, accent = Accent.SARCELLE) {
            EcranChercher(
                saisie, etat, LocalDate.of(2026, 6, 17), onSaisie = { saisie = it }, onEvenement = { ouverts.add(it) },
                onOuvrirLesReglages = { reglages++ }, onRecharger = { relectures++ }, onRetour = { retours++ },
                annonce = annonce, onAnnonceVue = { annonce = null },
            )
        }
    }

    private fun trouves(vararg fiches: Fiche) = EtatRecherche.Pret(
        ranger(
            fiches.toList(), motsCherches("lyon"), fiches.filter { it.repete }.associate { it.premier.idEvenement to listOf(it.premier) },
            instant("2026-06-17T13:42"), paris,
        ),
        mapOf(1L to AgendaAffiche("Perso", Accent.CUIVRE)),
    )

    private fun evenement(id: Long, titre: String, jour: String, lieu: String = "") =
        Occurrence(id, instant("${jour}T08:00"), instant("${jour}T10:00"), false, titre, lieu, 1)

    @Test fun `a l'ouverture, le champ attend, avec la phrase du milieu`() {
        montrer()
        ecran.onNodeWithContentDescription("Titre ou lieu").assertIsFocused()
        ecran.onNodeWithText("Que cherches-tu\u00A0?").assertExists()
        ecran.onAllNodesWithContentDescription("Effacer").assertCountEquals(0)
    }

    @Test fun `ecrire, effacer, et chercher range le clavier`() {
        montrer()
        ecran.onNodeWithContentDescription("Titre ou lieu").performTextInput("lyon")
        assertEquals("lyon", saisie)
        ecran.onNodeWithContentDescription("Titre ou lieu").performImeAction()
        ecran.onNodeWithContentDescription("Titre ou lieu").assertIsNotFocused()
        ecran.onNodeWithContentDescription("Effacer").assertHeightIsAtLeast(48.dp).performClick()
        assertEquals("", saisie)
        ecran.onNodeWithContentDescription("Titre ou lieu").assertIsFocused()
    }

    @Test fun `les resultats sont ranges, et un appui ouvre le bon`() {
        saisie = "lyon"
        etat = trouves(
            Fiche(evenement(1, "Train Paris → Lyon", "2026-06-18", "Gare de Lyon"), false),
            Fiche(evenement(2, "Marché de Lyon", "2027-01-16"), true),
            Fiche(evenement(3, "Point client Lyon", "2025-10-14"), false),
        )
        montrer()
        for (texte in listOf(
            "3 événements, cherchés dans les titres et les lieux.", "À venir", "Jeudi 18 juin", "Samedi 16 janvier 2027", "Passés", "Mardi 14 octobre 2025",
        )) ecran.onNodeWithText(texte).assertExists()
        ecran.onNodeWithContentDescription("Marché de Lyon, 2\u00A0h · se répète, Perso", substring = true).assertExists()
        ecran.onNodeWithContentDescription("Train Paris → Lyon", substring = true).performClick()
        assertEquals(listOf(1L), ouverts.map { it.occurrence.idEvenement })
    }

    @Test fun `un seul resultat s'ecrit au singulier`() {
        etat = trouves(Fiche(evenement(1, "Lyon", "2026-06-18"), false))
        montrer()
        ecran.onNodeWithText("1 événement, cherché dans les titres et les lieux.").assertExists()
        ecran.onNodeWithText("Passés").assertDoesNotExist()
    }

    @Test fun `rien trouve`() {
        etat = trouves()
        montrer()
        ecran.onNodeWithText("Aucun événement trouvé.").assertExists()
    }

    @Test fun `tant que la reponse n'est pas la, l'ecran n'affirme rien`() {
        etat = EtatRecherche.EnCours
        montrer()
        ecran.onNodeWithText("Aucun événement trouvé.").assertDoesNotExist()
    }

    @Test fun `le telephone ne repond pas, ou l'acces est retire`() {
        etat = EtatRecherche.LectureRatee
        montrer()
        ecran.onNodeWithText("Réessayer").performClick()
        assertEquals(1, relectures)
        etat = EtatRecherche.AccesRefuse
        ecran.onNodeWithText("Ouvrir les réglages").performClick()
        assertEquals(1, reglages)
    }

    @Test fun `la fleche ferme, et un evenement supprime est dit par un bandeau`() {
        montrer()
        annonce = "Événement supprimé."
        ecran.onNodeWithText("Événement supprimé.").assertExists()
        assertEquals(null, annonce)
        ecran.onNodeWithContentDescription("Retour").performClick()
        assertEquals(1, retours)
    }
}

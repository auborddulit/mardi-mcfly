package io.github.auborddulit.mardimcfly.ecran

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertTouchWidthIsEqualTo
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import io.github.auborddulit.kit.Accent
import io.github.auborddulit.kit.KitTheme
import io.github.auborddulit.kit.ModeTheme
import io.github.auborddulit.mardimcfly.AgendaAffiche
import io.github.auborddulit.mardimcfly.AgendaRegle
import io.github.auborddulit.mardimcfly.CompteRegle
import io.github.auborddulit.mardimcfly.FormulaireOuvert
import io.github.auborddulit.mardimcfly.calcul.Saisie
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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

/**
 * Le formulaire d'un événement et ses boîtes (maquettes 07 et 35 à 43). Chaque essai touche le vrai
 * écran sans téléphone, puis le dessine en image dans app/build/captures/ pour le comparer aux
 * maquettes. Rien n'est écrit dans un agenda ici : l'essai regarde ce que l'écran demande. Données fictives.
 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "fr-rFR-w412dp-h915dp-mdpi")
class EcranFormulaireTest {
    @get:Rule val ecran = createComposeRule()

    private val vendredi19 = LocalDate.of(2026, 6, 19)
    private val maintenant = LocalDateTime.of(2026, 6, 17, 10, 0)

    /** Les agendas de la maquette 40 : ceux qui sont affichés et où l'on peut écrire. */
    private val agendas = listOf(
        CompteRegle(
            "Nextcloud · camille",
            listOf(
                AgendaRegle(1, "Travail", Accent.BLEU, 0x039BE5, affiche = true, lectureSeule = false),
                AgendaRegle(2, "Projet", Accent.VERT, 0x0B8043, affiche = true, lectureSeule = false),
                AgendaRegle(3, "Perso", Accent.CUIVRE, 0xF4511E, affiche = true, lectureSeule = false),
            ),
        ),
        CompteRegle("", listOf(AgendaRegle(6, "Sport", Accent.PRUNE, 0x8E24AA, affiche = true, lectureSeule = false))),
    )

    /** Le déjeuner de la maquette 07. */
    private val dejeuner = Saisie(
        titre = "Déjeuner avec Inès", journee = false,
        debut = LocalDateTime.of(vendredi19, LocalTime.of(12, 30)), fin = LocalDateTime.of(vendredi19, LocalTime.of(13, 30)),
        lieu = "Le Bouchon", note = "", idAgenda = 3,
    )

    private fun nouveau(saisie: Saisie = dejeuner, depart: Saisie = saisie) = FormulaireOuvert(null, saisie, depart, agendas)

    private fun modification(saisie: Saisie = dejeuner.copy(rappels = listOf(30, 1440), note = "Réserver pour deux.")) =
        FormulaireOuvert(7, saisie, saisie, emptyList(), agendaFixe = AgendaAffiche("Perso", Accent.CUIVRE))

    private var formulaire by mutableStateOf(nouveau())
    private var annonce by mutableStateOf<String?>(null)
    private var enregistrements = 0
    private var sorties = 0
    private val saisie get() = formulaire.saisie

    private fun montrer(depart: FormulaireOuvert = nouveau(), boite: BoiteDuFormulaire? = null, debutDeSemaine: DayOfWeek = DayOfWeek.MONDAY) {
        formulaire = depart
        ecran.setContent {
            KitTheme(mode = ModeTheme.CLAIR, accent = Accent.SARCELLE) {
                EcranFormulaire(
                    formulaire, maintenant, couleursDesAgendas = false, debutDeSemaine = debutDeSemaine,
                    onChange = { formulaire = formulaire.copy(saisie = it) },
                    onEnregistrer = { enregistrements++ }, onQuitter = { sorties++ },
                    annonce = annonce, onAnnonceVue = { annonce = null }, boiteAuDepart = boite,
                )
            }
        }
    }

    private fun capturer(nom: String) {
        ecran.waitForIdle()
        captureScreenRoboImage("build/captures/$nom.png")
    }

    // ----- L'écran

    @Test fun `07 un nouvel evenement, comme sur la maquette`() {
        montrer()
        for (texte in listOf("Nouvel événement", "Déjeuner avec Inès", "Toute la journée", "Le Bouchon", "Ajoute une note", "Enregistrer")) {
            ecran.onNodeWithText(texte).assertExists()
        }
        // Chaque champ à choisir et chaque ligne de la carte se lit en entier : son nom, puis sa valeur.
        for (dit in listOf(
            "Début, ven. 19 juin", "Heure, 12:30", "Fin, ven. 19 juin", "Heure, 13:30",
            "Agenda, Perso", "Rappel, 30\u00A0min avant", "Répétition, Jamais",
        )) {
            ecran.onNodeWithContentDescription(dit).assertExists()
        }
        capturer("07-nouvel-evenement-clair")
        ecran.onNodeWithText("Enregistrer").performClick()
        assertEquals(1, enregistrements)
    }

    @Test fun `le titre, le lieu et la note se saisissent au clavier`() {
        montrer(nouveau(dejeuner.copy(titre = "", lieu = "")))
        ecran.onNodeWithText("Ajoute un titre").assertExists()
        ecran.onNodeWithText("Ajoute un lieu").assertExists()
        val champs = ecran.onAllNodes(hasSetTextAction())
        champs.assertCountEquals(3)
        champs[0].performTextReplacement("Dentiste")
        champs[1].performTextReplacement("Dr Morel")
        champs[2].performTextReplacement("Apporter la carte.")
        assertEquals("Dentiste", saisie.titre)
        assertEquals("Dr Morel", saisie.lieu)
        assertEquals("Apporter la carte.", saisie.note)
        assertTrue(formulaire.change)
    }

    @Test fun `36 Toute la journee cache les heures et propose un rappel a heure fixe`() {
        montrer()
        ecran.onNode(isToggleable()).assertIsOff().performClick()
        assertTrue(saisie.journee)
        ecran.onNode(isToggleable()).assertIsOn()
        ecran.onAllNodesWithText("Heure").assertCountEquals(0)
        ecran.onNodeWithContentDescription("Début, ven. 19 juin").assertExists()
        ecran.onNodeWithContentDescription("Rappel, Le jour même à 9:00").assertExists()
        capturer("36-nouvel-evenement-journee-clair")
        // Revenir à des heures retrouve celles d'avant, et le rappel d'avant.
        ecran.onNode(isToggleable()).performClick()
        ecran.onNodeWithContentDescription("Heure, 12:30").assertExists()
        ecran.onNodeWithContentDescription("Rappel, 30\u00A0min avant").assertExists()
    }

    @Test fun `37 une fin avant le debut se dit, et Enregistrer ne repond plus`() {
        montrer(nouveau(dejeuner.copy(fin = LocalDateTime.of(vendredi19, LocalTime.of(11, 0)))))
        ecran.onNodeWithText("La fin est avant le début.").assertExists()
        capturer("37-nouvel-evenement-fin-avant-debut-clair")
        ecran.onNodeWithText("Enregistrer").performClick()
        assertEquals(0, enregistrements)
    }

    @Test fun `pendant l'ecriture, Enregistrer ne se touche pas deux fois`() {
        montrer(nouveau().copy(enCours = true))
        ecran.onNodeWithText("Enregistrer").performClick()
        assertEquals(0, enregistrements)
    }

    @Test fun `35 modifier, le meme ecran deja rempli, sans choix d'agenda`() {
        montrer(modification())
        ecran.onNodeWithText("Modifier l'événement").assertExists()
        ecran.onNodeWithText("Réserver pour deux.").assertExists()
        ecran.onNodeWithContentDescription("Rappel, 30\u00A0min · 1\u00A0jour avant").assertExists()
        capturer("35-modifier-evenement-clair")
        ecran.onNodeWithContentDescription("Agenda, Perso").performClick()
        ecran.onNodeWithText("Un événement ne change pas d'agenda. Pour le mettre ailleurs, duplique-le.").assertExists()
        ecran.onAllNodesWithText("Les agendas cachés ou en lecture seule ne sont pas proposés.").assertCountEquals(0)
        assertEquals(3L, saisie.idAgenda)
    }

    @Test fun `la ligne Repetition ouvre le choix de la repetition`() {
        montrer()
        ecran.onNodeWithContentDescription("Répétition, Jamais").performClick()
        ecran.onNodeWithText("Personnaliser…").assertExists()
        ecran.onAllNodesWithText("Pas encore disponible dans cette version d'essai.").assertCountEquals(0)
    }

    @Test fun `un echec d'ecriture est dit par un bandeau, la saisie reste`() {
        montrer()
        annonce = "L'événement n'a pas pu être enregistré. Vérifie que l'app a accès aux agendas, puis réessaie."
        ecran.onNodeWithText("L'événement n'a pas pu être enregistré. Vérifie que l'app a accès aux agendas, puis réessaie.").assertExists()
        ecran.onNodeWithText("Déjeuner avec Inès").assertExists()
        assertEquals(null, annonce)
    }

    // ----- Les boîtes

    @Test fun `38 choisir une date, rien ne change avant Choisir`() {
        montrer()
        ecran.onNodeWithContentDescription("Début, ven. 19 juin").performClick()
        ecran.onNodeWithText("Juin 2026").assertExists()
        ecran.onNodeWithContentDescription("vendredi 19 juin").assertIsSelected()
        capturer("38-choisir-une-date-clair")
        ecran.onNodeWithContentDescription("mercredi 24 juin").performClick()
        ecran.onNodeWithText("mer. 24 juin").assertExists()
        assertEquals(vendredi19, saisie.debut.toLocalDate())
        ecran.onNodeWithText("Choisir").performClick()
        // La fin suit le début : l'événement dure toujours une heure.
        assertEquals(LocalDateTime.of(2026, 6, 24, 12, 30), saisie.debut)
        assertEquals(LocalDateTime.of(2026, 6, 24, 13, 30), saisie.fin)
        ecran.onAllNodesWithText("Choisir").assertCountEquals(0)
    }

    @Test fun `chaque jour de la boite de date fait au moins 48 dp a toucher`() {
        montrer(boite = BoiteDuFormulaire.DATE_DE_DEBUT)
        for (jour in listOf("lundi 1 juin", "vendredi 19 juin", "mardi 30 juin")) {
            ecran.onNodeWithContentDescription(jour).assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        }
        // Les flèches sont dessinées plus petites, mais répondent au doigt sur 48 dp.
        ecran.onNodeWithContentDescription("Mois suivant").assertTouchWidthIsEqualTo(48.dp).assertTouchHeightIsEqualTo(48.dp)
        ecran.onNodeWithContentDescription("Mois précédent").assertTouchWidthIsEqualTo(48.dp).assertTouchHeightIsEqualTo(48.dp)
    }

    @Test fun `Annuler referme la date sans rien changer, et les fleches changent de mois`() {
        montrer()
        ecran.onNodeWithContentDescription("Fin, ven. 19 juin").performClick()
        ecran.onNodeWithContentDescription("Mois suivant").performClick()
        ecran.onNodeWithText("Juillet 2026").assertExists()
        ecran.onNodeWithContentDescription("vendredi 3 juillet").performClick()
        ecran.onNodeWithContentDescription("Mois précédent").performClick()
        ecran.onNodeWithContentDescription("Mois précédent").performClick()
        ecran.onNodeWithText("Mai 2026").assertExists()
        ecran.onNodeWithText("Annuler").performClick()
        assertEquals(dejeuner, saisie)
    }

    @Test fun `une date de fin plus tard fait un evenement de plusieurs jours`() {
        montrer()
        ecran.onNodeWithContentDescription("Fin, ven. 19 juin").performClick()
        ecran.onNodeWithContentDescription("dimanche 21 juin").performClick()
        ecran.onNodeWithText("Choisir").performClick()
        assertEquals(LocalDateTime.of(2026, 6, 19, 12, 30), saisie.debut)
        assertEquals(LocalDateTime.of(2026, 6, 21, 13, 30), saisie.fin)
        ecran.onNodeWithContentDescription("Fin, dim. 21 juin").assertExists()
    }

    @Test fun `le mois de la date commence le dimanche si c'est le reglage`() {
        montrer(boite = BoiteDuFormulaire.DATE_DE_DEBUT, debutDeSemaine = DayOfWeek.SUNDAY)
        ecran.onNodeWithContentDescription("vendredi 19 juin").assertIsSelected()
        capturer("38-choisir-une-date-dimanche-clair")
    }

    @Test fun `39 choisir une heure`() {
        montrer()
        ecran.onNodeWithContentDescription("Heure, 12:30").performClick()
        ecran.onNodeWithText("Heure de début").assertExists()
        capturer("39-choisir-une-heure-clair")
        ecran.onNodeWithText("Choisir").performClick()
        assertEquals(dejeuner, saisie)
        ecran.onNodeWithContentDescription("Heure, 13:30").performClick()
        ecran.onNodeWithText("Heure de fin").assertExists()
        ecran.onNodeWithText("Annuler").performClick()
        assertEquals(dejeuner, saisie)
    }

    @Test fun `40 choisir l'agenda, parmi ceux ou l'on peut ecrire`() {
        montrer()
        ecran.onNodeWithContentDescription("Agenda, Perso").performClick()
        for (texte in listOf("Nextcloud · camille", "Travail", "Projet", "Sur le téléphone", "Sport", "Les agendas cachés ou en lecture seule ne sont pas proposés.")) {
            ecran.onNodeWithText(texte).assertExists()
        }
        ecran.onNode(hasText("Perso") and isSelectable()).assertIsSelected()
        capturer("40-choisir-l-agenda-clair")
        ecran.onNodeWithText("Travail").performClick()
        assertEquals(1L, saisie.idAgenda)
        ecran.onNodeWithContentDescription("Agenda, Travail").assertExists()
        ecran.onAllNodesWithText("Sport").assertCountEquals(0)
    }

    @Test fun `41 choisir les rappels, plusieurs ou aucun`() {
        montrer()
        ecran.onNodeWithContentDescription("Rappel, 30\u00A0min avant").performClick()
        for (texte in listOf("Rappels", "À l'heure", "10\u00A0min avant", "30\u00A0min avant", "1\u00A0h avant", "1\u00A0jour avant", "Autre…")) {
            ecran.onNodeWithText(texte).assertExists()
        }
        ecran.onNode(hasText("30\u00A0min avant") and isToggleable()).assertIsOn()
        ecran.onNode(hasText("1\u00A0jour avant") and isToggleable()).assertIsOff().performClick()
        capturer("41-choisir-les-rappels-clair")
        // Rien n'est changé avant « Choisir ».
        assertEquals(listOf(30), saisie.rappelsChoisis)
        ecran.onNodeWithText("Choisir").performClick()
        assertEquals(listOf(30, 1440), saisie.rappelsChoisis)
        ecran.onNodeWithContentDescription("Rappel, 30\u00A0min · 1\u00A0jour avant").performClick()
        // Tout décocher : aucun rappel.
        ecran.onNode(hasText("30\u00A0min avant") and isToggleable()).performClick()
        ecran.onNode(hasText("1\u00A0jour avant") and isToggleable()).performClick()
        ecran.onNodeWithText("Choisir").performClick()
        assertEquals(emptyList<Int>(), saisie.rappelsChoisis)
        ecran.onNodeWithContentDescription("Rappel, Aucun").assertExists()
    }

    @Test fun `Annuler referme les rappels sans rien changer`() {
        montrer()
        ecran.onNodeWithContentDescription("Rappel, 30\u00A0min avant").performClick()
        ecran.onNode(hasText("30\u00A0min avant") and isToggleable()).performClick()
        ecran.onNodeWithText("Annuler").performClick()
        assertEquals(listOf(30), saisie.rappelsChoisis)
    }

    @Test fun `les rappels d'une Journee sont a heure fixe`() {
        montrer(nouveau(dejeuner.copy(journee = true)), boite = BoiteDuFormulaire.RAPPELS)
        for (texte in listOf("Le jour même à 9:00", "La veille à 18:00", "La veille à 9:00", "1 semaine avant à 9:00", "Autre…")) {
            ecran.onNodeWithText(texte).assertExists()
        }
        ecran.onNode(hasText("Le jour même à 9:00") and isToggleable()).assertIsOn()
        capturer("41-choisir-les-rappels-journee-clair")
    }

    @Test fun `42 Autre ajoute un delai saisi, coche, a la liste`() {
        montrer()
        ecran.onNodeWithContentDescription("Rappel, 30\u00A0min avant").performClick()
        ecran.onNodeWithText("Autre…").performClick()
        ecran.onNodeWithText("Autre rappel").assertExists()
        ecran.onNodeWithText("Le rappel sonnera 2\u00A0h avant le début.").assertExists()
        capturer("42-autre-rappel-clair")
        ecran.onNodeWithContentDescription("Délai").performTextReplacement("45")
        ecran.onNodeWithText("Minutes").performClick()
        ecran.onNodeWithText("Le rappel sonnera 45\u00A0min avant le début.").assertExists()
        ecran.onNodeWithText("Ajouter").performClick()
        // Retour à la liste, le nouveau délai coché ; rien n'est encore changé.
        ecran.onNode(hasText("45\u00A0min avant") and isToggleable()).assertIsOn()
        assertEquals(listOf(30), saisie.rappelsChoisis)
        ecran.onNodeWithText("Choisir").performClick()
        assertEquals(listOf(30, 45), saisie.rappelsChoisis)
    }

    @Test fun `sans nombre, Ajouter ne fait rien`() {
        montrer(boite = BoiteDuFormulaire.AUTRE_RAPPEL)
        ecran.onNodeWithContentDescription("Délai").performTextReplacement("")
        ecran.onAllNodesWithText("Le rappel sonnera", substring = true).assertCountEquals(0)
        ecran.onNodeWithText("Ajouter").performClick()
        ecran.onNodeWithText("Autre rappel").assertExists()
        // Les lettres ne passent pas : le champ ne garde que les chiffres.
        ecran.onNodeWithContentDescription("Délai").performTextReplacement("3 jours")
        ecran.onNodeWithText("Jours").performClick()
        ecran.onNodeWithText("Le rappel sonnera 3\u00A0jours avant le début.").assertExists()
    }

    @Test fun `pour une Journee, Autre compte en jours ou en semaines, a 9 heures`() {
        montrer(nouveau(dejeuner.copy(journee = true)), boite = BoiteDuFormulaire.AUTRE_RAPPEL)
        ecran.onAllNodesWithText("Minutes").assertCountEquals(0)
        ecran.onAllNodesWithText("Heures").assertCountEquals(0)
        ecran.onNodeWithText("Rappel : 2 jours avant à 9:00.").assertExists()
        ecran.onNodeWithText("Semaines").performClick()
        ecran.onNodeWithText("Rappel : 2 semaines avant à 9:00.").assertExists()
    }

    // ----- Quitter

    @Test fun `sans rien de saisi, le retour quitte tout de suite`() {
        montrer()
        ecran.onNodeWithContentDescription("Retour").performClick()
        assertEquals(1, sorties)
        ecran.onAllNodesWithText("Quitter sans enregistrer ?").assertCountEquals(0)
    }

    @Test fun `43 apres une saisie, le retour demande avant de tout perdre`() {
        montrer(nouveau(dejeuner, depart = dejeuner.copy(titre = "")))
        ecran.onNodeWithContentDescription("Retour").performClick()
        ecran.onNodeWithText("Quitter sans enregistrer ?").assertExists()
        ecran.onNodeWithText("Ce que tu viens de saisir sera perdu.").assertExists()
        assertEquals(0, sorties)
        capturer("43-quitter-sans-enregistrer-clair")
        // « Annuler » garde le formulaire et la saisie.
        ecran.onNodeWithText("Annuler").performClick()
        assertEquals(0, sorties)
        ecran.onNodeWithText("Déjeuner avec Inès").assertExists()
        ecran.onNodeWithContentDescription("Retour").performClick()
        ecran.onNodeWithText("Quitter").performClick()
        assertEquals(1, sorties)
        assertFalse(enregistrements > 0)
    }

    @Test fun `le bouton Enregistrer reste atteignable avec un texte tres long`() {
        montrer(nouveau(dejeuner.copy(note = "Réserver pour deux. ".repeat(40))))
        ecran.onNodeWithText("Enregistrer").assertExists()
        ecran.onNodeWithContentDescription("Répétition, Jamais").performScrollTo().assertExists()
        ecran.onNodeWithText("Enregistrer").performClick()
        assertEquals(1, enregistrements)
    }
}

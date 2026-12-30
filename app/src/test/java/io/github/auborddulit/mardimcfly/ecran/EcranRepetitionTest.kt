package io.github.auborddulit.mardimcfly.ecran

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
import io.github.auborddulit.mardimcfly.calcul.Frequence
import io.github.auborddulit.mardimcfly.calcul.JourDeRepetition
import io.github.auborddulit.mardimcfly.calcul.Portee
import io.github.auborddulit.mardimcfly.calcul.Repetition
import io.github.auborddulit.mardimcfly.calcul.Saisie
import io.github.auborddulit.mardimcfly.calcul.Serie
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
 * Les répétitions dans le formulaire (maquettes 45 à 48 et 50) : la boîte « Répétition », l'écran
 * « Personnaliser » et la question « Enregistrer pour… ». Chaque essai touche le vrai écran sans
 * téléphone, puis le dessine en image dans app/build/captures/. Rien n'est écrit dans un agenda
 * ici : l'essai regarde ce que l'écran demande. Données fictives.
 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "fr-rFR-w412dp-h915dp-mdpi")
class EcranRepetitionTest {
    @get:Rule val ecran = createComposeRule()

    private val paris = ZoneId.of("Europe/Paris")
    private val mercredi17 = LocalDate.of(2026, 6, 17)
    private val vendredi19 = LocalDate.of(2026, 6, 19)
    private val maintenant = LocalDateTime.of(mercredi17, LocalTime.of(9, 40))

    private val agendas = listOf(
        CompteRegle("Nextcloud · camille", listOf(AgendaRegle(3, "Perso", Accent.CUIVRE, 0xF4511E, affiche = true, lectureSeule = false))),
    )

    /** Le déjeuner de la maquette 45 : un nouvel événement, le vendredi 19 juin. */
    private val dejeuner = Saisie(
        titre = "Déjeuner avec Inès", journee = false,
        debut = LocalDateTime.of(vendredi19, LocalTime.of(12, 30)), fin = LocalDateTime.of(vendredi19, LocalTime.of(13, 30)),
        lieu = "Le Bouchon", note = "", idAgenda = 3,
    )

    private val tousLes15Jours = Repetition.Simple(Frequence.SEMAINE, 2, jours = listOf(JourDeRepetition(DayOfWeek.WEDNESDAY)))

    /** La revue de sprint des maquettes 46 à 50 : un mercredi sur deux, de 10:00 à 11:30. */
    private val revue = Saisie(
        titre = "Revue de sprint", journee = false,
        debut = LocalDateTime.of(mercredi17, LocalTime.of(10, 0)), fin = LocalDateTime.of(mercredi17, LocalTime.of(11, 30)),
        lieu = "Salle Rhône", note = "", idAgenda = 2, rappels = listOf(10, 60), repetition = tousLes15Jours,
    )
    private val serie = Serie(
        "FREQ=WEEKLY;INTERVAL=2;BYDAY=WE", premierDebut = LocalDateTime.of(2026, 6, 3, 10, 0).atZone(paris).toInstant().toEpochMilli(), fuseau = "Europe/Paris",
    )

    private fun nouveau(saisie: Saisie = dejeuner) = FormulaireOuvert(null, saisie, saisie, agendas)

    /** La revue ouverte par le crayon. [saisie] : ce que le formulaire contient déjà de différent. */
    private fun serieOuverte(saisie: Saisie = revue, depart: Saisie = revue, origine: Serie = serie) =
        FormulaireOuvert(7, saisie, depart, emptyList(), agendaFixe = AgendaAffiche("Projet", Accent.VERT), origine = origine)

    private var formulaire by mutableStateOf(nouveau())
    private val demandes = ArrayList<Portee?>()
    private val saisie get() = formulaire.saisie

    private fun montrer(depart: FormulaireOuvert, boite: BoiteDuFormulaire? = null, debutDeSemaine: DayOfWeek = DayOfWeek.MONDAY) {
        formulaire = depart
        ecran.setContent {
            KitTheme(mode = ModeTheme.CLAIR, accent = Accent.SARCELLE) {
                EcranFormulaire(
                    formulaire, maintenant, couleursDesAgendas = false, debutDeSemaine = debutDeSemaine,
                    onChange = { formulaire = formulaire.copy(saisie = it) },
                    onEnregistrer = { demandes.add(it) }, onQuitter = { }, boiteAuDepart = boite, zone = paris,
                )
            }
        }
    }

    private fun capturer(nom: String) {
        ecran.waitForIdle()
        captureScreenRoboImage("build/captures/$nom.png")
    }

    private fun ouvrirPersonnaliser() {
        ecran.onNodeWithText("Personnaliser…").performClick()
        ecran.onNodeWithText("Se répète en").assertExists()
    }

    // ----- La boîte « Répétition » (maquette 45)

    @Test fun `45 choisir la repetition, les propositions suivent le jour du debut`() {
        montrer(nouveau(), BoiteDuFormulaire.REPETITION)
        for (texte in listOf("Chaque jour", "Chaque semaine", "le vendredi", "Chaque mois", "le 19", "Chaque année", "le 19 juin", "Personnaliser…", "Annuler")) {
            ecran.onNodeWithText(texte).assertExists()
        }
        ecran.onNode(isSelectable() and hasText("Jamais")).assertIsSelected()
        ecran.onNode(isSelectable() and hasText("Chaque semaine")).assertIsNotSelected()
        capturer("45-choisir-la-repetition-clair")

        // Un appui choisit et referme.
        ecran.onNode(isSelectable() and hasText("Chaque semaine")).performClick()
        assertEquals(Repetition.Simple(Frequence.SEMAINE, jours = listOf(JourDeRepetition(DayOfWeek.FRIDAY))), saisie.repetition)
        ecran.onAllNodesWithText("Personnaliser…").assertCountEquals(0)
        ecran.onNodeWithContentDescription("Répétition, Chaque semaine, le vendredi").assertExists()
    }

    @Test fun `chaque proposition donne sa repetition, et Jamais l'enleve`() {
        montrer(nouveau(), BoiteDuFormulaire.REPETITION)
        ecran.onNode(isSelectable() and hasText("Chaque mois")).performClick()
        assertEquals(Repetition.Simple(Frequence.MOIS, joursDuMois = listOf(19)), saisie.repetition)
        ecran.onNodeWithContentDescription("Répétition, Chaque mois, le 19").performClick()
        ecran.onNode(isSelectable() and hasText("Chaque mois")).assertIsSelected()
        ecran.onNode(isSelectable() and hasText("Chaque année")).performClick()
        assertEquals(Repetition.Simple(Frequence.ANNEE), saisie.repetition)
        ecran.onNodeWithContentDescription("Répétition, Chaque année").performClick()
        ecran.onNode(isSelectable() and hasText("Chaque jour")).performClick()
        assertEquals(Repetition.Simple(Frequence.JOUR), saisie.repetition)
        ecran.onNodeWithContentDescription("Répétition, Chaque jour").performClick()
        ecran.onNode(isSelectable() and hasText("Jamais")).performClick()
        assertNull(saisie.repetition)
        ecran.onNodeWithContentDescription("Répétition, Jamais").assertExists()
    }

    @Test fun `Annuler referme la repetition sans rien changer`() {
        montrer(nouveau(), BoiteDuFormulaire.REPETITION)
        ecran.onNodeWithText("Annuler").performClick()
        ecran.onAllNodesWithText("Personnaliser…").assertCountEquals(0)
        assertNull(saisie.repetition)
    }

    // ----- L'écran « Personnaliser » (maquettes 46 et 47)

    @Test fun `46 personnaliser, toutes les 2 semaines jusqu'a une date`() {
        montrer(serieOuverte(revue.copy(repetition = tousLes15Jours.copy(jusquAu = LocalDate.of(2026, 6, 30)))), BoiteDuFormulaire.REPETITION)
        ouvrirPersonnaliser()
        for (texte in listOf("Personnaliser", "Jours", "Semaines", "Mois", "Années", "Toutes les", "semaines", "Les jours", "Fin", "Jamais", "À une date", "Après…", "Choisir")) {
            ecran.onNodeWithText(texte).assertExists()
        }
        ecran.onNode(isSelectable() and hasText("Semaines")).assertIsSelected()
        ecran.onNode(isSelectable() and hasText("À une date")).assertIsSelected()
        ecran.onNodeWithContentDescription("mercredi").assertIsOn()
        ecran.onNodeWithContentDescription("lundi").assertIsOff()
        ecran.onNodeWithContentDescription("Jusqu'au, mar. 30 juin").assertExists()
        ecran.onNodeWithText("Toutes les 2\u00A0semaines, le mercredi, jusqu'au 30 juin").assertExists()
        capturer("46-personnaliser-semaines-clair")

        ecran.onNodeWithText("Choisir").performClick()
        // Retour au formulaire, avec la répétition.
        ecran.onNodeWithText("Modifier l'événement").assertExists()
        assertEquals(tousLes15Jours.copy(jusquAu = LocalDate.of(2026, 6, 30)), saisie.repetition)
    }

    @Test fun `47 personnaliser, chaque mois le 3e mercredi, 10 fois`() {
        val leTroisieme = Repetition.Simple(Frequence.MOIS, jours = listOf(JourDeRepetition(DayOfWeek.WEDNESDAY, 3)), fois = 10)
        montrer(serieOuverte(revue.copy(repetition = leTroisieme)), BoiteDuFormulaire.REPETITION)
        ouvrirPersonnaliser()
        for (texte in listOf("Tous les", "mois", "Quel jour", "Le 17", "Le 3ᵉ mercredi", "fois")) ecran.onNodeWithText(texte).assertExists()
        ecran.onNode(isSelectable() and hasText("Le 3ᵉ mercredi")).assertIsSelected()
        ecran.onNode(isSelectable() and hasText("Après…")).assertIsSelected()
        ecran.onNodeWithText("Chaque mois, le 3ᵉ mercredi, 10\u00A0fois").assertExists()
        capturer("47-personnaliser-mois-clair")

        ecran.onNode(isSelectable() and hasText("Le 17")).performClick()
        ecran.onNodeWithText("Chaque mois, le 17, 10\u00A0fois").assertExists()
        ecran.onNodeWithText("Choisir").performClick()
        assertEquals(Repetition.Simple(Frequence.MOIS, joursDuMois = listOf(17), fois = 10), saisie.repetition)
    }

    @Test fun `Personnaliser s'ouvre sur chaque semaine, le jour de l'evenement, sans fin`() {
        montrer(nouveau(), BoiteDuFormulaire.REPETITION)
        ouvrirPersonnaliser()
        ecran.onNode(isSelectable() and hasText("Semaines")).assertIsSelected()
        ecran.onNodeWithContentDescription("vendredi").assertIsOn()
        ecran.onNode(isSelectable() and hasText("Jamais")).assertIsSelected()
        ecran.onNodeWithText("Chaque semaine, le vendredi").assertExists()
        // Rien n'est changé avant « Choisir ».
        assertNull(saisie.repetition)
        ecran.onNodeWithText("Choisir").performClick()
        assertEquals(Repetition.Simple(Frequence.SEMAINE, jours = listOf(JourDeRepetition(DayOfWeek.FRIDAY))), saisie.repetition)
    }

    @Test fun `la phrase du bas suit chaque changement`() {
        montrer(nouveau(), BoiteDuFormulaire.REPETITION)
        ouvrirPersonnaliser()
        ecran.onNodeWithContentDescription("lundi").performClick()
        ecran.onNodeWithText("Chaque semaine, le lundi et le vendredi").assertExists()
        ecran.onNodeWithContentDescription("Intervalle de la répétition").performTextReplacement("3")
        ecran.onNodeWithText("Toutes les 3\u00A0semaines, le lundi et le vendredi").assertExists()
        ecran.onNode(isSelectable() and hasText("Jours")).performClick()
        ecran.onNodeWithText("Tous les 3\u00A0jours").assertExists()
        ecran.onAllNodesWithText("Les jours").assertCountEquals(0)
        ecran.onNode(isSelectable() and hasText("Années")).performClick()
        ecran.onNodeWithText("Tous les 3\u00A0ans").assertExists()
        ecran.onNode(isSelectable() and hasText("Après…")).performClick()
        ecran.onNodeWithText("Tous les 3\u00A0ans, 10\u00A0fois").assertExists()
        ecran.onNodeWithContentDescription("Nombre de fois").performTextReplacement("4")
        ecran.onNodeWithText("Choisir").performClick()
        assertEquals(Repetition.Simple(Frequence.ANNEE, 3, fois = 4), saisie.repetition)
    }

    @Test fun `le jour de l'evenement reste coche, et un bandeau dit pourquoi`() {
        montrer(nouveau(), BoiteDuFormulaire.REPETITION)
        ouvrirPersonnaliser()
        ecran.onNodeWithContentDescription("vendredi").performClick()
        ecran.onNodeWithContentDescription("vendredi").assertIsOn()
        ecran.onNodeWithText("Le vendredi reste coché : c'est le jour de l'événement.").assertExists()
    }

    @Test fun `chaque jour a cocher fait au moins 48 dp a toucher`() {
        montrer(nouveau(), BoiteDuFormulaire.REPETITION)
        ouvrirPersonnaliser()
        for (jour in listOf("lundi", "mardi", "mercredi", "jeudi", "vendredi", "samedi", "dimanche")) {
            ecran.onNodeWithContentDescription(jour).assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
        }
        for (choix in listOf("Jours", "Semaines", "Mois", "Années", "Jamais", "À une date", "Après…")) {
            ecran.onNode(isSelectable() and hasText(choix)).assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
        }
    }

    @Test fun `sans nombre, Choisir ne fait rien et la phrase disparait`() {
        montrer(nouveau(), BoiteDuFormulaire.REPETITION)
        ouvrirPersonnaliser()
        ecran.onNodeWithContentDescription("Intervalle de la répétition").performTextReplacement("")
        ecran.onAllNodesWithText("Chaque semaine, le vendredi").assertCountEquals(0)
        ecran.onNodeWithText("Choisir").performClick()
        ecran.onNodeWithText("Se répète en").assertExists()
        assertNull(saisie.repetition)
        // Zéro ne tient pas non plus.
        ecran.onNodeWithContentDescription("Intervalle de la répétition").performTextReplacement("0")
        ecran.onNodeWithText("Choisir").performClick()
        assertNull(saisie.repetition)
        ecran.onNodeWithContentDescription("Intervalle de la répétition").performTextReplacement("2")
        ecran.onNode(isSelectable() and hasText("Après…")).performClick()
        ecran.onNodeWithContentDescription("Nombre de fois").performTextReplacement("")
        ecran.onNodeWithText("Choisir").performClick()
        assertNull(saisie.repetition)
    }

    @Test fun `A une date propose une fin, qui se change dans la boite de date`() {
        montrer(nouveau(), BoiteDuFormulaire.REPETITION)
        ouvrirPersonnaliser()
        ecran.onNode(isSelectable() and hasText("À une date")).performClick()
        // Chaque semaine : la fin proposée est un mois plus tard.
        ecran.onNodeWithContentDescription("Jusqu'au, dim. 19 juillet").performClick()
        ecran.onNodeWithContentDescription("vendredi 31 juillet").performClick()
        // Deux « Choisir » : celui de l'écran, puis celui de la boîte.
        ecran.onAllNodesWithText("Choisir").assertCountEquals(2)
        ecran.onAllNodesWithText("Choisir")[1].performClick()
        ecran.onNodeWithContentDescription("Jusqu'au, ven. 31 juillet").assertExists()
        ecran.onNodeWithText("Chaque semaine, le vendredi, jusqu'au 31 juillet").assertExists()
        ecran.onNodeWithText("Choisir").performClick()
        assertEquals(LocalDate.of(2026, 7, 31), saisie.repetition?.jusquAu)
    }

    @Test fun `le retour de Personnaliser ne change rien`() {
        montrer(nouveau(), BoiteDuFormulaire.REPETITION)
        ouvrirPersonnaliser()
        ecran.onNode(isSelectable() and hasText("Mois")).performClick()
        ecran.onNodeWithContentDescription("Retour").performClick()
        ecran.onNodeWithText("Nouvel événement").assertExists()
        assertNull(saisie.repetition)
        ecran.onNodeWithContentDescription("Répétition, Jamais").assertExists()
    }

    @Test fun `une repetition faite dans Personnaliser est cochee sur cette ligne`() {
        montrer(serieOuverte(), BoiteDuFormulaire.REPETITION)
        ecran.onNode(isSelectable() and hasText("Jamais")).assertIsNotSelected()
        ecran.onNode(isSelectable() and hasText("Chaque semaine")).assertIsNotSelected()
        capturer("45-repetition-personnalisee-clair")
    }

    @Test fun `les jours commencent le dimanche si c'est le reglage`() {
        montrer(nouveau(), BoiteDuFormulaire.REPETITION, debutDeSemaine = DayOfWeek.SUNDAY)
        ouvrirPersonnaliser()
        val gauche = { jour: String -> ecran.onNodeWithContentDescription(jour).fetchSemanticsNode().boundsInRoot.left }
        assert(gauche("dimanche") < gauche("lundi")) { "le dimanche devrait être avant le lundi" }
        assert(gauche("lundi") < gauche("samedi"))
    }

    // ----- « Enregistrer pour… » (maquette 48)

    @Test fun `48 enregistrer un evenement repete demande pour lesquels`() {
        montrer(serieOuverte(revue.copy(lieu = "Salle Saône")))
        ecran.onNodeWithContentDescription("Répétition, Toutes les 2\u00A0semaines, le mercredi").assertExists()
        ecran.onNodeWithText("Enregistrer").performClick()
        // Rien n'est demandé au téléphone avant la réponse.
        assertEquals(emptyList<Portee?>(), demandes)
        ecran.onNodeWithText("Enregistrer pour…").assertExists()
        ecran.onNode(isSelectable() and hasText("Seulement celui-ci")).assertIsSelected()
        ecran.onNode(isSelectable() and hasText("Celui-ci et les suivants")).assertIsNotSelected()
        ecran.onNode(isSelectable() and hasText("Tous")).assertIsNotSelected()
        ecran.onNodeWithText("Seul l'événement du mercredi 17 juin change. Les autres restent comme avant.").assertExists()
        capturer("48-enregistrer-un-evenement-repete-clair")

        ecran.onNode(isSelectable() and hasText("Celui-ci et les suivants")).performClick()
        ecran.onNodeWithText("L'événement du mercredi 17 juin et tous les suivants changent. Ceux d'avant restent comme avant.").assertExists()
        ecran.onNode(isSelectable() and hasText("Tous")).performClick()
        ecran.onNodeWithText("Tous les événements de la série changent, ceux d'avant aussi.").assertExists()
        ecran.onNode(isSelectable() and hasText("Celui-ci et les suivants")).performClick()
        // Deux « Enregistrer » : celui du formulaire, puis celui de la boîte.
        ecran.onAllNodesWithText("Enregistrer").assertCountEquals(2)
        ecran.onAllNodesWithText("Enregistrer")[1].performClick()
        assertEquals(listOf<Portee?>(Portee.SUIVANTS), demandes)
        ecran.onAllNodesWithText("Enregistrer pour…").assertCountEquals(0)
    }

    @Test fun `Annuler la question n'enregistre rien`() {
        montrer(serieOuverte(revue.copy(lieu = "Salle Saône")))
        ecran.onNodeWithText("Enregistrer").performClick()
        ecran.onNodeWithText("Annuler").performClick()
        ecran.onAllNodesWithText("Enregistrer pour…").assertCountEquals(0)
        assertEquals(emptyList<Portee?>(), demandes)
    }

    @Test fun `si la repetition change, Seulement celui-ci n'est pas propose`() {
        montrer(serieOuverte(revue.copy(repetition = tousLes15Jours.copy(intervalle = 1))))
        ecran.onNodeWithText("Enregistrer").performClick()
        ecran.onAllNodesWithText("Seulement celui-ci").assertCountEquals(0)
        ecran.onNode(isSelectable() and hasText("Celui-ci et les suivants")).assertIsSelected()
        ecran.onNode(isSelectable() and hasText("Tous")).assertExists()
    }

    @Test fun `avec des invites, Celui-ci et les suivants n'est pas propose`() {
        montrer(serieOuverte(revue.copy(lieu = "Salle Saône"), origine = serie.copy(aDesInvites = true)))
        ecran.onNodeWithText("Enregistrer").performClick()
        ecran.onNode(isSelectable() and hasText("Seulement celui-ci")).assertIsSelected()
        ecran.onAllNodesWithText("Celui-ci et les suivants").assertCountEquals(0)
        ecran.onNode(isSelectable() and hasText("Tous")).assertExists()
    }

    @Test fun `un evenement repete sans changement s'enregistre sans question`() {
        montrer(serieOuverte())
        ecran.onNodeWithText("Enregistrer").performClick()
        ecran.onAllNodesWithText("Enregistrer pour…").assertCountEquals(0)
        assertEquals(listOf<Portee?>(null), demandes)
    }

    @Test fun `un evenement simple s'enregistre sans question, meme s'il devient repete`() {
        montrer(nouveau(dejeuner.copy(repetition = Repetition.Simple(Frequence.JOUR))))
        ecran.onNodeWithText("Enregistrer").performClick()
        ecran.onAllNodesWithText("Enregistrer pour…").assertCountEquals(0)
        assertEquals(listOf<Portee?>(null), demandes)
    }

    // ----- Une répétition que l'app ne sait pas changer (maquette 50)

    @Test fun `50 une repetition creee ailleurs s'affiche sans s'ouvrir, et un bandeau dit pourquoi`() {
        val particuliere = revue.copy(repetition = null)
        montrer(serieOuverte(particuliere, particuliere).copy(repetitionFixe = Repetition.Particuliere))
        ecran.onNodeWithContentDescription("Répétition, Particulière").performClick()
        ecran.onNodeWithText("Cette répétition a été créée dans une autre app. Mardi McFly l'affiche, mais ne sait pas la modifier.").assertExists()
        ecran.onAllNodesWithText("Personnaliser…").assertCountEquals(0)
        capturer("50-repetition-creee-ailleurs-clair")
    }

    @Test fun `une repetition simple mais que l'ecran ne sait pas montrer est ecrite en toutes lettres`() {
        val deuxJours = Repetition.Simple(Frequence.MOIS, joursDuMois = listOf(1, 15))
        val sans = revue.copy(repetition = null)
        montrer(serieOuverte(sans, sans).copy(repetitionFixe = deuxJours))
        ecran.onNodeWithContentDescription("Répétition, Chaque mois, le 1ᵉʳ et le 15").performClick()
        ecran.onNodeWithText("Cette répétition a été créée dans une autre app. Mardi McFly l'affiche, mais ne sait pas la modifier.").assertExists()
    }

    @Test fun `un passage deja modifie a part dit ou sa repetition se change`() {
        val sans = revue.copy(repetition = null)
        montrer(FormulaireOuvert(8, sans, sans, emptyList(), agendaFixe = AgendaAffiche("Projet", Accent.VERT), repetitionFixe = tousLes15Jours, passageAPart = true))
        ecran.onNodeWithContentDescription("Répétition, Toutes les 2\u00A0semaines, le mercredi").performClick()
        ecran.onNodeWithText("Cet événement a déjà été modifié à part. Sa répétition se change depuis un autre événement de la série.").assertExists()
        ecran.onAllNodesWithText("Personnaliser…").assertCountEquals(0)
        // Il s'enregistre seul, sans la question.
        formulaire = formulaire.copy(saisie = sans.copy(lieu = "Salle Saône"))
        ecran.onNodeWithText("Enregistrer").performClick()
        ecran.onAllNodesWithText("Enregistrer pour…").assertCountEquals(0)
        assertEquals(listOf<Portee?>(null), demandes)
    }

    @Test fun `une repetition qui s'arrete avant le debut n'est pas enregistree, un bandeau le dit`() {
        montrer(nouveau(dejeuner.copy(repetition = Repetition.Simple(Frequence.JOUR, jusquAu = LocalDate.of(2026, 6, 18)))))
        ecran.onNodeWithText("Enregistrer").performClick()
        ecran.onNodeWithText("La répétition s'arrête avant le début de l'événement. Change sa fin dans « Répétition ».").assertExists()
        assertEquals(emptyList<Portee?>(), demandes)
    }
}

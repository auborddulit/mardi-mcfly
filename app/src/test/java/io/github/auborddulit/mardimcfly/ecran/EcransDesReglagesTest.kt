package io.github.auborddulit.mardimcfly.ecran

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import io.github.auborddulit.kit.Accent
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.KitTheme
import io.github.auborddulit.kit.ModeTheme
import io.github.auborddulit.mardimcfly.AgendaRegle
import io.github.auborddulit.mardimcfly.CompteRegle
import io.github.auborddulit.mardimcfly.EtatAgendas
import io.github.auborddulit.mardimcfly.Langue
import io.github.auborddulit.mardimcfly.calcul.VersionDuJournal
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.DayOfWeek

/**
 * Les écrans ouverts par la roue dentée : Réglages, « Agendas affichés », « À propos » et « Quoi de
 * neuf ». Chaque essai touche le vrai écran sans téléphone, puis le dessine en image dans
 * app/build/captures/ pour le comparer aux maquettes. Données fictives.
 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "fr-rFR-w412dp-h915dp-mdpi")
class EcransDesReglagesTest {
    @get:Rule val ecran = createComposeRule()

    /** Les agendas des maquettes 09 et 18 : trois d'un compte, deux rangés sur le téléphone, dont un caché. */
    private val agendas = EtatAgendas.Lus(
        listOf(
            CompteRegle(
                "Nextcloud · camille",
                listOf(
                    AgendaRegle(1, "Travail", Accent.BLEU, 0x039BE5, affiche = true, lectureSeule = false),
                    AgendaRegle(2, "Projet", Accent.VERT, 0x0B8043, affiche = true, lectureSeule = false),
                    AgendaRegle(3, "Perso", Accent.CUIVRE, 0xF4511E, affiche = true, lectureSeule = false),
                ),
            ),
            CompteRegle(
                "",
                listOf(
                    AgendaRegle(4, "Anniversaires", Accent.PRUNE, 0x8E24AA, affiche = true, lectureSeule = true),
                    AgendaRegle(5, "Jours fériés", Accent.OCRE, 0xE4B100, affiche = false, lectureSeule = true),
                ),
            ),
        ),
    )

    private fun montrer(sombre: Boolean = false, contenu: @Composable () -> Unit) {
        ecran.setContent {
            KitTheme(mode = if (sombre) ModeTheme.SOMBRE else ModeTheme.CLAIR, accent = Accent.SARCELLE) {
                Box(Modifier.fillMaxSize().background(Kit.couleurs.fond)) { contenu() }
            }
        }
    }

    private fun capturer(nom: String) = captureScreenRoboImage("build/captures/$nom.png")

    // ----- Réglages

    private var couleursDesAgendas by mutableStateOf(false)
    private var premierJour by mutableStateOf(DayOfWeek.MONDAY)
    private var theme by mutableStateOf(ModeTheme.SYSTEME)
    private var accent by mutableStateOf(Accent.SYSTEME)
    private var langue by mutableStateOf(Langue.SYSTEME)
    private var notifications by mutableStateOf<Boolean?>(true)
    private val ouverts = ArrayList<String>()

    @Composable
    private fun Reglages(lus: EtatAgendas = agendas) {
        EcranReglages(
            agendas = lus,
            couleursDesAgendas = couleursDesAgendas, onCouleursDesAgendas = { couleursDesAgendas = it },
            premierJour = premierJour, onPremierJour = { premierJour = it },
            theme = theme, onTheme = { theme = it },
            accent = accent, onAccent = { accent = it },
            langue = langue, onLangue = { langue = it },
            version = "0.1",
            onAgendasAffiches = { ouverts.add("agendas") }, onAPropos = { ouverts.add("a propos") }, onRetour = { ouverts.add("retour") },
            notifications = notifications, onNotifications = { ouverts.add("notifications") },
        )
    }

    @Test fun `55 et 56 la ligne Notifications dit si les rappels peuvent s'afficher`() {
        montrer { Reglages() }
        ecran.onNodeWithText("Rappels").assertExists()
        ecran.onNodeWithText("Autorisées").assertExists()
        ecran.onNodeWithText("Le son et la vibration de tes rappels se règlent dans le téléphone.").assertExists()
        capturer("55-reglages-notifications-clair")
        notifications = false
        ecran.onNodeWithText("Coupées").assertExists()
        ecran.onNodeWithText("Tes rappels ne peuvent pas s'afficher. Touche pour autoriser les notifications dans le téléphone.").assertExists()
        capturer("56-reglages-notifications-coupees-clair")
        ecran.onNodeWithText("Notifications").performClick()
        assertEquals(listOf("notifications"), ouverts)
        // Pas encore lu : la ligne n'affirme rien.
        notifications = null
        ecran.onAllNodesWithText("Coupées").assertCountEquals(0)
        ecran.onAllNodesWithText("Autorisées").assertCountEquals(0)
    }

    @Test fun `04 reglages, les sections dans l'ordre du guide`() {
        montrer { Reglages() }
        for (texte in listOf(
            "Réglages", "Agendas", "Agendas affichés", "4 sur 5", "Couleurs des événements", "De l'app", "Des agendas",
            "Rappels", "Notifications", "Affichage", "Premier jour de la semaine", "Lundi", "Dimanche", "Apparence", "Thème", "Couleur d'accent",
        )) {
            ecran.onNodeWithText(texte).assertExists()
        }
        capturer("04-reglages-clair")
    }

    @Test @Config(qualifiers = "fr-rFR-w412dp-h1300dp-mdpi")
    fun `30 reglages, jusqu'en bas, Langue, L'appli et la ligne de version`() {
        montrer { Reglages() }
        for (texte in listOf("Langue", "Français", "English", "L'appli", "À propos", "Mardi McFly 0.1 · GPL-3.0")) {
            ecran.onNodeWithText(texte).assertExists()
        }
        capturer("30-reglages-entier-clair")
    }

    @Test fun `chaque reglage s'applique des qu'on le touche, sans bouton Enregistrer`() {
        montrer { Reglages() }
        ecran.onNodeWithText("Des agendas").performClick()
        assertEquals(true, couleursDesAgendas)
        ecran.onNodeWithText("Des agendas").assertIsSelected()
        ecran.onNodeWithText("Dimanche").performClick()
        assertEquals(DayOfWeek.SUNDAY, premierJour)
        ecran.onNodeWithText("Sombre").performClick()
        assertEquals(ModeTheme.SOMBRE, theme)
        ecran.onNodeWithContentDescription("Cuivre").performClick()
        assertEquals(Accent.CUIVRE, accent)
        ecran.onNodeWithText("English").performScrollTo().performClick()
        assertEquals(Langue.ANGLAIS, langue)
        ecran.onAllNodesWithText("Enregistrer").assertCountEquals(0)
    }

    @Test fun `seuls Agendas affiches et A propos ouvrent un autre ecran`() {
        montrer { Reglages() }
        ecran.onNodeWithText("Agendas affichés").performClick()
        ecran.onNodeWithText("À propos").performScrollTo().performClick()
        ecran.onNodeWithContentDescription("Retour").performClick()
        assertEquals(listOf("agendas", "a propos", "retour"), ouverts)
    }

    @Test fun `sans agendas lus, le nombre d'agendas affiches n'est pas ecrit`() {
        montrer { Reglages(EtatAgendas.AccesRefuse) }
        ecran.onNodeWithText("Agendas affichés").assertExists()
        ecran.onAllNodesWithText("4 sur 5").assertCountEquals(0)
    }

    // ----- Agendas affichés

    private val affiches = ArrayList<Pair<Long, Boolean>>()
    private val accents = ArrayList<Pair<Long, Accent>>()
    private var echec by mutableStateOf(false)

    @Composable
    private fun AgendasAffiches(lus: EtatAgendas = agendas, desAgendas: Boolean = false, deplie: Long? = null) {
        EcranAgendasAffiches(
            agendas = lus, couleursDesAgendas = desAgendas, echecDEcriture = echec, onEchecVu = { echec = false },
            onAfficher = { id, oui -> affiches.add(id to oui) }, onAccent = { id, a -> accents.add(id to a) },
            onOuvrirLesReglages = { ouverts.add("reglages du telephone") }, onRecharger = { ouverts.add("relire") },
            onRetour = { ouverts.add("retour") }, deplieAuDepart = deplie,
        )
    }

    @Test fun `09 agendas affiches, ranges par compte, les six accents deplies sous Travail`() {
        montrer { AgendasAffiches(deplie = 1) }
        for (texte in listOf(
            "Agendas affichés", "Nextcloud · camille", "Travail", "Bleu", "Projet", "Vert", "Perso", "Cuivre",
            "Sur le téléphone", "Anniversaires", "Prune · lecture seule", "Jours fériés", "Ocre · lecture seule",
        )) {
            ecran.onNodeWithText(texte).assertExists()
        }
        ecran.onNodeWithContentDescription("Afficher Travail").assertIsOn()
        ecran.onNodeWithContentDescription("Afficher Jours fériés").assertIsOff()
        // Six pastilles, pas de « Système » : un agenda est toujours rangé dans un vrai accent.
        ecran.onNodeWithContentDescription("Bleu").assertIsSelected()
        ecran.onAllNodesWithContentDescription("Système").assertCountEquals(0)
        capturer("09-agendas-affiches-clair")
    }

    @Test fun `09 agendas affiches en sombre`() {
        montrer(sombre = true) { AgendasAffiches(deplie = 1) }
        capturer("09-agendas-affiches-sombre")
    }

    @Test fun `toucher un agenda deplie ses accents, en toucher un le range dedans`() {
        montrer { AgendasAffiches() }
        ecran.onAllNodesWithContentDescription("Prune").assertCountEquals(0)
        ecran.onNodeWithText("Projet").performClick()
        ecran.onNodeWithContentDescription("Vert").assertIsSelected()
        ecran.onNodeWithContentDescription("Prune").performClick()
        assertEquals(listOf(2L to Accent.PRUNE), accents)
        // Un seul agenda déplié à la fois ; le retoucher le replie.
        ecran.onNodeWithText("Perso").performClick()
        ecran.onNodeWithContentDescription("Cuivre").assertIsSelected()
        ecran.onNodeWithText("Perso").performClick()
        ecran.waitForIdle()
        ecran.onAllNodesWithContentDescription("Prune").assertCountEquals(0)
        // Rien n'a été affiché ni caché en changeant une couleur.
        assertEquals(emptyList<Pair<Long, Boolean>>(), affiches)
    }

    @Test fun `l'interrupteur affiche ou cache l'agenda, meme en lecture seule`() {
        montrer { AgendasAffiches() }
        ecran.onNodeWithContentDescription("Afficher Travail").performClick()
        ecran.onNodeWithContentDescription("Afficher Jours fériés").performClick()
        assertEquals(listOf(1L to false, 5L to true), affiches)
        assertEquals(emptyList<Pair<Long, Accent>>(), accents)
    }

    @Test fun `18 couleurs des agendas, la couleur d'origine, sans accents a deplier`() {
        montrer { AgendasAffiches(desAgendas = true) }
        ecran.onAllNodesWithText("Bleu").assertCountEquals(0)
        ecran.onAllNodesWithText("Lecture seule").assertCountEquals(2)
        // Toute la ligne est l'interrupteur : toucher le nom cache l'agenda, sans rien déplier.
        ecran.onNodeWithText("Travail").performClick()
        assertEquals(listOf(1L to false), affiches)
        ecran.onAllNodesWithContentDescription("Prune").assertCountEquals(0)
        capturer("18-agendas-affiches-couleurs-des-agendas-clair")
    }

    @Test fun `un changement que le telephone refuse est dit par un bandeau`() {
        montrer { AgendasAffiches() }
        ecran.onAllNodesWithText("Ce changement n'a pas pu être enregistré.").assertCountEquals(0)
        echec = true
        ecran.onNodeWithText("Ce changement n'a pas pu être enregistré.").assertExists()
        assertEquals(false, echec)
    }

    @Test fun `sans acces aux agendas, la carte de l'accueil, avec Ouvrir les reglages`() {
        montrer { AgendasAffiches(EtatAgendas.AccesRefuse) }
        ecran.onNodeWithText("Ouvrir les réglages").performClick()
        assertEquals(listOf("reglages du telephone"), ouverts)
        ecran.onAllNodesWithText("Travail").assertCountEquals(0)
        capturer("agendas-affiches-sans-acces-clair")
    }

    @Test fun `sans aucun agenda, la carte de l'accueil, avec Verifier a nouveau`() {
        montrer { AgendasAffiches(EtatAgendas.Lus(emptyList())) }
        ecran.onNodeWithText("Vérifier à nouveau").performClick()
        assertEquals(listOf("relire"), ouverts)
    }

    // ----- À propos et Quoi de neuf

    private val liens = ArrayList<String>()

    @Composable
    private fun APropos(unNavigateur: Boolean = true, deplie: Boolean = false) {
        EcranAPropos(
            jour = 17, version = "0.1", onQuoiDeNeuf = { ouverts.add("quoi de neuf") },
            onOuvrirLeLien = { liens.add(it); unNavigateur }, onRetour = { ouverts.add("retour") },
            bibliothequesDeplieesAuDepart = deplie,
        )
    }

    @Test fun `14 a propos, dans l'ordre du guide`() {
        montrer { APropos() }
        for (texte in listOf(
            "À propos", "Nom de Zeus, on est quel jour\u00A0?", "Version", "0.1", "Quoi de neuf",
            "Ce que l'appli envoie sur Internet", "Rien", "L'app n'a pas accès à Internet.",
            "Licence", "GPL-3.0", "Code source", "GitHub", "Auteur", "auborddulit", "Bibliothèques", "Police Outfit, sous licence OFL",
        )) {
            ecran.onNodeWithText(texte).assertExists()
        }
        capturer("14-a-propos-clair")
    }

    @Test fun `14 a propos en sombre`() {
        montrer(sombre = true) { APropos() }
        capturer("14-a-propos-sombre")
    }

    @Test @Config(qualifiers = "fr-rFR-w412dp-h1300dp-mdpi")
    fun `32 a propos, les bibliotheques se deplient sur place, chacune avec sa licence`() {
        montrer { APropos() }
        ecran.onAllNodesWithText("Jetpack Compose").assertCountEquals(0)
        ecran.onNodeWithText("Bibliothèques").performClick()
        for (nom in listOf("Jetpack Compose", "Material 3 pour Compose", "AndroidX Activity", "Bibliothèque standard de Kotlin", "Kit graphisme")) {
            ecran.onNodeWithText(nom).assertExists()
        }
        ecran.onAllNodesWithText("Apache-2.0").assertCountEquals(4)
        ecran.onNodeWithText("MIT").assertExists()
        capturer("32-a-propos-bibliotheques-clair")
    }

    @Test fun `Licence et Code source passent la main au navigateur`() {
        montrer { APropos() }
        ecran.onNodeWithText("Licence").performClick()
        ecran.onNodeWithText("Code source").performClick()
        assertEquals(
            listOf("https://github.com/auborddulit/mardi-mcfly/blob/main/LICENSE", "https://github.com/auborddulit/mardi-mcfly"),
            liens,
        )
        ecran.onAllNodesWithText("Aucune app pour ouvrir ce lien.").assertCountEquals(0)
        ecran.onNodeWithText("Quoi de neuf").performClick()
        assertEquals(listOf("quoi de neuf"), ouverts)
    }

    @Test fun `sans navigateur, un bandeau le dit`() {
        montrer { APropos(unNavigateur = false) }
        ecran.onNodeWithText("Code source").performClick()
        ecran.onNodeWithText("Aucune app pour ouvrir ce lien.").assertExists()
    }

    @Test fun `31 quoi de neuf, les nouveautes de chaque version`() {
        montrer {
            EcranQuoiDeNeuf(
                listOf(
                    VersionDuJournal(
                        "0.1",
                        listOf(
                            "Premier lancement : ce que fait l'app, puis la demande d'accès aux agendas.",
                            "Vue Agenda : tes événements jour après jour, aujourd'hui sur fond teinté avec la ligne de l'heure qu'il est.",
                            "Vue Semaine : les sept jours en blocs de couleur, et la liste du jour choisi.",
                            "Vue Mois : le mois en points de couleur, la semaine du jour choisi dépliée avec ses titres.",
                            "L'app se rouvre sur la dernière vue utilisée.",
                            "Détail d'un événement : la date, le lieu, l'agenda, la répétition, les rappels, les invités et la note.",
                            "Réglages : agendas affichés, couleurs, premier jour de la semaine, thème, couleur d'accent et langue.",
                        ),
                    ),
                ),
                onRetour = { ouverts.add("retour") },
            )
        }
        ecran.onNodeWithText("Quoi de neuf").assertExists()
        ecran.onNodeWithText("0.1").assertExists()
        ecran.onNodeWithText("L'app se rouvre sur la dernière vue utilisée.").assertExists()
        capturer("31-quoi-de-neuf-clair")
    }
}

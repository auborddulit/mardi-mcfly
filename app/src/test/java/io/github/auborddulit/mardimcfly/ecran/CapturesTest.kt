package io.github.auborddulit.mardimcfly.ecran

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.auborddulit.kit.Accent
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.KitTheme
import io.github.auborddulit.kit.ModeTheme
import io.github.auborddulit.mardimcfly.AgendaAffiche
import io.github.auborddulit.mardimcfly.EtatAccueil
import io.github.auborddulit.mardimcfly.calcul.Occurrence
import io.github.auborddulit.mardimcfly.calcul.aQuelqueChoseAVenir
import io.github.auborddulit.mardimcfly.calcul.joursAgenda
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * Dessine les vrais écrans de l'app en image, sans téléphone, avec les données fictives des
 * maquettes (la semaine du mercredi 17 juin 2026). Les images vont dans app/build/captures/ :
 * elles servent à comparer l'app aux maquettes. Un écran qui plante fait échouer l'essai.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "fr-rFR-w412dp-h915dp-mdpi")
class CapturesTest {
    private val paris = ZoneId.of("Europe/Paris")
    private val mercredi17 = LocalDate.of(2026, 6, 17)
    private val instant = LocalDateTime.of(mercredi17, LocalTime.of(13, 42))
    private var numero = 0L

    private val travail = 1L
    private val projet = 2L
    private val perso = 3L
    private val sante = 4L
    private val anniversaires = 5L
    private val agendas = mapOf(
        travail to AgendaAffiche("Travail", Accent.BLEU),
        projet to AgendaAffiche("Projet", Accent.VERT),
        perso to AgendaAffiche("Perso", Accent.CUIVRE),
        sante to AgendaAffiche("Santé", Accent.PRUNE),
        anniversaires to AgendaAffiche("Anniversaires", Accent.PRUNE),
    )

    private fun evenement(
        agenda: Long, titre: String, lieu: String, jour: Int, debut: String, fin: String, jourFin: Int = jour,
    ) = Occurrence(
        idEvenement = ++numero,
        debut = LocalDateTime.of(LocalDate.of(2026, 6, jour), LocalTime.parse(debut)).atZone(paris).toInstant().toEpochMilli(),
        fin = LocalDateTime.of(LocalDate.of(2026, 6, jourFin), LocalTime.parse(fin)).atZone(paris).toInstant().toEpochMilli(),
        journee = false, titre = titre, lieu = lieu, idAgenda = agenda,
    )

    private fun journee(agenda: Long, titre: String, premier: Int, dernier: Int = premier) = Occurrence(
        idEvenement = ++numero,
        debut = LocalDate.of(2026, 6, premier).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        fin = LocalDate.of(2026, 6, dernier).plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        journee = true, titre = titre, lieu = "", idAgenda = agenda,
    )

    private fun pret(vararg occurrences: Occurrence, du: Int = 1): EtatAccueil.Pret {
        val jours = joursAgenda(occurrences.toList(), paris, mercredi17, LocalDate.of(2026, 6, du), LocalDate.of(2026, 6, 30))
        return EtatAccueil.Pret(jours, mercredi17, agendas, aQuelqueChoseAVenir(jours, mercredi17))
    }

    /** Les événements de la maquette 01-agenda. */
    private val semaineDeLaMaquette = arrayOf(
        evenement(sante, "Dentiste", "Dr Morel, 12 rue de la République", 16, "08:30", "09:30"),
        evenement(travail, "Atelier produit", "Salle Rhône", 16, "14:00", "16:00"),
        evenement(travail, "Point d'équipe", "", 17, "09:00", "09:30"),
        evenement(projet, "Revue de sprint", "Visio", 17, "10:00", "11:30"),
        evenement(travail, "Appel fournisseur", "", 17, "15:00", "15:30"),
        evenement(perso, "Sport", "Salle Vauban", 17, "18:00", "19:00"),
        evenement(perso, "Train Paris → Lyon", "Gare de Lyon", 18, "08:00", "10:00"),
        evenement(projet, "Conférence Mobilis", "Lyon, Cité internationale", 18, "10:30", "17:00"),
        evenement(travail, "Point d'équipe", "", 19, "09:00", "09:30"),
        evenement(travail, "Démo client", "Visio", 19, "11:00", "12:00"),
    )

    private fun capturer(nom: String, sombre: Boolean = false, contenu: @Composable () -> Unit) {
        captureRoboImage("build/captures/$nom-${if (sombre) "sombre" else "clair"}.png") {
            KitTheme(mode = if (sombre) ModeTheme.SOMBRE else ModeTheme.CLAIR, accent = Accent.SARCELLE) {
                Box(Modifier.fillMaxSize().background(Kit.couleurs.fond)) { contenu() }
            }
        }
    }

    @Composable
    private fun Accueil(etat: EtatAccueil) {
        EcranAccueil(etat, instant, onOuvrirLesReglages = {}, onRecharger = {}, onVoirPlusTot = {}, onVoirPlusTard = {})
    }

    @Test fun `01 agenda, liste ouverte sur aujourd'hui`() {
        capturer("01-agenda") { Accueil(pret(*semaineDeLaMaquette)) }
        capturer("01-agenda", sombre = true) { Accueil(pret(*semaineDeLaMaquette)) }
    }

    @Test fun `01 agenda, avec la veille comme sur la maquette`() {
        // La maquette montre mardi 16 au-dessus d'aujourd'hui : on lit depuis le 16 pour la comparer.
        capturer("01-agenda-depuis-la-veille") { Accueil(pret(*semaineDeLaMaquette, du = 16)) }
    }

    @Test fun `10 premier lancement`() {
        capturer("10-premier-lancement") { EcranPremierLancement(jour = 17, onAutoriser = {}) }
        capturer("10-premier-lancement", sombre = true) { EcranPremierLancement(jour = 17, onAutoriser = {}) }
    }

    @Test fun `11 permission refusee`() {
        capturer("11-permission-refusee") { Accueil(EtatAccueil.AccesRefuse) }
        capturer("11-permission-refusee", sombre = true) { Accueil(EtatAccueil.AccesRefuse) }
    }

    @Test fun `12 agenda vide`() {
        capturer("12-agenda-vide") { Accueil(pret()) }
    }

    @Test fun `13 aucun agenda`() {
        capturer("13-aucun-agenda") { Accueil(EtatAccueil.AucunAgenda) }
    }

    @Test fun `19 journee et plusieurs jours`() {
        capturer("19-agenda-journee-et-plusieurs-jours") {
            Accueil(
                pret(
                    journee(anniversaires, "Anniversaire de Léa", 17),
                    evenement(travail, "Point d'équipe", "", 17, "09:00", "09:30"),
                    evenement(perso, "Train de nuit Paris → Nice", "Gare d'Austerlitz", 17, "22:00", "07:30", jourFin = 18),
                    evenement(projet, "Conférence Mobilis", "Nice, Acropolis", 18, "10:30", "17:00"),
                    journee(perso, "Vacances à Annecy", 20, 22),
                    evenement(perso, "Brunch", "Le Bouchon", 21, "11:00", "12:30"),
                    evenement(travail, "", "", 23, "14:00", "15:00"),
                ),
            )
        }
    }

    @Test fun `20 aujourd'hui sans evenement`() {
        capturer("20-agenda-aujourdhui-sans-evenement") {
            Accueil(
                pret(
                    evenement(travail, "Point d'équipe", "", 19, "09:00", "09:30"),
                    evenement(travail, "Démo client", "Visio", 19, "11:00", "12:00"),
                    journee(perso, "Vacances à Annecy", 20, 22),
                ),
            )
        }
    }

    @Test fun `22 lecture impossible`() {
        capturer("22-lecture-impossible") { Accueil(EtatAccueil.LectureRatee) }
    }
}

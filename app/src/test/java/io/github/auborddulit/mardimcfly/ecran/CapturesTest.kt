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
import io.github.auborddulit.mardimcfly.DetailEvenement
import io.github.auborddulit.mardimcfly.EtatDetail
import io.github.auborddulit.mardimcfly.EtatAccueil
import io.github.auborddulit.mardimcfly.EtatRecherche
import io.github.auborddulit.mardimcfly.calcul.Fiche
import io.github.auborddulit.mardimcfly.calcul.motsCherches
import io.github.auborddulit.mardimcfly.calcul.ranger
import io.github.auborddulit.mardimcfly.calcul.Frequence
import io.github.auborddulit.mardimcfly.calcul.JourDeRepetition
import io.github.auborddulit.mardimcfly.calcul.Occurrence
import io.github.auborddulit.mardimcfly.calcul.Repetition
import io.github.auborddulit.mardimcfly.calcul.aQuelqueChoseAVenir
import io.github.auborddulit.mardimcfly.calcul.joursAgenda
import io.github.auborddulit.mardimcfly.calcul.mois
import io.github.auborddulit.mardimcfly.calcul.prochaineLigne
import io.github.auborddulit.mardimcfly.calcul.semaine
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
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
open class CapturesTest {
    private val paris = ZoneId.of("Europe/Paris")
    private val mercredi17 = LocalDate.of(2026, 6, 17)
    private val instant = LocalDateTime.of(mercredi17, LocalTime.of(13, 42))
    private var numero = 0L

    private val travail = 1L
    private val projet = 2L
    private val perso = 3L
    private val sante = 4L
    private val anniversaires = 5L
    private val fetes = 6L
    private val agendas = mapOf(
        travail to AgendaAffiche("Travail", Accent.GENTIANE),
        projet to AgendaAffiche("Projet", Accent.SAPIN),
        perso to AgendaAffiche("Perso", Accent.ABRICOT),
        sante to AgendaAffiche("Santé", Accent.GRENAT),
        anniversaires to AgendaAffiche("Anniversaires", Accent.GRENAT),
        fetes to AgendaAffiche("Fêtes", Accent.GENET),
    )

    private fun evenement(
        agenda: Long, titre: String, lieu: String, jour: Int, debut: String, fin: String, jourFin: Int = jour, mois: Int = 6,
    ) = Occurrence(
        idEvenement = ++numero,
        debut = LocalDateTime.of(LocalDate.of(2026, mois, jour), LocalTime.parse(debut)).atZone(paris).toInstant().toEpochMilli(),
        fin = LocalDateTime.of(LocalDate.of(2026, mois, jourFin), LocalTime.parse(fin)).atZone(paris).toInstant().toEpochMilli(),
        journee = false, titre = titre, lieu = lieu, idAgenda = agenda,
    )

    private fun journee(agenda: Long, titre: String, premier: Int, dernier: Int = premier, mois: Int = 6) = Occurrence(
        idEvenement = ++numero,
        debut = LocalDate.of(2026, mois, premier).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        fin = LocalDate.of(2026, mois, dernier).plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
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

    protected open fun capturer(nom: String, sombre: Boolean = false, contenu: @Composable () -> Unit) {
        captureRoboImage("build/captures/$nom-${if (sombre) "sombre" else "clair"}.png") {
            KitTheme(mode = if (sombre) ModeTheme.SOMBRE else ModeTheme.CLAIR, accent = Accent.TORRENT) {
                Box(Modifier.fillMaxSize().background(Kit.couleurs.fond)) { contenu() }
            }
        }
    }

    @Composable
    private fun Accueil(etat: EtatAccueil, carte: Boolean = false) {
        EcranAccueil(
            etat, instant, semaines = emptyMap(), mois = emptyMap(), prochain = null,
            onVoirSemaine = {}, onVoirMois = {}, onJourVide = {}, onOngletChoisi = {}, onEvenement = {}, onReglages = {},
            onOuvrirLesReglages = {}, onRecharger = {}, onVoirPlusTot = {}, onVoirPlusTard = {},
            demanderLesNotifications = carte,
        )
    }

    /** L'accueil ouvert sur l'onglet Semaine, le jour [choisi] sélectionné, avec les [occurrences] de la semaine. */
    @Composable
    private fun AccueilSemaine(vararg occurrences: Occurrence, choisi: Int = 17, etat: EtatAccueil = pret(*occurrences), carte: Boolean = false) {
        val lundi15 = LocalDate.of(2026, 6, 15)
        val jour = LocalDate.of(2026, 6, choisi)
        val lue = semaine(occurrences.toList(), paris, lundi15)
        EcranAccueil(
            etat, instant,
            semaines = mapOf(lundi15 to lue), mois = emptyMap(),
            prochain = jour to prochaineLigne(occurrences.toList(), paris, jour, LocalDate.of(2026, 6, 30)),
            onVoirSemaine = {}, onVoirMois = {}, onJourVide = {}, onOngletChoisi = {}, onEvenement = {}, onReglages = {},
            onOuvrirLesReglages = {}, onRecharger = {}, onVoirPlusTot = {}, onVoirPlusTard = {},
            ongletDeDepart = Onglet.SEMAINE, jourDeDepart = jour, demanderLesNotifications = carte,
        )
    }

    /** L'accueil ouvert sur l'onglet Mois, le jour [choisi] sélectionné, avec les [occurrences] du mois. */
    @Composable
    private fun AccueilMois(vararg occurrences: Occurrence, choisi: LocalDate = mercredi17, etat: EtatAccueil = pret(*occurrences), carte: Boolean = false) {
        val affiche = YearMonth.from(choisi)
        EcranAccueil(
            etat, instant,
            semaines = emptyMap(), mois = mapOf(affiche to mois(occurrences.toList(), paris, affiche)),
            demanderLesNotifications = carte,
            prochain = choisi to prochaineLigne(occurrences.toList(), paris, choisi, choisi.plusDays(31)),
            onVoirSemaine = {}, onVoirMois = {}, onJourVide = {}, onOngletChoisi = {}, onEvenement = {}, onReglages = {},
            onOuvrirLesReglages = {}, onRecharger = {}, onVoirPlusTot = {}, onVoirPlusTard = {},
            ongletDeDepart = Onglet.MOIS, jourDeDepart = choisi,
        )
    }

    /** Les événements de la maquette 03-mois : juin 2026, et le début de juillet en gris. */
    private val moisDeLaMaquette03 = arrayOf(
        evenement(travail, "Point d'équipe", "", 1, "09:00", "09:30"),
        evenement(perso, "Sport", "Salle Vauban", 2, "18:00", "19:00"),
        evenement(travail, "Point d'équipe", "", 3, "09:00", "09:30"),
        evenement(perso, "Cinéma", "", 3, "20:30", "22:30"),
        evenement(projet, "Atelier maquettes", "", 5, "14:00", "16:00"),
        journee(fetes, "Vide-grenier", 6),
        journee(fetes, "Fête des mères", 7),
        evenement(travail, "Point d'équipe", "", 8, "09:00", "09:30"),
        evenement(sante, "Kiné", "", 9, "08:30", "09:00"),
        evenement(perso, "Sport", "Salle Vauban", 9, "18:00", "19:00"),
        evenement(travail, "Point d'équipe", "", 10, "09:00", "09:30"),
        evenement(projet, "Comité de pilotage", "", 10, "11:00", "12:00"),
        evenement(perso, "Dîner chez Malo", "", 10, "20:00", "22:30"),
        evenement(projet, "Atelier maquettes", "", 12, "14:00", "16:00"),
        evenement(travail, "Point d'équipe", "", 15, "09:00", "09:30"),
        evenement(perso, "Déjeuner Camille", "Chez Paulette", 15, "12:30", "13:30"),
        evenement(sante, "Dentiste", "Dr Morel, 12 rue de la République", 16, "08:30", "09:30"),
        evenement(travail, "Atelier produit", "Salle Rhône", 16, "14:00", "16:00"),
        evenement(travail, "Point d'équipe", "", 17, "09:00", "09:30"),
        evenement(projet, "Revue de sprint", "Visio", 17, "10:00", "11:30"),
        evenement(travail, "Appel fournisseur", "", 17, "15:00", "15:30"),
        evenement(perso, "Sport", "Salle Vauban", 17, "18:00", "19:00"),
        evenement(perso, "Train Paris → Lyon", "Gare de Lyon", 18, "08:00", "10:00"),
        evenement(projet, "Conf. Mobilis", "Lyon, Cité internationale", 18, "10:30", "17:00"),
        evenement(travail, "Point d'équipe", "", 19, "09:00", "09:30"),
        evenement(travail, "Démo client", "Visio", 19, "11:00", "12:00"),
        evenement(projet, "Bilan hebdo", "", 19, "16:00", "17:00"),
        evenement(perso, "Marché", "", 20, "10:00", "11:00"),
        journee(fetes, "Anniv. Léa", 21),
        evenement(perso, "Brunch", "", 21, "11:30", "13:00"),
        evenement(travail, "Point d'équipe", "", 22, "09:00", "09:30"),
        evenement(perso, "Sport", "Salle Vauban", 23, "18:00", "19:00"),
        evenement(travail, "Point d'équipe", "", 24, "09:00", "09:30"),
        evenement(projet, "Revue de sprint", "Visio", 24, "10:00", "11:30"),
        journee(fetes, "Fête de l'école", 26),
        journee(fetes, "Pique-nique", 27),
        evenement(travail, "Point d'équipe", "", 29, "09:00", "09:30"),
        evenement(perso, "Sport", "Salle Vauban", 30, "18:00", "19:00"),
        evenement(travail, "Point d'équipe", "", 1, "09:00", "09:30", mois = 7),
        journee(fetes, "Départ en vacances", 4, mois = 7),
    )

    @Test fun `03 mois`() {
        capturer("03-mois") { AccueilMois(*moisDeLaMaquette03) }
        capturer("03-mois", sombre = true) { AccueilMois(*moisDeLaMaquette03) }
    }

    @Test fun `25 mois de six semaines, jour sans evenement, jours tres remplis`() {
        capturer("25-mois-six-semaines-jour-sans-evenement") {
            AccueilMois(
                evenement(travail, "Point d'équipe", "", 28, "09:00", "09:30", mois = 7),
                evenement(perso, "Sport", "", 30, "18:00", "19:00", mois = 7),
                evenement(travail, "Point d'équipe", "", 31, "09:00", "09:30", mois = 7),
                evenement(projet, "Revue de sprint", "", 31, "10:00", "11:30", mois = 7),
                evenement(travail, "Point d'équipe", "", 3, "09:00", "09:30", mois = 8),
                evenement(travail, "Point d'équipe", "", 4, "09:00", "09:30", mois = 8),
                evenement(perso, "Sport", "", 4, "18:00", "19:00", mois = 8),
                evenement(sante, "Kiné", "", 5, "08:30", "09:00", mois = 8),
                // Six événements le 6 : quatre points au plus.
                journee(fetes, "Braderie", 6, mois = 8),
                evenement(travail, "Point d'équipe", "", 6, "09:00", "09:30", mois = 8),
                evenement(projet, "Comité de pilotage", "", 6, "11:00", "12:00", mois = 8),
                evenement(perso, "Déjeuner Camille", "", 6, "12:30", "13:30", mois = 8),
                evenement(travail, "Appel fournisseur", "", 6, "15:00", "15:30", mois = 8),
                evenement(perso, "Sport", "", 6, "18:00", "19:00", mois = 8),
                evenement(projet, "Atelier maquettes", "", 7, "14:00", "16:00", mois = 8),
                evenement(perso, "Marché", "", 8, "10:00", "11:00", mois = 8),
                evenement(travail, "Point d'équipe", "", 10, "09:00", "09:30", mois = 8),
                evenement(travail, "Atelier produit", "", 11, "14:00", "16:00", mois = 8),
                evenement(perso, "Sport", "", 11, "18:00", "19:00", mois = 8),
                journee(fetes, "Vacances à Annecy", 12, 14, mois = 8),
                evenement(perso, "Randonnée", "", 13, "09:00", "16:00", mois = 8),
                evenement(perso, "Brunch", "", 16, "11:30", "13:00", mois = 8),
                evenement(travail, "Point d'équipe", "", 17, "09:00", "09:30", mois = 8),
                evenement(travail, "Point d'équipe", "", 18, "09:00", "09:30", mois = 8),
                evenement(projet, "Revue de sprint", "", 18, "10:00", "11:30", mois = 8),
                evenement(perso, "Déjeuner Camille", "", 18, "12:30", "13:30", mois = 8),
                evenement(sante, "Dentiste", "", 18, "17:00", "18:00", mois = 8),
                evenement(travail, "Point d'équipe", "", 31, "09:00", "09:30", mois = 8),
                evenement(travail, "Point d'équipe", "", 1, "09:00", "09:30", mois = 9),
                evenement(projet, "Revue de sprint", "", 1, "10:00", "11:30", mois = 9),
                evenement(perso, "Sport", "", 2, "18:00", "19:00", mois = 9),
                evenement(travail, "Point d'équipe", "", 4, "09:00", "09:30", mois = 9),
                choisi = LocalDate.of(2026, 8, 15),
            )
        }
    }

    @Test fun `mois, un jour gris du mois voisin, et rien apres`() {
        // Février 2027 tient en quatre semaines ; le mois n'est pas encore lu : pas de point, pas de liste.
        capturer("mois-quatre-semaines-pas-encore-lu") { AccueilMoisPasLu(LocalDate.of(2027, 2, 10)) }
        // Le 30 juin est choisi, sans événement, et rien ne suit : pas de « Prochain événement ».
        capturer("mois-jour-sans-evenement-ni-suite") {
            AccueilMois(evenement(travail, "Point d'équipe", "", 1, "09:00", "09:30"), choisi = LocalDate.of(2026, 6, 30))
        }
    }

    @Test fun `mois sans acces aux agendas`() {
        capturer("mois-permission-refusee") { AccueilMois(etat = EtatAccueil.AccesRefuse) }
    }

    @Composable
    private fun AccueilMoisPasLu(choisi: LocalDate) {
        EcranAccueil(
            pret(), instant, semaines = emptyMap(), mois = emptyMap(), prochain = null,
            onVoirSemaine = {}, onVoirMois = {}, onJourVide = {}, onOngletChoisi = {}, onEvenement = {}, onReglages = {},
            onOuvrirLesReglages = {}, onRecharger = {}, onVoirPlusTot = {}, onVoirPlusTard = {},
            ongletDeDepart = Onglet.MOIS, jourDeDepart = choisi,
        )
    }

    /** Les événements de la maquette 02-semaine. */
    private val semaineDeLaMaquette02 = arrayOf(
        evenement(travail, "Point d'équipe", "", 15, "09:00", "09:30"),
        evenement(perso, "Déjeuner", "Chez Paulette", 15, "12:30", "13:30"),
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
        evenement(projet, "Bilan de la semaine", "", 19, "16:00", "17:00"),
        evenement(perso, "Marché", "", 20, "10:00", "11:00"),
        evenement(perso, "Brunch", "", 21, "11:30", "13:00"),
    )

    @Test fun `02 semaine`() {
        val semaine = arrayOf(*semaineDeLaMaquette02, journee(fetes, "Fête de la musique", 21))
        capturer("02-semaine") { AccueilSemaine(*semaine) }
        capturer("02-semaine", sombre = true) { AccueilSemaine(*semaine) }
    }

    @Test fun `53 et 54 la carte des notifications, sur les trois vues`() {
        capturer("53-demande-notifications-agenda") { Accueil(pret(*semaineDeLaMaquette), carte = true) }
        capturer("53-demande-notifications-agenda", sombre = true) { Accueil(pret(*semaineDeLaMaquette), carte = true) }
        capturer("54-demande-notifications-semaine") { AccueilSemaine(*semaineDeLaMaquette02, journee(fetes, "Fête de la musique", 21), carte = true) }
        capturer("54-demande-notifications-mois") { AccueilMois(*moisDeLaMaquette03, carte = true) }
    }

    private val lyon2026 = listOf(
        evenement(perso, "Train Paris → Lyon", "Gare de Lyon", 18, "08:00", "10:00"),
        evenement(projet, "Conférence Mobilis", "Lyon, Cité internationale", 18, "10:30", "17:00"),
        evenement(perso, "Salon du vélo", "Lyon, Eurexpo", 4, "09:00", "18:00", mois = 7),
        evenement(travail, "Point client Lyon", "Visio", 12, "14:00", "15:00", mois = 5),
    )

    private fun trouver(saisie: String, evenements: List<Occurrence>, repetes: Map<Occurrence, List<Occurrence>> = emptyMap()) = EtatRecherche.Pret(
        ranger(
            evenements.map { Fiche(it, repete = false) } + repetes.keys.map { Fiche(it, repete = true) },
            motsCherches(saisie), repetes.map { (serie, passages) -> serie.idEvenement to passages }.toMap(),
            instant.atZone(paris).toInstant().toEpochMilli(), paris,
        ),
        agendas,
    )

    @Composable
    private fun Recherche(saisie: String, etat: EtatRecherche) =
        EcranChercher(saisie, etat, mercredi17, onSaisie = {}, onEvenement = {}, onOuvrirLesReglages = {}, onRecharger = {}, onRetour = {})

    @Test fun `08 et 17, 57 a 59 chercher`() {
        capturer("08-chercher") { Recherche("lyon", trouver("lyon", lyon2026)) }
        capturer("08-chercher", sombre = true) { Recherche("lyon", trouver("lyon", lyon2026)) }
        capturer("17-chercher-sans-resultat") { Recherche("lyno", trouver("lyno", lyon2026)) }
        capturer("57-chercher-ouverture") { Recherche("", EtatRecherche.Vide) }
        val equipe = evenement(travail, "Point d'équipe", "", 3, "09:00", "09:30")
        val semaine = 7 * 24 * 60 * 60_000L
        capturer("58-chercher-evenement-repete") {
            Recherche(
                "équipe",
                trouver(
                    "équipe",
                    listOf(
                        evenement(travail, "Déjeuner d'équipe", "Chez Paulette", 3, "12:00", "14:00", mois = 7),
                        evenement(travail, "Photo d'équipe", "Salle Rhône", 28, "14:00", "16:00", mois = 5),
                    ),
                    mapOf(equipe to (0..9L).map { equipe.copy(debut = equipe.debut + it * semaine, fin = equipe.fin + it * semaine) }),
                ),
            )
        }
        val unAn = 365 * 24 * 60 * 60_000L
        fun Occurrence.decaler(ans: Int) = copy(debut = debut + ans * unAn, fin = fin + ans * unAn)
        capturer("59-chercher-autres-cas") {
            Recherche(
                "lyon",
                trouver(
                    "lyon",
                    listOf(
                        journee(projet, "Conférence Mobilis", 18, 20).copy(lieu = "Lyon"),
                        journee(fetes, "Fête des Lumières", 8, mois = 12).copy(lieu = "Lyon"),
                        evenement(perso, "Salon du vélo", "Lyon, Eurexpo", 16, "09:00", "18:00", mois = 1).decaler(1),
                        evenement(travail, "Point client Lyon", "Visio", 14, "14:00", "15:00", mois = 10).decaler(-1),
                    ),
                ),
            )
        }
        capturer("chercher-lecture-ratee") { Recherche("lyon", EtatRecherche.LectureRatee) }
    }

    @Test fun `60 semaine, un mois au nom long et une longue adresse`() {
        val lundi14 = LocalDate.of(2026, 9, 14)
        val mercredi16 = LocalDate.of(2026, 9, 16)
        val occurrences = listOf(
            evenement(sante, "Dentiste", "12 rue des Lilas, 69000 Exempleville, France", 16, "09:00", "09:45", mois = 9),
            evenement(travail, "Point d'équipe", "", 16, "11:00", "11:30", mois = 9),
        )
        capturer("60-semaine-mois-long") {
            EcranAccueil(
                pret(*occurrences.toTypedArray()), instant,
                semaines = mapOf(lundi14 to semaine(occurrences, paris, lundi14)), mois = emptyMap(), prochain = null,
                onVoirSemaine = {}, onVoirMois = {}, onJourVide = {}, onOngletChoisi = {}, onEvenement = {}, onReglages = {},
                onOuvrirLesReglages = {}, onRecharger = {}, onVoirPlusTot = {}, onVoirPlusTard = {},
                ongletDeDepart = Onglet.SEMAINE, jourDeDepart = mercredi16,
            )
        }
    }

    @Test fun `05 et 33 semaine, couleurs des agendas`() {
        // Les couleurs d'origine des agendas fictifs, comme sur la maquette 05.
        val origines = mapOf(travail to 0x039BE5, projet to 0x0B8043, perso to 0xF4511E, sante to 0x8E24AA, anniversaires to 0x8E24AA, fetes to 0xE4B100)
        val enCouleurs = agendas.mapValues { (id, a) -> a.copy(couleur = origines.getValue(id)) }
        val semaine = arrayOf(*semaineDeLaMaquette02, journee(fetes, "Fête de la musique", 21))
        val etat = pret(*semaine).copy(agendas = enCouleurs)
        capturer("05-semaine-couleurs-des-agendas") { AccueilSemaine(*semaine, etat = etat) }
        capturer("33-semaine-couleurs-des-agendas", sombre = true) { AccueilSemaine(*semaine, etat = etat) }
    }

    @Test fun `23 semaine, chevauchements, tot et tard, plusieurs Journee`() {
        capturer("23-semaine-chevauchements") {
            AccueilSemaine(
                evenement(perso, "Piscine", "", 15, "06:30", "07:30"),
                evenement(travail, "Point d'équipe", "", 15, "09:00", "09:30"),
                evenement(perso, "Déjeuner", "Chez Paulette", 15, "12:30", "13:30"),
                evenement(sante, "Dentiste", "Dr Morel, 12 rue de la République", 16, "08:30", "09:30"),
                evenement(travail, "Atelier produit", "Salle Rhône", 16, "14:00", "16:00"),
                journee(anniversaires, "Anniversaire de Léa", 17),
                evenement(travail, "Point d'équipe", "", 17, "09:00", "09:30"),
                evenement(projet, "Revue de sprint", "Visio", 17, "10:00", "11:30"),
                evenement(travail, "Entretien annuel", "Salle Rhône", 17, "10:30", "12:00"),
                evenement(perso, "Sport", "Salle Vauban", 17, "18:00", "19:00"),
                evenement(projet, "Conférence Mobilis", "Nice, Acropolis", 18, "10:30", "17:00"),
                evenement(travail, "Appel fournisseur", "", 18, "14:00", "15:00"),
                evenement(perso, "Train de nuit Nice → Paris", "Gare de Nice", 18, "22:00", "07:30", jourFin = 19),
                evenement(travail, "Point d'équipe", "", 19, "09:00", "09:30"),
                evenement(travail, "Démo client", "Visio", 19, "11:00", "12:00"),
                evenement(projet, "Bilan de la semaine", "", 19, "16:00", "17:00"),
                journee(perso, "Vacances à Annecy", 20, 21),
                journee(fetes, "Fête de la musique", 21),
                evenement(perso, "Brunch", "Le Bouchon", 21, "11:00", "12:30"),
            )
        }
    }

    @Test fun `24 semaine, jour sans evenement`() {
        val sansSamedi = semaineDeLaMaquette02.filterNot { it.titre == "Marché" }.toTypedArray()
        capturer("24-semaine-jour-sans-evenement") { AccueilSemaine(*sansSamedi, choisi = 20) }
        // Dimanche est vide aussi et rien ne suit : pas de « Prochain événement ».
        val sansWeekEnd = sansSamedi.filterNot { it.titre == "Brunch" }.toTypedArray()
        capturer("24-semaine-jour-sans-evenement-ni-suite") { AccueilSemaine(*sansWeekEnd, choisi = 21) }
    }

    @Test fun `semaine sans acces aux agendas`() {
        capturer("semaine-permission-refusee") { AccueilSemaine(etat = EtatAccueil.AccesRefuse) }
    }

    /** L'écran « Événement » à 9 h 40, comme sur la maquette 06 : la revue de sprint commence dans 20 minutes. */
    @Composable
    private fun Detail(etat: EtatDetail) {
        EcranDetail(
            etat, LocalDateTime.of(mercredi17, LocalTime.of(9, 40)), onRetour = {},
            onOuvrirLeLieu = { true }, onOuvrirLeLien = { true }, zone = paris,
        )
    }

    /** L'événement de la maquette 06-detail. */
    private val revueDeSprint = EtatDetail.Pret(
        DetailEvenement(
            occurrence = evenement(projet, "Revue de sprint", "Visio exemple.fr/sprint-12", 17, "10:00", "11:30"),
            note = "Bilan du sprint 12 : démo des tickets terminés, points bloquants, préparation du sprint 13.",
            repetition = Repetition.Simple(Frequence.SEMAINE, intervalle = 2, jours = listOf(JourDeRepetition(DayOfWeek.WEDNESDAY))),
            agenda = agendas.getValue(projet), compte = "camille@nuage.exemple.fr", lectureSeule = false,
            rappels = listOf(10, 60), invites = listOf("Thomas", "Camille", "Inès", "Marc"),
        ),
    )

    @Test fun `06 detail`() {
        capturer("06-detail") { Detail(revueDeSprint) }
        capturer("06-detail", sombre = true) { Detail(revueDeSprint) }
    }

    @Test fun `26 detail, Journee d'un agenda en lecture seule`() {
        capturer("26-detail-journee-lecture-seule") {
            Detail(
                EtatDetail.Pret(
                    DetailEvenement(
                        occurrence = journee(fetes, "Fête de la musique", 21), note = "",
                        repetition = Repetition.Simple(Frequence.ANNEE),
                        agenda = agendas.getValue(fetes), compte = "camille@nuage.exemple.fr", lectureSeule = true,
                        rappels = emptyList(), invites = emptyList(),
                    ),
                ),
            )
        }
    }

    @Test fun `27 detail, plusieurs jours, deja fini`() {
        capturer("27-detail-plusieurs-jours-passe") {
            Detail(
                EtatDetail.Pret(
                    DetailEvenement(
                        occurrence = evenement(perso, "Train de nuit Paris → Nice", "Gare d'Austerlitz, 85 quai d'Austerlitz, Paris", 16, "22:00", "07:30", jourFin = 17),
                        note = "Voiture 12, couchettes 31 et 32. Billets dans l'app du train, ou sur exemple.fr/billets. Petit-déjeuner à bord à partir de 6 h 30.",
                        repetition = null,
                        agenda = agendas.getValue(perso), compte = "camille@nuage.exemple.fr", lectureSeule = false,
                        rappels = listOf(60), invites = listOf("Thomas", "Camille", "ines@exemple.fr", "Marc", "Léa", "noe@exemple.fr"),
                    ),
                ),
            )
        }
    }

    @Test fun `29 detail, evenement introuvable`() {
        capturer("29-detail-evenement-introuvable") { Detail(EtatDetail.Introuvable) }
    }

    @Test fun `detail, sans titre, vacances en cours, repetition particuliere`() {
        capturer("detail-sans-titre-en-cours") {
            Detail(
                EtatDetail.Pret(
                    DetailEvenement(
                        occurrence = journee(perso, "", 16, 18), note = "",
                        repetition = Repetition.Particuliere,
                        agenda = agendas.getValue(perso), compte = "Perso", lectureSeule = false,
                        rappels = listOf(0, 1440, -10), invites = emptyList(),
                    ),
                ),
            )
        }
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

package io.github.auborddulit.mardimcfly

import android.app.Application
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.auborddulit.kit.Accent
import io.github.auborddulit.kit.couleurAccent
import io.github.auborddulit.mardimcfly.calcul.JourAgenda
import io.github.auborddulit.mardimcfly.calcul.LigneAgenda
import io.github.auborddulit.mardimcfly.calcul.Mois
import io.github.auborddulit.mardimcfly.calcul.Semaine
import io.github.auborddulit.mardimcfly.calcul.aQuelqueChoseAVenir
import io.github.auborddulit.mardimcfly.calcul.accentLePlusProche
import io.github.auborddulit.mardimcfly.calcul.bornesDuMois
import io.github.auborddulit.mardimcfly.calcul.joursAgenda
import io.github.auborddulit.mardimcfly.calcul.mois
import io.github.auborddulit.mardimcfly.calcul.prochaineLigne
import io.github.auborddulit.mardimcfly.calcul.semaine
import io.github.auborddulit.mardimcfly.donnees.LecteurAgendas
import io.github.auborddulit.mardimcfly.donnees.LectureImpossible
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/**
 * Ce que la vue affiche d'un agenda : son nom, et l'accent du kit où il est rangé. En mode
 * « Des agendas », [couleur] est sa couleur d'origine, et c'est elle qui est dessinée.
 */
data class AgendaAffiche(val nom: String, val accent: Accent, val couleur: Int? = null)

/** Un agenda tel que les écrans l'affichent, selon les réglages : son accent (choisi à la main ou le plus proche) et le mode de couleurs. */
internal fun agendaAffiche(reglages: Reglages, id: Long, nom: String, compte: String, couleur: Int): AgendaAffiche = AgendaAffiche(
    nom = nom.ifBlank { compte },
    accent = reglages.accentDeLAgenda(id) ?: accentLePlusProche(couleur, paletteDesAccents()),
    couleur = if (reglages.couleursDesAgendas) couleur else null,
)

/**
 * Les six accents du kit où ranger un agenda (mode « De l'app »), avec leur couleur en thème clair.
 * Torrent vient en premier : c'est lui que reçoit un agenda gris, noir ou blanc.
 * Sapin est un vert presque bleu : pour le rangement, un vert franc le remplace, sinon un agenda
 * vert clair irait dans Genêt, le jaune.
 */
internal fun paletteDesAccents(): List<Pair<Accent, Int>> =
    Accent.entries.filter { it != Accent.SYSTEME }.sortedByDescending { it == Accent.TORRENT }
        .map { it to if (it == Accent.SAPIN) VERT_FRANC else couleurAccent(it, sombre = false).toArgb() }

/** Sert seulement à ranger les agendas verts : cette couleur n'est jamais dessinée. */
private const val VERT_FRANC = 0x2E7D32

/** Ce que l'accueil doit montrer. */
sealed interface EtatAccueil {
    /** La première lecture n'est pas finie : rien à dire encore. */
    data object Chargement : EtatAccueil

    /** L'accès aux agendas n'est pas accordé (maquette 11). */
    data object AccesRefuse : EtatAccueil

    /** Le téléphone n'a aucun agenda (maquette 13). */
    data object AucunAgenda : EtatAccueil

    /** Le téléphone n'a pas répondu (maquette 22). */
    data object LectureRatee : EtatAccueil

    /**
     * Les jours de la vue Agenda, lus le jour [aujourdHui]. [aVenir] est faux quand rien n'est
     * prévu aujourd'hui ni plus tard (maquette 12).
     */
    data class Pret(
        val jours: List<JourAgenda>,
        val aujourdHui: LocalDate,
        val agendas: Map<Long, AgendaAffiche>,
        val aVenir: Boolean,
    ) : EtatAccueil
}

/**
 * Lit les agendas du téléphone pour l'accueil, et relit quand ils changent (une synchronisation
 * par une autre app, par exemple). Il garde aussi jusqu'où la vue Agenda a été déroulée.
 */
class ModeleAccueil(app: Application) : AndroidViewModel(app) {
    private val lecteur = LecteurAgendas(app)
    private val reglages = Reglages(app)

    var etat: EtatAccueil by mutableStateOf(EtatAccueil.Chargement)
        private set

    // La période lue : un mois en arrière et trois mois en avant au départ, puis plus loin
    // à mesure que la liste est déroulée. Ces valeurs ne sont touchées que depuis l'écran.
    private var du: LocalDate? = null
    private var au: LocalDate? = null
    private var pasVersLePasse = 3L
    private var pasVersLeFutur = 3L
    private var videsVersLePasse = 0
    private var videsVersLeFutur = 0

    /** Vue Semaine : les semaines déjà lues, par leur premier jour. */
    var semaines: Map<LocalDate, Semaine> by mutableStateOf(emptyMap())
        private set

    /** Vue Mois : les mois déjà lus. */
    var lesMois: Map<YearMonth, Mois> by mutableStateOf(emptyMap())
        private set

    /**
     * Vues Semaine et Mois : le prochain événement après un jour sans rien. Le jour en question, puis la
     * ligne trouvée, ou rien s'il n'y a pas d'événement dans l'année qui suit.
     */
    var prochain: Pair<LocalDate, LigneAgenda?>? by mutableStateOf(null)
        private set

    private var semaineVoulue: LocalDate? = null
    private var moisVoulu: YearMonth? = null
    private var jourVide: LocalDate? = null
    private var lectureSemaines: Job? = null
    private var lectureMois: Job? = null
    private var lectureProchain: Job? = null

    private var lecture: Job? = null
    private var surveille = false
    private val observateur = object : ContentObserver(Handler(Looper.getMainLooper())) {
        // Une synchronisation annonce beaucoup de changements d'un coup : on attend qu'elle se calme.
        override fun onChange(selfChange: Boolean) = recharger(attente = 400)
    }

    /** Relit tout. À appeler au retour dans l'app, quand la date change, ou après une réponse de l'utilisateur. */
    fun recharger(attente: Long = 0) {
        lecture?.cancel()
        lecture = viewModelScope.launch {
            if (attente > 0) delay(attente)
            lire()
            // Les vues Semaine et Mois relisent aussi ce qu'elles montrent.
            if (etat is EtatAccueil.Pret) {
                lireLesSemaines()
                lireLesMois()
                lireLeProchain()
            }
        }
    }

    /** La vue Semaine montre la semaine qui commence le [premierJour] : la lire, avec ses deux voisines. */
    fun voirSemaine(premierJour: LocalDate) {
        if (semaineVoulue == premierJour) return
        semaineVoulue = premierJour
        lireLesSemaines()
    }

    /** La vue Mois montre le [mois] : le lire, avec ses deux voisins. */
    fun voirMois(mois: YearMonth) {
        if (moisVoulu == mois) return
        moisVoulu = mois
        lireLesMois()
    }

    /** Le jour choisi dans la vue Semaine ou Mois n'a aucun événement ([jour]), ou il en a ([jour] absent). */
    fun chercherLeProchain(jour: LocalDate?) {
        if (jourVide == jour) return
        jourVide = jour
        if (jour == null) prochain = null else lireLeProchain()
    }

    private fun lireLesSemaines() {
        val milieu = semaineVoulue ?: return
        lectureSemaines?.cancel()
        lectureSemaines = viewModelScope.launch {
            val zone = ZoneId.systemDefault()
            val lues = lireOuDireLEchec {
                // La semaine d'avant et celle d'après sont lues d'avance, pour le balayage.
                val premiers = listOf(milieu.minusWeeks(1), milieu, milieu.plusWeeks(1))
                val occurrences = lecteur.occurrences(
                    debutDeLecture(premiers.first(), zone), finDeLecture(premiers.last().plusDays(6), zone),
                )
                premiers.associateWith { semaine(occurrences, zone, it) }
            }
            if (lues != null) semaines = lues
        }
    }

    private fun lireLesMois() {
        val milieu = moisVoulu ?: return
        lectureMois?.cancel()
        lectureMois = viewModelScope.launch {
            val zone = ZoneId.systemDefault()
            val premier = reglages.premierJour
            val lus = lireOuDireLEchec {
                // Le mois d'avant et celui d'après sont lus d'avance, pour le balayage.
                val trois = listOf(milieu.minusMonths(1), milieu, milieu.plusMonths(1))
                val occurrences = lecteur.occurrences(
                    debutDeLecture(bornesDuMois(trois.first(), premier).first, zone),
                    finDeLecture(bornesDuMois(trois.last(), premier).second, zone),
                )
                trois.associateWith { mois(occurrences, zone, it, premier) }
            }
            if (lus != null) lesMois = lus
        }
    }

    private fun lireLeProchain() {
        val jour = jourVide ?: return
        lectureProchain?.cancel()
        lectureProchain = viewModelScope.launch {
            val zone = ZoneId.systemDefault()
            val trouve = lireOuDireLEchec {
                // D'abord le mois qui suit, puis l'année : le plus souvent, le prochain est tout près.
                var ligne: LigneAgenda? = null
                for (jours in CHERCHER_LE_PROCHAIN) {
                    val jusquA = jour.plusDays(jours)
                    val occurrences = lecteur.occurrences(debutDeLecture(jour.plusDays(1), zone), finDeLecture(jusquA, zone))
                    ligne = prochaineLigne(occurrences, zone, jour, jusquA)
                    if (ligne != null) break
                }
                jour to ligne
            }
            if (trouve != null && jourVide == jour) prochain = trouve
        }
    }

    /**
     * Fait une lecture hors de l'écran. Si elle échoue, l'accueil le dit (accès refusé ou
     * téléphone qui ne répond pas) et rien n'est rendu.
     */
    private suspend fun <T : Any> lireOuDireLEchec(travail: () -> T): T? {
        val echec: EtatAccueil = try {
            return withContext(Dispatchers.IO) { travail() }
        } catch (e: SecurityException) {
            EtatAccueil.AccesRefuse
        } catch (e: LectureImpossible) {
            EtatAccueil.LectureRatee
        }
        etat = echec
        return null
    }

    // Un jour de marge de chaque côté : les événements « Journée » sont rangés en temps universel.
    private fun debutDeLecture(jour: LocalDate, zone: ZoneId): Long =
        jour.minusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

    private fun finDeLecture(jour: LocalDate, zone: ZoneId): Long =
        jour.plusDays(2).atStartOfDay(zone).toInstant().toEpochMilli()

    /** La liste est déroulée jusqu'en haut : lire plus loin dans le passé, s'il en reste. */
    fun voirPlusTot() {
        val debut = du ?: return
        if (lecture?.isActive == true || videsVersLePasse >= ESSAIS_VIDES) return
        val avant = (etat as? EtatAccueil.Pret)?.jours?.firstOrNull()?.jour
        du = debut.minusMonths(pasVersLePasse)
        pasVersLePasse = minOf(pasVersLePasse * 2, PAS_MAXIMUM)
        lecture = viewModelScope.launch {
            lire()
            val apres = (etat as? EtatAccueil.Pret)?.jours?.firstOrNull()?.jour
            videsVersLePasse = if (apres == avant) videsVersLePasse + 1 else 0
        }
    }

    /** La liste est déroulée jusqu'en bas : lire plus loin dans le futur, s'il en reste. */
    fun voirPlusTard() {
        val fin = au ?: return
        if (lecture?.isActive == true || videsVersLeFutur >= ESSAIS_VIDES) return
        val avant = (etat as? EtatAccueil.Pret)?.jours?.lastOrNull()?.jour
        au = fin.plusMonths(pasVersLeFutur)
        pasVersLeFutur = minOf(pasVersLeFutur * 2, PAS_MAXIMUM)
        lecture = viewModelScope.launch {
            lire()
            val apres = (etat as? EtatAccueil.Pret)?.jours?.lastOrNull()?.jour
            videsVersLeFutur = if (apres == avant) videsVersLeFutur + 1 else 0
        }
    }

    private suspend fun lire() {
        val zone = ZoneId.systemDefault()
        val aujourdHui = LocalDate.now(zone)
        val debut = du ?: aujourdHui.minusMonths(1)
        val fin = au ?: aujourdHui.plusMonths(3)
        val (nouvelEtat, finLue) = withContext(Dispatchers.IO) { lireLeTelephone(zone, aujourdHui, debut, fin) }
        du = debut
        au = finLue
        etat = nouvelEtat
        if (nouvelEtat is EtatAccueil.Pret) surveiller()
    }

    /** La lecture elle-même, hors de l'écran. Rend aussi la fin de la période vraiment lue. */
    private fun lireLeTelephone(
        zone: ZoneId, aujourdHui: LocalDate, debut: LocalDate, finDemandee: LocalDate,
    ): Pair<EtatAccueil, LocalDate> {
        if (!lecteur.accesAccorde()) return EtatAccueil.AccesRefuse to finDemandee
        try {
            val agendas = lecteur.agendas()
            if (agendas.isEmpty()) return EtatAccueil.AucunAgenda to finDemandee

            fun jours(fin: LocalDate): List<JourAgenda> {
                val occurrences = lecteur.occurrences(debutDeLecture(debut, zone), finDeLecture(fin, zone))
                return joursAgenda(occurrences, zone, aujourdHui, debut, fin)
            }

            var fin = finDemandee
            var lus = jours(fin)
            // Rien dans les mois qui viennent : avant de dire « Rien de prévu. », regarder plus loin.
            for (annees in PLUS_LOIN) {
                if (aQuelqueChoseAVenir(lus, aujourdHui)) break
                val plusLoin = aujourdHui.plusYears(annees)
                if (plusLoin > fin) {
                    fin = plusLoin
                    lus = jours(fin)
                }
            }

            val affiches = agendas.associate { a -> a.id to agendaAffiche(reglages, a.id, a.nom, a.compte, a.couleur) }
            return EtatAccueil.Pret(lus, aujourdHui, affiches, aQuelqueChoseAVenir(lus, aujourdHui)) to fin
        } catch (e: SecurityException) {
            return EtatAccueil.AccesRefuse to finDemandee
        } catch (e: LectureImpossible) {
            return EtatAccueil.LectureRatee to finDemandee
        }
    }

    private fun surveiller() {
        if (surveille) return
        try {
            getApplication<Application>().contentResolver
                .registerContentObserver(CalendarContract.CONTENT_URI, true, observateur)
            surveille = true
        } catch (e: SecurityException) {
            // Sans l'accès, pas de surveillance : l'app relit de toute façon à chaque retour.
        }
    }

    override fun onCleared() {
        if (surveille) getApplication<Application>().contentResolver.unregisterContentObserver(observateur)
    }

    private companion object {
        /** Nombre de lectures de suite sans rien trouver de nouveau avant d'arrêter de chercher plus loin. */
        const val ESSAIS_VIDES = 3
        /** La période s'allonge de 3 mois, puis 6, 12… jusqu'à 4 ans d'un coup. */
        const val PAS_MAXIMUM = 48L
        /** Années à regarder en avant avant de conclure qu'il n'y a rien à venir. */
        val PLUS_LOIN = listOf(1L, 3L)
        /** Jours à regarder après un jour vide pour trouver le prochain événement : un mois, puis un an. */
        val CHERCHER_LE_PROCHAIN = listOf(31L, 366L)
    }
}

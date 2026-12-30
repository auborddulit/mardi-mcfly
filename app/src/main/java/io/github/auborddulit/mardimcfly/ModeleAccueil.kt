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
import io.github.auborddulit.mardimcfly.calcul.aQuelqueChoseAVenir
import io.github.auborddulit.mardimcfly.calcul.accentLePlusProche
import io.github.auborddulit.mardimcfly.calcul.joursAgenda
import io.github.auborddulit.mardimcfly.donnees.LecteurAgendas
import io.github.auborddulit.mardimcfly.donnees.LectureImpossible
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId

/** Ce que la vue affiche d'un agenda : son nom, et l'accent du kit où il est rangé. */
data class AgendaAffiche(val nom: String, val accent: Accent)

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
        }
    }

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
                // Un jour de marge de chaque côté : les événements « Journée » sont rangés en temps universel.
                val occurrences = lecteur.occurrences(
                    debut.minusDays(1).atStartOfDay(zone).toInstant().toEpochMilli(),
                    fin.plusDays(2).atStartOfDay(zone).toInstant().toEpochMilli(),
                )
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

            val palette = Accent.entries.filter { it != Accent.SYSTEME }.map { it to couleurAccent(it, sombre = false).toArgb() }
            val affiches = agendas.associate { a ->
                a.id to AgendaAffiche(a.nom.ifBlank { a.compte }, accentLePlusProche(a.couleur, palette))
            }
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
    }
}

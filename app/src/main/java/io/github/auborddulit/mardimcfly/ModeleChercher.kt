package io.github.auborddulit.mardimcfly

import android.app.Application
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.auborddulit.mardimcfly.calcul.Fiche
import io.github.auborddulit.mardimcfly.calcul.Occurrence
import io.github.auborddulit.mardimcfly.calcul.Trouves
import io.github.auborddulit.mardimcfly.calcul.correspond
import io.github.auborddulit.mardimcfly.calcul.estAVenir
import io.github.auborddulit.mardimcfly.calcul.motsCherches
import io.github.auborddulit.mardimcfly.calcul.ranger
import io.github.auborddulit.mardimcfly.donnees.LecteurAgendas
import io.github.auborddulit.mardimcfly.donnees.LectureImpossible
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.ZoneId

/** Ce que l'écran « Chercher » doit montrer sous le champ. */
sealed interface EtatRecherche {
    /** Rien n'est écrit dans le champ (maquette 57). */
    data object Vide : EtatRecherche

    /** La première réponse n'est pas encore là : rien à affirmer. */
    data object EnCours : EtatRecherche

    data object AccesRefuse : EtatRecherche

    data object LectureRatee : EtatRecherche

    /** Les événements trouvés (maquettes 08, 58 et 59), ou aucun (maquette 17). */
    data class Pret(val trouves: Trouves, val agendas: Map<Long, AgendaAffiche>) : EtatRecherche
}

/**
 * Cherche dans les titres et les lieux des agendas affichés. Les événements sont lus une fois à
 * l'ouverture, puis relus s'ils changent ; rien de ce qui est cherché n'est gardé ni envoyé.
 */
class ModeleChercher(app: Application) : AndroidViewModel(app) {
    private val lecteur = LecteurAgendas(app)
    private val reglages = Reglages(app)

    var ouvert: Boolean by mutableStateOf(false)
        private set
    var saisie: String by mutableStateOf("")
        private set
    var etat: EtatRecherche by mutableStateOf(EtatRecherche.Vide)
        private set

    /** Ce qui est déjà lu dans le téléphone. Jeté dès qu'un agenda change. */
    private class Lu(val fiches: List<Fiche>, val agendas: Map<Long, AgendaAffiche>) {
        val passages = HashMap<Long, Occurrence>()
    }

    private var lu: Lu? = null
    private val uneLectureALaFois = Mutex()
    private var recherche: Job? = null
    private var surveille = false
    private val observateur = object : ContentObserver(Handler(Looper.getMainLooper())) {
        // Une synchronisation annonce beaucoup de changements d'un coup : on attend qu'elle se calme.
        override fun onChange(selfChange: Boolean) = recharger(attente = 400)
    }

    fun ouvrir() {
        ouvert = true
        surveiller()
        recharger()
    }

    fun fermer() {
        recherche?.cancel()
        nePlusSurveiller()
        ouvert = false
        saisie = ""
        etat = EtatRecherche.Vide
        lu = null
    }

    fun changer(texte: String) {
        saisie = texte
        // Une courte attente entre deux lettres : la liste ne change pas à chaque touche.
        chercher(attente = 150)
    }

    /** Relit le téléphone. À appeler au retour dans l'app et après une écriture. */
    fun recharger(attente: Long = 0) {
        if (!ouvert) return
        chercher(attente, relire = true)
    }

    private fun chercher(attente: Long, relire: Boolean = false) {
        // Noté tout de suite : une lettre tapée pendant l'attente ne doit pas faire oublier la relecture.
        if (relire) lu = null
        recherche?.cancel()
        val mots = motsCherches(saisie)
        if (mots.isEmpty()) etat = EtatRecherche.Vide
        else if (etat == EtatRecherche.Vide) etat = EtatRecherche.EnCours
        recherche = viewModelScope.launch {
            delay(attente)
            val dejaLu = lu
            val reponse = withContext(Dispatchers.IO) {
                uneLectureALaFois.withLock { repondre(dejaLu, mots) }
            }
            lu = reponse.second
            etat = reponse.first
        }
    }

    private fun repondre(dejaLu: Lu?, mots: List<String>): Pair<EtatRecherche, Lu?> {
        if (!lecteur.accesAccorde()) return EtatRecherche.AccesRefuse to null
        return try {
            val lu = dejaLu ?: Lu(
                lecteur.fiches(),
                lecteur.agendas().associate { a -> a.id to agendaAffiche(reglages, a.id, a.nom, a.compte, a.couleur) },
            )
            if (mots.isEmpty()) return EtatRecherche.Vide to lu
            val zone = ZoneId.systemDefault()
            val maintenant = System.currentTimeMillis()
            // Un passage déjà connu mais fini depuis : la série a peut-être un passage suivant.
            val aLire = lu.fiches.filter { it.repete && correspond(it.premier, mots) }.filter { f ->
                val connu = lu.passages[f.premier.idEvenement]
                connu == null || (!estAVenir(connu, maintenant, zone) && (f.dernier == null || f.dernier > maintenant))
            }
            if (aLire.isNotEmpty()) lu.passages.putAll(lecteur.passagesAMontrer(aLire, maintenant, zone))
            EtatRecherche.Pret(ranger(lu.fiches, mots, lu.passages.mapValues { listOf(it.value) }, maintenant, zone), lu.agendas) to lu
        } catch (e: SecurityException) {
            EtatRecherche.AccesRefuse to null
        } catch (e: LectureImpossible) {
            EtatRecherche.LectureRatee to null
        }
    }

    private fun surveiller() {
        if (surveille) return
        try {
            getApplication<Application>().contentResolver
                .registerContentObserver(CalendarContract.CONTENT_URI, true, observateur)
            surveille = true
        } catch (e: SecurityException) {
            // Sans l'accès, pas de surveillance : la lecture le dira.
        }
    }

    private fun nePlusSurveiller() {
        if (!surveille) return
        getApplication<Application>().contentResolver.unregisterContentObserver(observateur)
        surveille = false
    }

    override fun onCleared() = nePlusSurveiller()
}

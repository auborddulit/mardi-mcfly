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
import io.github.auborddulit.mardimcfly.calcul.Occurrence
import io.github.auborddulit.mardimcfly.calcul.Repetition
import io.github.auborddulit.mardimcfly.calcul.Portee
import io.github.auborddulit.mardimcfly.calcul.Serie
import io.github.auborddulit.mardimcfly.calcul.porteesPourSupprimer
import io.github.auborddulit.mardimcfly.calcul.lireRepetition
import io.github.auborddulit.mardimcfly.calcul.peutEtreModifie
import io.github.auborddulit.mardimcfly.donnees.EvenementLu
import io.github.auborddulit.mardimcfly.donnees.LecteurAgendas
import io.github.auborddulit.mardimcfly.donnees.LectureImpossible
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/** Ce que l'écran « Événement » montre d'un événement. */
data class DetailEvenement(
    /** Le passage affiché : ses heures, son titre, son lieu. */
    val occurrence: Occurrence,
    val note: String,
    /** La répétition, ou rien si l'événement ne se répète pas. */
    val repetition: Repetition?,
    val agenda: AgendaAffiche,
    val compte: String,
    val lectureSeule: Boolean,
    /** Les rappels, en minutes avant le début (négatif : après le début). */
    val rappels: List<Int>,
    /** Les invités : leur nom, ou leur adresse quand le nom manque. */
    val invites: List<String>,
    /**
     * Faux si le crayon n'a pas lieu d'être : agenda en lecture seule, ou événement organisé par
     * quelqu'un d'autre. Un événement organisé par un autre peut quand même être supprimé.
     */
    val modifiable: Boolean = !lectureSeule,
    /** Vrai si l'événement se répète, ou s'il est un passage modifié d'une série. */
    val serie: Boolean = repetition != null,
    /** Vrai si son agenda est rangé sur le téléphone seul, sans compte qui le synchronise. */
    val local: Boolean = false,
    /** Vrai si c'est un passage d'une série, déjà modifié à part : il se modifie et se supprime seul. */
    val exception: Boolean = false,
    /** La série dont c'est un passage, quand l'app sait écrire dedans. */
    val origine: Serie? = null,
) {
    /**
     * Les choix de la question « Supprimer cet événement ? » pour un événement répété (maquette
     * 49). Vide pour un événement simple ou un passage déjà modifié à part : ils se suppriment seuls.
     */
    val porteesDeSuppression: List<Portee>
        get() = when {
            !serie || exception -> emptyList()
            origine != null -> porteesPourSupprimer(origine)
            // Une série sans règle, faite de dates ajoutées ailleurs : l'app ne sait que tout supprimer.
            else -> listOf(Portee.TOUS)
        }
}

/** Ce que l'écran « Événement » doit montrer. */
sealed interface EtatDetail {
    /** Aucun événement n'est ouvert : l'accueil est à l'écran. */
    data object Ferme : EtatDetail

    /** L'événement est ouvert, sa lecture n'est pas finie. */
    data object Chargement : EtatDetail

    /** L'événement a été supprimé ou déplacé pendant qu'il était ouvert (maquette 29). */
    data object Introuvable : EtatDetail

    data class Pret(val detail: DetailEvenement) : EtatDetail
}

/** Lit un événement pour l'écran « Événement », et le relit quand les agendas changent. */
class ModeleDetail(app: Application) : AndroidViewModel(app) {
    private val lecteur = LecteurAgendas(app)
    private val reglages = Reglages(app)

    var etat: EtatDetail by mutableStateOf(EtatDetail.Ferme)
        private set

    /**
     * Vrai quand la lecture a échoué (accès retiré, téléphone qui ne répond pas) : l'écran s'est
     * refermé, et c'est l'accueil qui doit le dire. À remettre à faux avec [echecVu].
     */
    var echec: Boolean by mutableStateOf(false)
        private set

    private var ouvert: Occurrence? = null
    private var lecture: Job? = null
    private var surveille = false
    private val observateur = object : ContentObserver(Handler(Looper.getMainLooper())) {
        // Une synchronisation annonce beaucoup de changements d'un coup : on attend qu'elle se calme.
        override fun onChange(selfChange: Boolean) = recharger(attente = 400)
    }

    /** Ouvre l'événement de ce passage. Ce que la liste savait déjà s'affiche tout de suite. */
    fun ouvrir(o: Occurrence) {
        ouvert = o
        etat = EtatDetail.Chargement
        surveiller()
        recharger()
    }

    fun fermer() {
        lecture?.cancel()
        ouvert = null
        etat = EtatDetail.Ferme
        nePlusSurveiller()
    }

    fun echecVu() {
        echec = false
    }

    /** Relit l'événement ouvert. À appeler au retour dans l'app. */
    fun recharger(attente: Long = 0) {
        val o = ouvert ?: return
        lecture?.cancel()
        lecture = viewModelScope.launch {
            if (attente > 0) delay(attente)
            val lu = try {
                withContext(Dispatchers.IO) { lecteur.evenement(o.idEvenement, o.debut, o.fin) }
            } catch (e: SecurityException) {
                return@launch refermerSurEchec()
            } catch (e: LectureImpossible) {
                return@launch refermerSurEchec()
            }
            etat = if (lu == null) EtatDetail.Introuvable else EtatDetail.Pret(detail(lu))
        }
    }

    private fun refermerSurEchec() {
        fermer()
        echec = true
    }

    private fun detail(lu: EvenementLu): DetailEvenement {
        val zone = ZoneId.systemDefault()
        // Le jour du premier passage : en temps universel pour une « Journée », comme le téléphone le range.
        val premierJour = Instant.ofEpochMilli(lu.premierDebut).atZone(if (lu.journee) ZoneOffset.UTC else zone).toLocalDate()
        return DetailEvenement(
            occurrence = Occurrence(lu.id, lu.debut, lu.fin, lu.journee, lu.titre, lu.lieu, lu.idAgenda),
            note = lu.note,
            repetition = lireRepetition(lu.regle, lu.datesEnPlus, premierJour, zone),
            agenda = agendaAffiche(reglages, lu.idAgenda, lu.nomAgenda, lu.compte, lu.couleurAgenda),
            compte = lu.compte,
            lectureSeule = lu.lectureSeule,
            rappels = lu.rappels,
            invites = lu.invites.map { it.nom.ifBlank { it.adresse } }.filter { it.isNotBlank() },
            // Une série sans règle (faite de dates ajoutées ailleurs) : l'app ne sait pas écrire dedans.
            modifiable = peutEtreModifie(lu.lectureSeule, lu.invites.isNotEmpty(), lu.organisateur, lu.proprietaire, lu.invitesPeuventModifier) &&
                (!lu.serie || lu.exception || !lu.regle.isNullOrBlank()),
            serie = lu.serie,
            local = lu.local,
            exception = lu.exception,
            origine = lu.regle?.takeIf { it.isNotBlank() && !lu.exception }?.let { regle ->
                Serie(
                    regle = regle, premierDebut = lu.premierDebut, fuseau = lu.fuseau,
                    // Le téléphone garde la fin du dernier passage : son début est une durée plus tôt.
                    dernierDebut = lu.dernier?.let { it - (lu.fin - lu.debut) },
                    statut = lu.statut,
                    coupable = lu.datesEnPlus.isNullOrBlank() && !lu.exclusion,
                    aDesInvites = lu.invites.isNotEmpty(),
                )
            },
        )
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

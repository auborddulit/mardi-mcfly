package io.github.auborddulit.mardimcfly

import android.app.Application
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.auborddulit.mardimcfly.rappels.Rappels
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Ce qu'il faut faire après la question du téléphone « Autoriser Mardi McFly à t'envoyer des notifications ? ». */
enum class SuiteDeLaDemande {
    /** Oui ou non : la carte disparaît. */
    REPONDU,
    /** La question a été fermée sans réponse : la carte reste. */
    SANS_REPONSE,
    /** Le téléphone ne pose plus la question : ouvrir ses réglages, sinon le bouton ne ferait rien. */
    OUVRIR_LES_REGLAGES,
}

/**
 * Lit la réponse du téléphone. Il ne dit pas s'il a vraiment posé la question : un refus se reconnaît
 * à ce qu'une explication est alors permise ([expliquer]). [dejaSansReponse] : c'est la deuxième fois
 * qu'il ne se passe rien.
 */
internal fun suiteDeLaDemande(accorde: Boolean, expliquer: Boolean, dejaSansReponse: Boolean): SuiteDeLaDemande = when {
    accorde || expliquer -> SuiteDeLaDemande.REPONDU
    dejaSansReponse -> SuiteDeLaDemande.OUVRIR_LES_REGLAGES
    else -> SuiteDeLaDemande.SANS_REPONSE
}

/** Sait si les rappels peuvent s'afficher, pour la carte de l'accueil (maquette 16) et la ligne des réglages (maquettes 55 et 56). */
class ModeleRappels(app: Application) : AndroidViewModel(app) {
    private val reglages = Reglages(app)
    private val rappels = Rappels(app)
    private var lecture: Job? = null

    /** Vrai si le téléphone laisse l'app afficher ses rappels ; rien tant que ce n'est pas lu. */
    var autorises: Boolean? by mutableStateOf(null)
        private set

    /** Vrai s'il faut montrer la carte « Autorise les notifications pour recevoir tes rappels ». */
    var carte: Boolean by mutableStateOf(false)
        private set

    /** Vrai si le téléphone peut encore poser sa question. Avant Android 13, il n'en pose pas : les notifications sont permises d'office. */
    val peutDemander: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && autorises == false && !reglages.notificationsRepondues

    /** Relit tout, et affiche les rappels dont c'est l'heure. À appeler au retour dans l'app et quand les agendas changent. */
    fun actualiser() {
        lecture?.cancel()
        lecture = viewModelScope.launch {
            val oui = withContext(Dispatchers.IO) { rappels.autorises() }
            // Une fois autorisées puis coupées dans le téléphone, c'est un choix : la carte n'insiste pas.
            if (oui) reglages.notificationsRepondues = true
            autorises = oui
            carte = peutDemander && withContext(Dispatchers.IO) { rappels.unRappelAVenir() }
            withContext(Dispatchers.IO) { rappels.verifier() }
        }
    }

    /** Le téléphone a rendu sa réponse. Rend ce qu'il reste à faire. */
    fun reponse(accorde: Boolean, expliquer: Boolean): SuiteDeLaDemande {
        val suite = suiteDeLaDemande(accorde, expliquer, reglages.notificationsSansReponse)
        when (suite) {
            SuiteDeLaDemande.REPONDU -> {
                reglages.notificationsRepondues = true
                carte = false
            }
            SuiteDeLaDemande.SANS_REPONSE -> reglages.notificationsSansReponse = true
            SuiteDeLaDemande.OUVRIR_LES_REGLAGES -> Unit
        }
        actualiser()
        return suite
    }

    /** L'événement a été ouvert depuis sa notification : elle ne revient plus. */
    fun vu(idEvenement: Long, debut: Long) {
        viewModelScope.launch(Dispatchers.IO) { rappels.vu(idEvenement, debut) }
    }
}

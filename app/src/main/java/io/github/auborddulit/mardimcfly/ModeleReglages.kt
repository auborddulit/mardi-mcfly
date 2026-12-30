package io.github.auborddulit.mardimcfly

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.auborddulit.kit.Accent
import io.github.auborddulit.kit.ModeTheme
import io.github.auborddulit.mardimcfly.calcul.accentLePlusProche
import io.github.auborddulit.mardimcfly.donnees.Agenda
import io.github.auborddulit.mardimcfly.donnees.EcrivainAgendas
import io.github.auborddulit.mardimcfly.donnees.LecteurAgendas
import io.github.auborddulit.mardimcfly.donnees.LectureImpossible
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek

/** Un agenda dans l'écran « Agendas affichés ». */
data class AgendaRegle(
    val id: Long,
    val nom: String,
    /** L'accent où il est rangé (mode « De l'app »). */
    val accent: Accent,
    /** Sa couleur d'origine (mode « Des agendas »). */
    val couleur: Int,
    val affiche: Boolean,
    val lectureSeule: Boolean,
)

/** Les agendas d'un même compte. [compte] est vide pour ceux rangés sur le téléphone seul. */
data class CompteRegle(val compte: String, val agendas: List<AgendaRegle>)

/** Ce que « Agendas affichés » doit montrer. */
sealed interface EtatAgendas {
    /** La lecture n'est pas finie. */
    data object PasLus : EtatAgendas

    /** L'accès aux agendas n'est pas accordé (comme la maquette 11). */
    data object AccesRefuse : EtatAgendas

    /** Le téléphone n'a pas répondu (comme la maquette 22). */
    data object LectureRatee : EtatAgendas

    /** Les agendas, rangés par compte. Une liste vide : le téléphone n'a aucun agenda (comme la maquette 13). */
    data class Lus(val comptes: List<CompteRegle>) : EtatAgendas {
        val total: Int get() = comptes.sumOf { it.agendas.size }
        val affiches: Int get() = comptes.sumOf { c -> c.agendas.count { it.affiche } }
    }
}

/** Range les agendas par compte, dans l'ordre où le téléphone les donne ; ceux du téléphone seul en dernier. */
internal fun rangerParCompte(agendas: List<Agenda>, accent: (Agenda) -> Accent): List<CompteRegle> {
    fun regle(a: Agenda) = AgendaRegle(a.id, a.nom.ifBlank { a.compte }, accent(a), a.couleur, a.affiche, a.lectureSeule)
    val comptes = agendas.filter { !it.local }.groupBy { it.compte }.map { (compte, liste) -> CompteRegle(compte, liste.map(::regle)) }
    val locaux = agendas.filter { it.local }.map(::regle)
    return if (locaux.isEmpty()) comptes else comptes + CompteRegle("", locaux)
}

/**
 * Les réglages de l'app pour les écrans : ils s'appliquent tout de suite, sans bouton
 * « Enregistrer ». Il lit aussi les agendas du téléphone pour « Agendas affichés ».
 */
class ModeleReglages(app: Application) : AndroidViewModel(app) {
    private val reglages = Reglages(app)
    private val lecteur = LecteurAgendas(app)
    private val ecrivain = EcrivainAgendas(app)

    var theme: ModeTheme by mutableStateOf(reglages.theme)
        private set
    var accent: Accent by mutableStateOf(reglages.accent)
        private set
    var couleursDesAgendas: Boolean by mutableStateOf(reglages.couleursDesAgendas)
        private set
    var premierJour: DayOfWeek by mutableStateOf(reglages.premierJour)
        private set

    /** Les agendas du téléphone, rangés par compte, ou la raison pour laquelle ils ne sont pas là. */
    var agendas: EtatAgendas by mutableStateOf(EtatAgendas.PasLus)
        private set

    /** Vrai quand un changement n'a pas pu être écrit dans le téléphone : l'écran doit le dire. */
    var echecDEcriture: Boolean by mutableStateOf(false)
        private set

    /** Change à chaque réglage qui modifie ce que l'accueil affiche : l'accueil doit alors relire. */
    var changements: Int by mutableIntStateOf(0)
        private set

    fun choisirLeTheme(valeur: ModeTheme) {
        reglages.theme = valeur
        theme = valeur
    }

    fun choisirLAccent(valeur: Accent) {
        reglages.accent = valeur
        accent = valeur
    }

    fun choisirLesCouleurs(desAgendas: Boolean) {
        reglages.couleursDesAgendas = desAgendas
        couleursDesAgendas = desAgendas
        changements++
    }

    fun choisirLePremierJour(jour: DayOfWeek) {
        reglages.premierJour = jour
        premierJour = jour
        changements++
    }

    /** Lit les agendas du téléphone. À appeler à l'ouverture des réglages et au retour dans l'app. */
    fun lireLesAgendas() {
        viewModelScope.launch { agendas = lire() }
    }

    /** Range l'agenda [id] dans un autre accent. Ce choix reste dans l'app : rien n'est écrit dans le téléphone. */
    fun choisirLAccentDeLAgenda(id: Long, valeur: Accent) {
        reglages.choisirLAccentDeLAgenda(id, valeur)
        (agendas as? EtatAgendas.Lus)?.let { lus ->
            agendas = EtatAgendas.Lus(lus.comptes.map { c -> c.copy(agendas = c.agendas.map { if (it.id == id) it.copy(accent = valeur) else it }) })
        }
        changements++
    }

    /**
     * Affiche ou cache l'agenda [id]. C'est la case « affiché » du téléphone, commune à toutes les
     * apps de calendrier. Si le téléphone refuse, [echecDEcriture] passe à vrai et l'interrupteur
     * reprend la position que le téléphone donne.
     */
    fun afficher(id: Long, oui: Boolean) {
        viewModelScope.launch {
            val ecrit = withContext(Dispatchers.IO) { ecrivain.afficher(id, oui) }
            if (!ecrit) echecDEcriture = true
            agendas = lire()
            changements++
        }
    }

    fun echecVu() {
        echecDEcriture = false
    }

    private suspend fun lire(): EtatAgendas = withContext(Dispatchers.IO) {
        try {
            if (!lecteur.accesAccorde()) return@withContext EtatAgendas.AccesRefuse
            val palette = paletteDesAccents()
            EtatAgendas.Lus(
                rangerParCompte(lecteur.agendas()) { a -> reglages.accentDeLAgenda(a.id) ?: accentLePlusProche(a.couleur, palette) },
            )
        } catch (e: SecurityException) {
            EtatAgendas.AccesRefuse
        } catch (e: LectureImpossible) {
            EtatAgendas.LectureRatee
        }
    }
}

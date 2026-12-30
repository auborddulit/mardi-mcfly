package io.github.auborddulit.mardimcfly

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.auborddulit.mardimcfly.calcul.Occurrence
import io.github.auborddulit.mardimcfly.calcul.Saisie
import io.github.auborddulit.mardimcfly.calcul.aEcrire
import io.github.auborddulit.mardimcfly.calcul.nouvelleSaisie
import io.github.auborddulit.mardimcfly.calcul.saisieDepuis
import io.github.auborddulit.mardimcfly.donnees.Agenda
import io.github.auborddulit.mardimcfly.donnees.EcrivainAgendas
import io.github.auborddulit.mardimcfly.donnees.LecteurAgendas
import io.github.auborddulit.mardimcfly.donnees.LectureImpossible
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/** Le formulaire ouvert à l'écran (maquettes 07 et 35). */
data class FormulaireOuvert(
    /** Le numéro de l'événement modifié, ou rien pour un nouvel événement. */
    val idEvenement: Long?,
    val saisie: Saisie,
    /** Ce que le formulaire contenait à l'ouverture : sert à savoir si quelque chose a été saisi. */
    val depart: Saisie,
    /** Les agendas où l'on peut écrire, rangés par compte. Vide quand on modifie : un événement ne change pas d'agenda. */
    val agendas: List<CompteRegle>,
    /** L'agenda de l'événement modifié, tel qu'il s'affiche. */
    val agendaFixe: AgendaAffiche? = null,
    /** Vrai pendant l'écriture : « Enregistrer » ne se touche pas deux fois. */
    val enCours: Boolean = false,
    /** Vrai pour un événement dupliqué : il est déjà rempli, le quitter sans enregistrer pose la question. */
    val dejaRempli: Boolean = false,
) {
    val modification: Boolean get() = idEvenement != null

    /** Vrai s'il y a quelque chose à perdre en quittant (maquette 43). */
    val change: Boolean get() = dejaRempli || saisie != depart
}

/** Ce que l'app annonce par un bandeau après une écriture, ou quand elle n'a pas pu la faire. */
sealed interface Annonce {
    /** L'événement est écrit et relu. [cree] : c'est un nouvel événement, à montrer le [jour] dit. */
    data class Enregistre(val occurrence: Occurrence, val jour: LocalDate, val cree: Boolean) : Annonce
    data object Supprime : Annonce
    data object PasEnregistre : Annonce
    data object PasSupprime : Annonce

    /** Aucun agenda affiché n'accepte de nouveaux événements. */
    data object AucunAgendaOuEcrire : Annonce
}

/** Les agendas proposés pour un nouvel événement : ceux qui sont affichés et où l'on peut écrire. */
internal fun agendasOuEcrire(agendas: List<Agenda>): List<Agenda> = agendas.filter { it.affiche && !it.lectureSeule }

/** L'agenda proposé d'office : le [dernier] utilisé s'il est toujours là, sinon le premier de la liste. */
internal fun agendaDOffice(agendas: List<Agenda>, dernier: Long?, souhaite: Long? = null): Long? =
    (agendas.firstOrNull { it.id == souhaite } ?: agendas.firstOrNull { it.id == dernier } ?: agendas.firstOrNull())?.id

/**
 * Ouvre le formulaire d'un événement, l'enregistre et supprime un événement. Chaque écriture est
 * relue ; un échec est annoncé, et le formulaire reste ouvert avec ce qui a été saisi.
 */
class ModeleFormulaire(app: Application) : AndroidViewModel(app) {
    private val lecteur = LecteurAgendas(app)
    private val ecrivain = EcrivainAgendas(app)
    private val reglages = Reglages(app)

    var ouvert: FormulaireOuvert? by mutableStateOf(null)
        private set

    var annonce: Annonce? by mutableStateOf(null)
        private set

    fun annonceVue() {
        annonce = null
    }

    /** « + Ajouter » et l'appui long sur la mini-grille : un nouvel événement le [jour] dit, à l'[heure] touchée s'il y en a une. */
    fun nouveau(jour: LocalDate, heure: LocalTime?, maintenant: LocalDateTime) =
        ouvrirNouveau(souhaite = null) { nouvelleSaisie(jour, heure, maintenant, it) }

    /** « Dupliquer » : un nouvel événement rempli comme [detail]. Ni ses invités ni sa répétition ne sont copiés. */
    fun dupliquer(detail: DetailEvenement, zone: ZoneId = ZoneId.systemDefault()) = ouvrirNouveau(souhaite = detail.occurrence.idAgenda) { agenda ->
        val o = detail.occurrence
        saisieDepuis(o.titre, o.lieu, detail.note, o.journee, o.debut, o.fin, agenda, detail.rappels, zone)
    }

    private fun ouvrirNouveau(souhaite: Long?, saisie: (Long) -> Saisie) {
        viewModelScope.launch {
            val agendas = try {
                withContext(Dispatchers.IO) { agendasOuEcrire(lecteur.agendas()) }
            } catch (e: SecurityException) {
                emptyList()
            } catch (e: LectureImpossible) {
                emptyList()
            }
            val agenda = agendaDOffice(agendas, reglages.dernierAgenda, souhaite)
            if (agenda == null) {
                annonce = Annonce.AucunAgendaOuEcrire
                return@launch
            }
            val depart = saisie(agenda)
            val ranges = rangerParCompte(agendas) { agendaAffiche(reglages, it.id, it.nom, it.compte, it.couleur).accent }
            ouvert = FormulaireOuvert(null, depart, depart, ranges, dejaRempli = souhaite != null)
        }
    }

    /** Le crayon : le formulaire rempli avec [detail]. Sans effet sur un événement qui ne peut pas être modifié. */
    fun modifier(detail: DetailEvenement, zone: ZoneId = ZoneId.systemDefault()) {
        if (!detail.modifiable || detail.serie) return
        val o = detail.occurrence
        val depart = saisieDepuis(o.titre, o.lieu, detail.note, o.journee, o.debut, o.fin, o.idAgenda, detail.rappels, zone)
        ouvert = FormulaireOuvert(o.idEvenement, depart, depart, emptyList(), detail.agenda)
    }

    fun changer(saisie: Saisie) {
        val f = ouvert ?: return
        // Un événement ne change pas d'agenda : quoi que dise l'écran, celui d'origine est gardé.
        if (!f.enCours) ouvert = f.copy(saisie = if (f.modification) saisie.copy(idAgenda = f.depart.idAgenda) else saisie)
    }

    fun fermer() {
        if (ouvert?.enCours != true) ouvert = null
    }

    /** « Enregistrer » : écrit, relit, puis ferme et annonce. En cas d'échec, le formulaire reste ouvert. */
    fun enregistrer(zone: ZoneId = ZoneId.systemDefault()) {
        val f = ouvert ?: return
        if (f.enCours || f.saisie.finAvantDebut) return
        ouvert = f.copy(enCours = true)
        val apres = f.saisie.aEcrire(zone)
        viewModelScope.launch {
            val id = withContext(Dispatchers.IO) {
                if (f.idEvenement == null) {
                    ecrivain.creer(apres)
                } else {
                    f.idEvenement.takeIf { ecrivain.modifier(it, f.depart.aEcrire(zone), apres) }
                }
            }
            if (id == null) {
                ouvert = f.copy(enCours = false)
                annonce = Annonce.PasEnregistre
            } else {
                if (f.idEvenement == null) reglages.dernierAgenda = apres.idAgenda
                ouvert = null
                annonce = Annonce.Enregistre(
                    Occurrence(id, apres.debut, apres.fin, apres.journee, apres.titre, apres.lieu, apres.idAgenda),
                    jour = f.saisie.debut.toLocalDate(), cree = f.idEvenement == null,
                )
            }
        }
    }

    /**
     * Supprime l'événement de [detail], après la question « Supprimer cet événement ? » posée par
     * l'écran. Sans effet dans un agenda en lecture seule : il reste en lecture seule.
     */
    fun supprimer(detail: DetailEvenement) {
        if (detail.lectureSeule || detail.serie) return
        viewModelScope.launch {
            val fait = withContext(Dispatchers.IO) { ecrivain.supprimer(detail.occurrence.idEvenement) }
            annonce = if (fait) Annonce.Supprime else Annonce.PasSupprime
        }
    }
}

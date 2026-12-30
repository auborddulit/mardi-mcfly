package io.github.auborddulit.mardimcfly

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.auborddulit.mardimcfly.calcul.AEcrire
import io.github.auborddulit.mardimcfly.calcul.Occurrence
import io.github.auborddulit.mardimcfly.calcul.Portee
import io.github.auborddulit.mardimcfly.calcul.Repetition
import io.github.auborddulit.mardimcfly.calcul.Serie
import io.github.auborddulit.mardimcfly.calcul.modifiableIci
import io.github.auborddulit.mardimcfly.calcul.porteesPourEnregistrer
import io.github.auborddulit.mardimcfly.calcul.regleDeLaSuite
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
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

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
    /** La série dont l'événement modifié est un passage : « Enregistrer » demande pour lesquels (maquette 48). */
    val origine: Serie? = null,
    /**
     * Une répétition que le formulaire montre sans la laisser changer (maquette 50) : créée dans
     * une autre app et trop particulière, ou celle de la série d'un passage déjà modifié à part.
     */
    val repetitionFixe: Repetition? = null,
    /** Vrai si l'événement modifié est un passage d'une série, déjà modifié à part : il se modifie seul. */
    val passageAPart: Boolean = false,
) {
    val modification: Boolean get() = idEvenement != null

    /** Vrai s'il y a quelque chose à perdre en quittant (maquette 43). */
    val change: Boolean get() = dejaRempli || saisie != depart

    /** Ce que le formulaire contenait à l'ouverture, et ce qu'il contient, tels qu'ils s'écrivent. */
    internal fun avant(zone: ZoneId): AEcrire = depart.aEcrire(zone, regleGardee)
    internal fun apres(zone: ZoneId): AEcrire = saisie.aEcrire(zone, regleGardee)
    private val regleGardee: String? get() = origine?.regle?.takeIf { repetitionFixe != null }

    /**
     * La règle du nouvel événement de « Celui-ci et les suivants ». Si la répétition n'a pas été
     * touchée, c'est celle de la série ; un nombre de fois y devient une date, décalée comme le
     * passage. Le second terme dit si cette règle est connue.
     */
    internal fun regleDeSuite(zone: ZoneId): Pair<String?, Boolean> {
        val serie = origine ?: return null to false
        val avant = avant(zone)
        val apres = apres(zone)
        if (apres.regle != avant.regle) return apres.regle to true
        fun jour(instant: Long, journee: Boolean) = Instant.ofEpochMilli(instant).atZone(if (journee) ZoneOffset.UTC else zone).toLocalDate()
        val decalage = ChronoUnit.DAYS.between(jour(avant.debut, avant.journee), jour(apres.debut, apres.journee))
        val dernier = serie.dernierDebut?.let { jour(it, avant.journee).plusDays(decalage) }
        val regle = regleDeLaSuite(serie.regle, dernier, apres.journee, zone)
        return regle to (regle != null)
    }

    /** Les choix de la boîte « Enregistrer pour… ». Vide si l'événement ne fait pas partie d'une série. */
    fun portees(zone: ZoneId): List<Portee> {
        val serie = origine ?: return emptyList()
        return porteesPourEnregistrer(
            serie, repetitionChangee = saisie.repetition != depart.repetition, journeeChangee = saisie.journee != depart.journee,
            suiteConnue = regleDeSuite(zone).second,
        )
    }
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
        if (!detail.modifiable) return
        // Une série où l'app ne sait pas écrire (sans règle, faite de dates ajoutées) ne s'ouvre pas.
        if (detail.serie && !detail.exception && detail.origine == null) return
        val o = detail.occurrence
        val jour = Instant.ofEpochMilli(o.debut).atZone(if (o.journee) ZoneOffset.UTC else zone).toLocalDate()
        // La répétition se change ici si l'écran « Personnaliser » sait la montrer, et jamais depuis un passage déjà modifié à part.
        val choisie = (detail.repetition as? Repetition.Simple)?.takeIf { !detail.exception && it.modifiableIci(jour) }
        val depart = saisieDepuis(o.titre, o.lieu, detail.note, o.journee, o.debut, o.fin, o.idAgenda, detail.rappels, zone, choisie)
        ouvert = FormulaireOuvert(
            o.idEvenement, depart, depart, emptyList(), detail.agenda,
            origine = detail.origine,
            repetitionFixe = if (choisie != null) null else detail.repetition ?: Repetition.Particuliere.takeIf { detail.exception },
            passageAPart = detail.exception,
        )
    }

    fun changer(saisie: Saisie) {
        val f = ouvert ?: return
        if (f.enCours) return
        // Un événement ne change pas d'agenda : quoi que dise l'écran, celui d'origine est gardé.
        val agenda = if (f.modification) f.depart.idAgenda else saisie.idAgenda
        // Une répétition que le formulaire ne sait pas changer reste telle quelle.
        ouvert = f.copy(saisie = saisie.copy(idAgenda = agenda, repetition = saisie.repetition.takeIf { f.repetitionFixe == null }))
    }

    fun fermer() {
        if (ouvert?.enCours != true) ouvert = null
    }

    /**
     * « Enregistrer » : écrit, relit, puis ferme et annonce. En cas d'échec, le formulaire reste
     * ouvert. Pour un événement répété, [portee] dit pour lesquels (maquette 48) : sans réponse,
     * rien n'est écrit, sauf si rien n'a été changé.
     */
    fun enregistrer(zone: ZoneId = ZoneId.systemDefault(), portee: Portee? = null) {
        val f = ouvert ?: return
        if (f.enCours || f.saisie.finAvantDebut || f.saisie.repetitionFinieAvantDebut) return
        val serie = f.origine
        val pour = when {
            serie == null -> null
            f.saisie == f.depart -> Portee.TOUS
            else -> portee?.takeIf { it in f.portees(zone) } ?: return
        }
        ouvert = f.copy(enCours = true)
        val avant = f.avant(zone)
        val apres = f.apres(zone)
        viewModelScope.launch {
            val id = withContext(Dispatchers.IO) {
                when {
                    f.idEvenement == null -> ecrivain.creer(apres)
                    serie == null -> f.idEvenement.takeIf { ecrivain.modifier(it, avant, apres) }
                    pour == Portee.SEUL -> ecrivain.modifierCePassage(f.idEvenement, avant, apres, serie.statut)
                    // Depuis le premier passage, « les suivants », c'est toute la série.
                    pour == Portee.SUIVANTS && avant.debut > serie.premierDebut ->
                        ecrivain.modifierLaSuite(f.idEvenement, serie, avant.debut, avant.journee, apres.copy(regle = f.regleDeSuite(zone).first))
                    else -> f.idEvenement.takeIf { ecrivain.modifierLaSerie(it, serie, avant, apres) }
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
     * l'écran. Sans effet dans un agenda en lecture seule : il reste en lecture seule. Pour un
     * événement répété, [portee] dit lesquels (maquette 49) : sans réponse, rien n'est supprimé.
     */
    fun supprimer(detail: DetailEvenement, portee: Portee? = null) {
        if (detail.lectureSeule) return
        val o = detail.occurrence
        val possibles = detail.porteesDeSuppression
        val pour = if (possibles.isEmpty()) null else portee?.takeIf { it in possibles } ?: return
        viewModelScope.launch {
            val fait = withContext(Dispatchers.IO) {
                val serie = detail.origine
                when {
                    // Un passage déjà modifié à part : annulé, pour que le passage d'origine ne revienne pas.
                    detail.exception -> ecrivain.annuler(o.idEvenement)
                    pour == Portee.SEUL && serie != null -> ecrivain.supprimerCePassage(o.idEvenement, o.debut)
                    pour == Portee.SUIVANTS && serie != null -> ecrivain.supprimerLaSuite(o.idEvenement, serie, o.debut, o.journee)
                    else -> ecrivain.supprimer(o.idEvenement)
                }
            }
            annonce = if (fait) Annonce.Supprime else Annonce.PasSupprime
        }
    }
}

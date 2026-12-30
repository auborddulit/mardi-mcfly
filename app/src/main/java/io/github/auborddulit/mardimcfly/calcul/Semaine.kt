package io.github.auborddulit.mardimcfly.calcul

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.time.temporal.IsoFields

// Les calculs de la vue Semaine : du code sans écran, couvert par des tests (SemaineTest).

const val MINUTES_PAR_JOUR = 24 * 60

/** Un bloc ne se dessine jamais plus court qu'une demi-heure : il doit rester visible. */
const val BLOC_MINIMUM = 30

/** Le premier jour de la semaine qui contient [jour] : le lundi, ou le dimanche selon [premier]. */
fun premierJourDeLaSemaine(jour: LocalDate, premier: DayOfWeek = DayOfWeek.MONDAY): LocalDate =
    jour.with(TemporalAdjusters.previousOrSame(premier))

/**
 * Le numéro de la semaine qui commence le [premierJour] : le numéro habituel en Europe, où la
 * semaine 1 est celle qui contient le premier jeudi de l'année. Une semaine qui commence le
 * dimanche porte le numéro de son lundi : du lundi au samedi, c'est le même que dans un agenda
 * papier. Le calcul regarde donc le quatrième jour de la semaine (un jeudi ou un mercredi).
 */
fun numeroDeSemaine(premierJour: LocalDate): Int =
    premierJour.plusDays(3).get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)

/**
 * La part d'un événement à heures qui tombe un jour donné, en minutes depuis minuit.
 * [commenceAvant] : l'événement a commencé un jour d'avant, cette part part de minuit.
 * [finitApres] : il continue le lendemain, cette part va jusqu'à minuit.
 */
data class PartHoraire(
    val occurrence: Occurrence,
    val debut: Int,
    val fin: Int,
    val commenceAvant: Boolean = false,
    val finitApres: Boolean = false,
)

/**
 * La part de [o] qui tombe le [jour], ou rien : un événement « Journée » n'a pas d'heures, et un
 * événement qui finit à minuit pile ne déborde pas sur le jour suivant.
 */
fun partHoraire(o: Occurrence, zone: ZoneId, jour: LocalDate): PartHoraire? {
    if (o.journee) return null
    val e = etendue(o, zone)
    if (jour < e.premierJour || jour > e.dernierJour) return null
    val debut = if (jour == e.premierJour) e.heureDebut!!.toSecondOfDay() / 60 else 0
    val fin = if (jour == e.dernierJour) {
        val minutes = e.heureFin!!.toSecondOfDay() / 60
        // Minuit en heure de fin, c'est la fin de ce jour-ci, sauf pour un événement sans durée.
        if (minutes == 0 && o.fin > o.debut) MINUTES_PAR_JOUR else minutes
    } else {
        MINUTES_PAR_JOUR
    }
    return PartHoraire(o, debut, maxOf(fin, debut), commenceAvant = jour > e.premierJour, finitApres = jour < e.dernierJour)
}

/**
 * Un bloc de la mini-grille : de [debut] à [fin] (minutes depuis minuit, telles qu'on les
 * dessine), dans la [colonne] numéro tant parmi [colonnes] quand plusieurs événements se
 * chevauchent.
 */
data class BlocSemaine(
    val occurrence: Occurrence,
    val debut: Int,
    val fin: Int,
    val colonne: Int,
    val colonnes: Int,
    val commenceAvant: Boolean = false,
    val finitApres: Boolean = false,
)

/**
 * Range les événements d'un jour dans la grille. Deux événements en même temps sont côte à côte ;
 * tous ceux qui se touchent de proche en proche partagent la largeur en autant de colonnes qu'il
 * en faut. Un événement très court est dessiné sur une demi-heure.
 */
fun placerLesBlocs(parts: List<PartHoraire>): List<BlocSemaine> {
    class Dessin(val part: PartHoraire, val debut: Int, val fin: Int, var colonne: Int = 0)

    val dessins = parts.map { p ->
        val debut = minOf(p.debut, MINUTES_PAR_JOUR - BLOC_MINIMUM)
        Dessin(p, debut, minOf(maxOf(p.fin, debut + BLOC_MINIMUM), MINUTES_PAR_JOUR))
    }.sortedWith(
        compareBy<Dessin> { it.debut }.thenByDescending { it.fin }
            .thenBy { it.part.occurrence.titre.lowercase() }.thenBy { it.part.occurrence.idEvenement },
    )

    val resultat = ArrayList<BlocSemaine>(dessins.size)
    val groupe = ArrayList<Dessin>()
    var finDuGroupe = 0
    fun fermerLeGroupe() {
        val colonnes = (groupe.maxOfOrNull { it.colonne } ?: 0) + 1
        groupe.mapTo(resultat) {
            BlocSemaine(it.part.occurrence, it.debut, it.fin, it.colonne, colonnes, it.part.commenceAvant, it.part.finitApres)
        }
        groupe.clear()
    }
    for (d in dessins) {
        if (groupe.isNotEmpty() && d.debut >= finDuGroupe) fermerLeGroupe()
        // La première colonne libre : celle qu'aucun bloc encore en cours n'occupe.
        val prises = groupe.filter { it.fin > d.debut }.map { it.colonne }.toSet()
        d.colonne = generateSequence(0) { it + 1 }.first { it !in prises }
        finDuGroupe = if (groupe.isEmpty()) d.fin else maxOf(finDuGroupe, d.fin)
        groupe.add(d)
    }
    if (groupe.isNotEmpty()) fermerLeGroupe()
    return resultat
}

/** Les heures que montre la grille : de [debut] h à [fin] h. */
data class PlageHoraire(val debut: Int, val fin: Int) {
    val heures: Int get() = fin - debut
}

/**
 * L'heure touchée dans la grille, arrondie à la demi-heure la plus proche. [hauteur] va de 0, le
 * haut de la grille, à 1, le bas. Le résultat reste dans la journée : au plus tard 23:30.
 */
fun PlageHoraire.heureTouchee(hauteur: Float): LocalTime {
    val minutes = debut * 60 + hauteur.coerceIn(0f, 1f) * heures * 60
    val demiHeures = (minutes / 30f + 0.5f).toInt().coerceIn(0, 47)
    return LocalTime.of(demiHeures / 2, demiHeures % 2 * 30)
}

const val GRILLE_DEBUT = 8
const val GRILLE_FIN = 20

/**
 * La grille montre 8 h – 20 h, et s'étire juste ce qu'il faut quand un bloc de la semaine
 * dépasse. Elle commence et finit toujours sur une heure paire, pour garder une étiquette
 * toutes les deux heures.
 *
 * Ce qui compte, ce sont les vraies heures de début et de fin des événements. Le minuit où un
 * événement de plusieurs jours est coupé n'étire rien : un train de nuit de 22:00 à 07:30 demande
 * à voir la fin de soirée et le matin jusqu'à 07:30, pas toute la nuit.
 */
fun plageHoraire(blocs: Collection<BlocSemaine>): PlageHoraire {
    // Le moment le plus tôt à montrer : le début d'un bloc, ou la dernière minute d'un bloc venu de la veille.
    val plusTot = blocs.mapNotNull { if (!it.commenceAvant) it.debut else if (!it.finitApres) it.fin - 1 else null }.minOrNull()
    // Le moment le plus tard : la fin d'un bloc, ou la première minute d'un bloc qui continue le lendemain.
    val plusTard = blocs.mapNotNull { if (!it.finitApres) it.fin else if (!it.commenceAvant) it.debut + 1 else null }.maxOrNull()
    val debut = minOf(GRILLE_DEBUT, (plusTot ?: GRILLE_DEBUT * 60) / 120 * 2)
    val fin = maxOf(GRILLE_FIN, ((plusTard ?: GRILLE_FIN * 60) + 119) / 120 * 2)
    return PlageHoraire(debut, fin)
}

/** Les événements « Journée » qui couvrent le [jour], dans un ordre qui ne change pas d'un jour à l'autre. */
fun journeesDuJour(occurrences: List<Occurrence>, zone: ZoneId, jour: LocalDate): List<Occurrence> =
    occurrences.filter { o ->
        o.journee && etendue(o, zone).let { jour >= it.premierJour && jour <= it.dernierJour }
    }.sortedWith(compareBy<Occurrence> { it.debut }.thenByDescending { it.fin }.thenBy { it.titre.lowercase() }.thenBy { it.idEvenement })

/** Un jour de la vue Semaine. */
data class JourSemaine(
    val jour: LocalDate,
    /** La liste du jour, comme dans la vue Agenda. */
    val lignes: List<LigneAgenda>,
    /** Les blocs de la mini-grille. */
    val blocs: List<BlocSemaine>,
    /** Les événements « Journée » : un trait de couleur chacun, sous la date. */
    val journees: List<Occurrence>,
    /** Le temps occupé par les événements à heures, en minutes (deux événements en même temps comptent deux fois). */
    val minutes: Int,
)

/** Une semaine entière : ses sept jours et les heures de sa grille. */
data class Semaine(
    val premierJour: LocalDate,
    val numero: Int,
    val jours: List<JourSemaine>,
    val heures: PlageHoraire,
) {
    fun jour(jour: LocalDate): JourSemaine? = jours.firstOrNull { it.jour == jour }
}

/** La semaine de sept jours qui commence le [premierJour], à partir des événements lus. */
fun semaine(occurrences: List<Occurrence>, zone: ZoneId, premierJour: LocalDate): Semaine {
    val dernierJour = premierJour.plusDays(6)
    val listes = joursAgenda(occurrences, zone, premierJour, premierJour, dernierJour).associateBy { it.jour }
    val jours = (0L..6L).map { rang ->
        val jour = premierJour.plusDays(rang)
        val parts = occurrences.mapNotNull { partHoraire(it, zone, jour) }
        JourSemaine(
            jour = jour,
            lignes = listes[jour]?.lignes.orEmpty(),
            blocs = placerLesBlocs(parts),
            journees = journeesDuJour(occurrences, zone, jour),
            minutes = parts.sumOf { it.fin - it.debut },
        )
    }
    return Semaine(premierJour, numeroDeSemaine(premierJour), jours, plageHoraire(jours.flatMap { it.blocs }))
}

/**
 * Le prochain événement après le jour [apres], cherché jusqu'au jour [jusquA] compris :
 * la première ligne du premier jour qui en a une. Rien s'il n'y en a pas.
 */
fun prochaineLigne(occurrences: List<Occurrence>, zone: ZoneId, apres: LocalDate, jusquA: LocalDate): LigneAgenda? =
    joursAgenda(occurrences, zone, apres, apres.plusDays(1), jusquA)
        .firstOrNull { it.lignes.isNotEmpty() }?.lignes?.first()

package io.github.auborddulit.mardimcfly.calcul

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

// Les calculs de la vue Mois : du code sans écran, couvert par des tests (MoisTest).

/** Le plus grand nombre de points de couleur sous un jour. */
const val POINTS_AU_PLUS = 4

/** Le plus grand nombre de titres écrits sous un jour de la semaine dépliée ; le reste devient « +1 ». */
const val TITRES_AU_PLUS = 3

/**
 * Les semaines qu'il faut pour montrer le [mois] en entier : le premier jour de chacune.
 * La première et la dernière débordent souvent sur les mois voisins. Il y en a 4, 5 ou 6.
 */
fun semainesDuMois(mois: YearMonth, premier: DayOfWeek = DayOfWeek.MONDAY): List<LocalDate> {
    val dernierJour = mois.atEndOfMonth()
    return generateSequence(premierJourDeLaSemaine(mois.atDay(1), premier)) { it.plusWeeks(1) }
        .takeWhile { it <= dernierJour }
        .toList()
}

/**
 * Les points de couleur d'un jour : un par événement, dans l'ordre de la liste du jour, et pas
 * plus de [POINTS_AU_PLUS]. Rend l'agenda de chaque point : c'est lui qui donne la couleur.
 */
fun pointsDuJour(lignes: List<LigneAgenda>): List<Long> =
    lignes.take(POINTS_AU_PLUS).map { it.occurrence.idAgenda }

/** Les titres d'un jour de la semaine dépliée : les premiers de la liste, et combien il en reste (« +1 »). */
data class TitresDuJour(val lignes: List<LigneAgenda>, val reste: Int)

fun titresDuJour(lignes: List<LigneAgenda>): TitresDuJour =
    TitresDuJour(lignes.take(TITRES_AU_PLUS), maxOf(lignes.size - TITRES_AU_PLUS, 0))

/**
 * Le jour à choisir quand on passe au [mois] : le même numéro que [jour], ou le dernier jour du
 * mois s'il est plus court (du 31 mars au 30 avril).
 */
fun memeJourDuMois(jour: LocalDate, mois: YearMonth): LocalDate =
    mois.atDay(minOf(jour.dayOfMonth, mois.lengthOfMonth()))

/** Un jour de la grille du mois. [dansLeMois] est faux pour les jours des mois voisins, écrits en gris. */
data class JourMois(val jour: LocalDate, val lignes: List<LigneAgenda>, val dansLeMois: Boolean)

/** Un mois entier : ses semaines de sept jours, de haut en bas. */
data class Mois(val mois: YearMonth, val semaines: List<List<JourMois>>) {
    fun jour(jour: LocalDate): JourMois? = semaines.firstNotNullOfOrNull { s -> s.firstOrNull { it.jour == jour } }
}

/** Le premier et le dernier jour de la grille du [mois], débordements compris. */
fun bornesDuMois(mois: YearMonth, premier: DayOfWeek = DayOfWeek.MONDAY): Pair<LocalDate, LocalDate> {
    val semaines = semainesDuMois(mois, premier)
    return semaines.first() to semaines.last().plusDays(6)
}

/** La grille du [mois] à partir des événements lus. */
fun mois(occurrences: List<Occurrence>, zone: ZoneId, mois: YearMonth, premier: DayOfWeek = DayOfWeek.MONDAY): Mois {
    val (du, au) = bornesDuMois(mois, premier)
    val listes = joursAgenda(occurrences, zone, du, du, au).associateBy { it.jour }
    val semaines = semainesDuMois(mois, premier).map { debut ->
        (0L..6L).map { rang ->
            val jour = debut.plusDays(rang)
            JourMois(jour, listes[jour]?.lignes.orEmpty(), dansLeMois = YearMonth.from(jour) == mois)
        }
    }
    return Mois(mois, semaines)
}

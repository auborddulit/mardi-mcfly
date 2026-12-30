package io.github.auborddulit.mardimcfly.calcul

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

// Les calculs de la vue Agenda : du code sans écran, couvert par des tests (AgendaTest).

/**
 * Un événement tel que le calendrier du téléphone le donne, une fois par répétition.
 * [debut] et [fin] sont des instants, en millisecondes. Pour un événement « Journée »
 * ([journee]), le téléphone les donne à minuit en temps universel, la fin étant le lendemain
 * du dernier jour.
 */
data class Occurrence(
    val idEvenement: Long,
    val debut: Long,
    val fin: Long,
    val journee: Boolean,
    val titre: String,
    val lieu: String,
    val idAgenda: Long,
)

/** Les jours que couvre un événement, et ses heures (absentes pour un événement « Journée »). */
data class Etendue(
    val premierJour: LocalDate,
    val dernierJour: LocalDate,
    val heureDebut: LocalTime?,
    val heureFin: LocalTime?,
) {
    val nombreDeJours: Int get() = ChronoUnit.DAYS.between(premierJour, dernierJour).toInt() + 1
}

/** Les jours et les heures d'un événement, dans le fuseau horaire [zone] (celui du téléphone). */
fun etendue(o: Occurrence, zone: ZoneId): Etendue {
    if (o.journee) {
        // Les événements « Journée » ne dépendent pas du fuseau : le 17 reste le 17 partout.
        val premier = Instant.ofEpochMilli(o.debut).atZone(ZoneOffset.UTC).toLocalDate()
        val lendemainDuDernier = Instant.ofEpochMilli(o.fin).atZone(ZoneOffset.UTC).toLocalDate()
        val dernier = maxOf(premier, lendemainDuDernier.minusDays(1))
        return Etendue(premier, dernier, null, null)
    }
    val debut = Instant.ofEpochMilli(o.debut).atZone(zone)
    val fin = Instant.ofEpochMilli(maxOf(o.fin, o.debut)).atZone(zone)
    var dernier = fin.toLocalDate()
    // Un événement qui finit à minuit pile ne déborde pas sur le jour suivant.
    if (fin.toLocalTime() == LocalTime.MIDNIGHT && dernier > debut.toLocalDate()) dernier = dernier.minusDays(1)
    return Etendue(debut.toLocalDate(), dernier, debut.toLocalTime(), fin.toLocalTime())
}

/** Ce que la colonne des heures écrit pour une ligne. */
enum class Horaire {
    /** « Journée » : un événement sans heure, ou un jour entier au milieu d'un événement long. */
    JOURNEE,
    /** L'heure de début, puis l'heure de fin dessous. */
    HEURES,
    /** L'heure de début, puis « début » : l'événement finit un autre jour. */
    DEBUT,
    /** L'heure de fin, puis « fin » : l'événement a commencé un autre jour. */
    FIN,
}

/** Une ligne de la vue Agenda : un événement, sous l'un des jours qu'il couvre. */
data class LigneAgenda(
    val occurrence: Occurrence,
    val jour: LocalDate,
    val horaire: Horaire,
    /** L'heure écrite en premier : le début, ou la fin pour [Horaire.FIN]. Absente pour « Journée ». */
    val heure: LocalTime?,
    /** L'heure de fin, écrite dessous, pour [Horaire.HEURES] seulement. */
    val heureFin: LocalTime?,
    /** « Jour [rang] sur [total] » pour un événement de plusieurs jours ; 1 sur 1 sinon. */
    val rang: Int,
    val total: Int,
    /** Durée en minutes, pour [Horaire.HEURES] seulement. */
    val minutes: Long,
)

/** Un jour de la vue Agenda et ses lignes, dans l'ordre d'affichage. */
data class JourAgenda(val jour: LocalDate, val lignes: List<LigneAgenda>)

/** Les lignes d'un événement : une par jour couvert, entre [du] et [au] compris. */
fun lignes(o: Occurrence, zone: ZoneId, du: LocalDate, au: LocalDate): List<LigneAgenda> {
    val e = etendue(o, zone)
    val total = e.nombreDeJours
    val resultat = ArrayList<LigneAgenda>()
    var jour = maxOf(e.premierJour, du)
    val dernier = minOf(e.dernierJour, au)
    while (jour <= dernier) {
        val rang = ChronoUnit.DAYS.between(e.premierJour, jour).toInt() + 1
        val ligne = when {
            o.journee -> LigneAgenda(o, jour, Horaire.JOURNEE, null, null, rang, total, 0)
            total == 1 -> LigneAgenda(
                o, jour, Horaire.HEURES, e.heureDebut, e.heureFin, 1, 1,
                (maxOf(o.fin, o.debut) - o.debut) / 60_000,
            )
            rang == 1 -> LigneAgenda(o, jour, Horaire.DEBUT, e.heureDebut, null, rang, total, 0)
            rang == total -> LigneAgenda(o, jour, Horaire.FIN, e.heureFin, null, rang, total, 0)
            else -> LigneAgenda(o, jour, Horaire.JOURNEE, null, null, rang, total, 0)
        }
        resultat.add(ligne)
        jour = jour.plusDays(1)
    }
    return resultat
}

/** Ordre des lignes d'un jour : « Journée » d'abord, puis l'heure écrite, puis le titre. */
internal val ordreDesLignes: Comparator<LigneAgenda> =
    compareBy<LigneAgenda> { if (it.heure == null) 0 else 1 }
        .thenBy { it.heure ?: LocalTime.MIDNIGHT }
        .thenBy { it.heureFin ?: LocalTime.MIDNIGHT }
        .thenBy { it.occurrence.titre.lowercase() }
        .thenBy { it.occurrence.idEvenement }
        .thenBy { it.occurrence.debut }

/**
 * Les jours de la vue Agenda entre [du] et [au] compris, du plus ancien au plus récent.
 * Un jour sans événement est sauté, sauf [aujourdHui], toujours présent s'il est dans la période.
 */
fun joursAgenda(
    occurrences: List<Occurrence>,
    zone: ZoneId,
    aujourdHui: LocalDate,
    du: LocalDate,
    au: LocalDate,
): List<JourAgenda> {
    val parJour = sortedMapOf<LocalDate, MutableList<LigneAgenda>>()
    if (aujourdHui in du..au) parJour[aujourdHui] = ArrayList()
    for (o in occurrences) {
        for (ligne in lignes(o, zone, du, au)) parJour.getOrPut(ligne.jour) { ArrayList() }.add(ligne)
    }
    return parJour.map { (jour, lignes) -> JourAgenda(jour, lignes.sortedWith(ordreDesLignes)) }
}

/**
 * Où tracer la ligne de l'heure qu'il est parmi les [lignes] d'aujourd'hui : le nombre de lignes
 * à laisser au-dessus (« Journée » et tout ce dont l'heure écrite est passée). Rien si le jour est vide.
 */
fun placeDeMaintenant(lignes: List<LigneAgenda>, maintenant: LocalTime): Int? {
    if (lignes.isEmpty()) return null
    return lignes.count { it.heure == null || it.heure <= maintenant }
}

/** Vrai s'il reste quelque chose à venir : une ligne aujourd'hui ou plus tard. */
fun aQuelqueChoseAVenir(jours: List<JourAgenda>, aujourdHui: LocalDate): Boolean =
    jours.any { it.jour >= aujourdHui && it.lignes.isNotEmpty() }

/** Une durée découpée pour l'écrire : « 30 min », « 1 h », « 1 h 30 ». */
data class Duree(val heures: Long, val minutes: Long)

fun duree(minutes: Long): Duree = Duree(minutes / 60, minutes % 60)

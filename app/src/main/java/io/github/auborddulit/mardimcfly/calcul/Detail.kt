package io.github.auborddulit.mardimcfly.calcul

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

// Les calculs du détail d'un événement : du code sans écran, couvert par des tests (DetailTest).

enum class Unite { JOURS, SEMAINES, MOIS, ANS }

/** Ce que dit la pastille sous le titre : où en est l'événement par rapport à maintenant. */
sealed interface Echeance {
    /** Vrai quand l'événement est fini : la pastille est grise. */
    val passee: Boolean get() = false

    /** « Aujourd'hui · dans 20 min » : il commence plus tard dans la journée. */
    data class AujourdHuiDans(val minutes: Long) : Echeance

    /** « En cours · finit dans 40 min » : commencé, et fini dans moins d'un jour. */
    data class EnCours(val resteMinutes: Long) : Echeance

    /** « En cours · jour 2 sur 3 » : un événement de plusieurs jours, commencé. */
    data class EnCoursJour(val jour: Int, val sur: Int) : Echeance

    /** « Aujourd'hui » : un événement « Journée » d'un seul jour, aujourd'hui. */
    data object AujourdHui : Echeance

    /** « Aujourd'hui · terminé ». */
    data object Terminee : Echeance {
        override val passee get() = true
    }

    /** « Demain ». */
    data object Demain : Echeance

    /** « Dans 4 jours », « Dans 3 semaines », « Dans 2 mois », « Dans 1 an ». */
    data class Dans(val nombre: Int, val unite: Unite) : Echeance

    /** « Hier ». */
    data object Hier : Echeance {
        override val passee get() = true
    }

    /** « Il y a 4 jours », « Il y a 2 mois ». */
    data class IlYA(val nombre: Int, val unite: Unite) : Echeance {
        override val passee get() = true
    }
}

/** Où en est l'événement [o] à l'instant [maintenant], dans le fuseau horaire [zone] du téléphone. */
fun echeance(o: Occurrence, zone: ZoneId, maintenant: LocalDateTime): Echeance {
    val e = etendue(o, zone)
    val aujourdHui = maintenant.toLocalDate()
    if (o.journee) {
        return when {
            aujourdHui < e.premierJour -> plusTard(aujourdHui, e.premierJour)
            aujourdHui > e.dernierJour -> plusTot(e.dernierJour, aujourdHui)
            e.nombreDeJours == 1 -> Echeance.AujourdHui
            else -> Echeance.EnCoursJour(ChronoUnit.DAYS.between(e.premierJour, aujourdHui).toInt() + 1, e.nombreDeJours)
        }
    }
    val debut = Instant.ofEpochMilli(o.debut).atZone(zone).toLocalDateTime()
    val fin = Instant.ofEpochMilli(maxOf(o.fin, o.debut)).atZone(zone).toLocalDateTime()
    return when {
        maintenant < debut ->
            if (debut.toLocalDate() == aujourdHui) Echeance.AujourdHuiDans(minutesEntieres(maintenant, debut))
            else plusTard(aujourdHui, debut.toLocalDate())
        maintenant < fin -> {
            val reste = minutesEntieres(maintenant, fin)
            if (reste < MINUTES_PAR_JOUR) Echeance.EnCours(reste)
            else Echeance.EnCoursJour(ChronoUnit.DAYS.between(e.premierJour, aujourdHui).toInt() + 1, e.nombreDeJours)
        }
        // Fini. Un événement fini à minuit pile s'est terminé la veille.
        e.dernierJour == aujourdHui -> Echeance.Terminee
        else -> plusTot(e.dernierJour, aujourdHui)
    }
}

/** Les minutes de [de] à [a], arrondies à la minute au-dessus : « dans 20 min » ne dit jamais « dans 0 min ». */
private fun minutesEntieres(de: LocalDateTime, a: LocalDateTime): Long =
    maxOf((ChronoUnit.SECONDS.between(de, a) + 59) / 60, 1)

private fun plusTard(aujourdHui: LocalDate, jour: LocalDate): Echeance {
    val (nombre, unite) = ecart(aujourdHui, jour) ?: return Echeance.Demain
    return Echeance.Dans(nombre, unite)
}

private fun plusTot(jour: LocalDate, aujourdHui: LocalDate): Echeance {
    val (nombre, unite) = ecart(jour, aujourdHui) ?: return Echeance.Hier
    return Echeance.IlYA(nombre, unite)
}

/**
 * L'écart entre deux jours, dans l'unité la plus parlante : des jours jusqu'à 13, des semaines
 * entières jusqu'à 59 jours, puis des mois entiers, puis des années entières. Rien pour un seul jour.
 */
private fun ecart(de: LocalDate, a: LocalDate): Pair<Int, Unite>? {
    val jours = ChronoUnit.DAYS.between(de, a).toInt()
    val mois = ChronoUnit.MONTHS.between(de, a).toInt()
    return when {
        jours <= 1 -> null
        jours < 14 -> jours to Unite.JOURS
        jours < 60 -> jours / 7 to Unite.SEMAINES
        mois < 12 -> maxOf(mois, 1) to Unite.MOIS
        else -> mois / 12 to Unite.ANS
    }
}

/** Ce que le détail écrit après la pastille : la durée de l'événement. */
sealed interface DureeEcrite {
    /** « 1 h 30 » : moins d'un jour. */
    data class Minutes(val minutes: Long) : DureeEcrite

    /** « 3 jours » : le nombre de jours touchés. */
    data class Jours(val jours: Int) : DureeEcrite
}

/** La durée à écrire pour [o], ou rien : une « Journée » d'un seul jour, ou un événement sans durée. */
fun dureeEcrite(o: Occurrence, zone: ZoneId): DureeEcrite? {
    val e = etendue(o, zone)
    val minutes = (maxOf(o.fin, o.debut) - o.debut) / 60_000
    return when {
        o.journee -> if (e.nombreDeJours > 1) DureeEcrite.Jours(e.nombreDeJours) else null
        minutes <= 0 -> null
        minutes < MINUTES_PAR_JOUR -> DureeEcrite.Minutes(minutes)
        else -> DureeEcrite.Jours(e.nombreDeJours)
    }
}

/** Une adresse de site trouvée dans un texte : où elle est écrite, et l'adresse complète à ouvrir. */
data class Lien(val debut: Int, val fin: Int, val adresse: String) {
    fun dans(texte: String): String = texte.substring(debut, fin)
}

// « https://… », « www.… », ou un nom de site suivi d'un chemin (« exemple.fr/sprint-12 »).
// Un nom de site seul (« exemple.fr ») n'est pas pris : trop de phrases y ressemblent.
private val ADRESSE = Regex(
    "(?<![\\w@./-])(?:https?://[^\\s<>\"]+|www\\.[^\\s<>\"]+|(?:[a-z0-9](?:[a-z0-9-]*[a-z0-9])?\\.)+[a-z]{2,}/[^\\s<>\"]*)",
    RegexOption.IGNORE_CASE,
)
private const val PONCTUATION_DE_FIN = ".,;:!?…»”’'\")]"

/** Les adresses de sites écrites dans [texte], dans l'ordre. La ponctuation qui suit n'en fait pas partie. */
fun liens(texte: String): List<Lien> = ADRESSE.findAll(texte).mapNotNull { trouve ->
    var fin = trouve.range.last + 1
    while (fin > trouve.range.first && texte[fin - 1] in PONCTUATION_DE_FIN) {
        // Une parenthèse fermante reste si elle a son ouvrante dans l'adresse.
        if (texte[fin - 1] == ')' && '(' in texte.substring(trouve.range.first, fin - 1)) break
        fin--
    }
    val ecrit = texte.substring(trouve.range.first, fin)
    if (ecrit.length < 4) return@mapNotNull null
    val adresse = if (ecrit.startsWith("http://", true) || ecrit.startsWith("https://", true)) ecrit else "https://$ecrit"
    Lien(trouve.range.first, fin, adresse)
}.toList()

/** Un lieu, séparé en deux : ce qui se lit comme un endroit, et les adresses de sites qu'il contient. */
data class LieuDecoupe(val endroit: String, val liens: List<Lien>)

/** Sépare le texte du lieu de ses adresses de sites : « Visio exemple.fr/sprint-12 » donne « Visio » et un lien. */
fun decouperLeLieu(lieu: String): LieuDecoupe {
    val trouves = liens(lieu)
    if (trouves.isEmpty()) return LieuDecoupe(lieu.trim(), emptyList())
    val reste = StringBuilder()
    var position = 0
    for (lien in trouves) {
        reste.append(lieu, position, lien.debut).append(' ')
        position = lien.fin
    }
    reste.append(lieu, position, lieu.length)
    val endroit = reste.toString().replace(Regex("\\s+"), " ").trim().trim(',', ';', ':', '-', '–', '·', '|').trim()
    return LieuDecoupe(endroit, trouves)
}

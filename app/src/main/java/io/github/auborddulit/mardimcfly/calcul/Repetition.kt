package io.github.auborddulit.mardimcfly.calcul

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

// La répétition d'un événement, lue dans la règle que le calendrier du téléphone garde (« RRULE »).
// Du code sans écran, couvert par des tests (RepetitionTest). L'écran en fait une phrase.

enum class Frequence { JOUR, SEMAINE, MOIS, ANNEE }

/** Un jour de la semaine dans une répétition. [rang] : 2 pour « le 2ᵉ mardi », -1 pour « le dernier ». */
data class JourDeRepetition(val jour: DayOfWeek, val rang: Int? = null)

sealed interface Repetition {
    /**
     * Une répétition que l'app sait dire en toutes lettres.
     * [jours] : les jours de la semaine (chaque semaine), ou un seul jour avec son rang (chaque mois).
     * [joursDuMois] : « le 17 », « le 1ᵉʳ et le 15 » ; -1 pour « le dernier jour ».
     * La fin : [jusquAu] un jour compris, ou [fois] un nombre de fois, ou ni l'un ni l'autre.
     */
    data class Simple(
        val frequence: Frequence,
        val intervalle: Int = 1,
        val jours: List<JourDeRepetition> = emptyList(),
        val joursDuMois: List<Int> = emptyList(),
        val jusquAu: LocalDate? = null,
        val fois: Int? = null,
    ) : Repetition

    /** Une répétition créée ailleurs, trop particulière pour être dite en une phrase sûre. */
    data object Particuliere : Repetition
}

private val JOURS = mapOf(
    "MO" to DayOfWeek.MONDAY, "TU" to DayOfWeek.TUESDAY, "WE" to DayOfWeek.WEDNESDAY, "TH" to DayOfWeek.THURSDAY,
    "FR" to DayOfWeek.FRIDAY, "SA" to DayOfWeek.SATURDAY, "SU" to DayOfWeek.SUNDAY,
)
private val JOUR_DE_REGLE = Regex("([+-]?\\d{1,2})?(MO|TU|WE|TH|FR|SA|SU)")
private val DATE: DateTimeFormatter = DateTimeFormatter.BASIC_ISO_DATE
private val DATE_ET_HEURE: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")

/**
 * Lit la répétition d'un événement. [regle] est sa règle (« FREQ=WEEKLY;INTERVAL=2;BYDAY=WE »),
 * [datesEnPlus] ses dates ajoutées à la main, [debut] le jour de son premier passage et [zone] le
 * fuseau horaire du téléphone. Rend rien si l'événement ne se répète pas.
 *
 * Dans le doute, la répétition est dite [Repetition.Particuliere] : l'app n'affirme pas une
 * phrase qu'elle n'a pas su vérifier.
 */
fun lireRepetition(regle: String?, datesEnPlus: String?, debut: LocalDate, zone: ZoneId): Repetition? {
    val texte = regle?.trim().orEmpty().removePrefix("RRULE:")
    if (texte.isEmpty()) return if (datesEnPlus.isNullOrBlank()) null else Repetition.Particuliere
    if (!datesEnPlus.isNullOrBlank() || '\n' in texte) return Repetition.Particuliere

    val parties = HashMap<String, String>()
    for (partie in texte.split(';')) {
        if (partie.isBlank()) continue
        val coupe = partie.indexOf('=')
        if (coupe <= 0) return Repetition.Particuliere
        if (parties.put(partie.substring(0, coupe).trim().uppercase(), partie.substring(coupe + 1).trim().uppercase()) != null) {
            return Repetition.Particuliere
        }
    }
    // Tout ce que l'app ne sait pas dire (« BYSETPOS », « BYWEEKNO », une répétition à l'heure…).
    if (!parties.keys.all { it in setOf("FREQ", "INTERVAL", "COUNT", "UNTIL", "WKST", "BYDAY", "BYMONTHDAY", "BYMONTH") }) {
        return Repetition.Particuliere
    }

    val frequence = when (parties["FREQ"]) {
        "DAILY" -> Frequence.JOUR
        "WEEKLY" -> Frequence.SEMAINE
        "MONTHLY" -> Frequence.MOIS
        "YEARLY" -> Frequence.ANNEE
        else -> return Repetition.Particuliere
    }
    val intervalle = parties["INTERVAL"]?.let { it.toIntOrNull()?.takeIf { n -> n >= 1 } ?: return Repetition.Particuliere } ?: 1
    val fois = parties["COUNT"]?.let { it.toIntOrNull()?.takeIf { n -> n >= 1 } ?: return Repetition.Particuliere }
    val jusquAu = parties["UNTIL"]?.let { lireLaFin(it, zone) ?: return Repetition.Particuliere }
    if (fois != null && jusquAu != null) return Repetition.Particuliere

    val jours = parties["BYDAY"]?.split(',')?.map { ecrit ->
        val trouve = JOUR_DE_REGLE.matchEntire(ecrit.trim()) ?: return Repetition.Particuliere
        JourDeRepetition(JOURS.getValue(trouve.groupValues[2]), trouve.groupValues[1].ifEmpty { null }?.toInt())
    }.orEmpty()
    val joursDuMois = parties["BYMONTHDAY"]?.split(',')?.map { it.trim().toIntOrNull() ?: return Repetition.Particuliere }.orEmpty()
    val mois = parties["BYMONTH"]?.split(',')?.map { it.trim().toIntOrNull() ?: return Repetition.Particuliere }.orEmpty()

    return when (frequence) {
        Frequence.JOUR -> {
            if (jours.isNotEmpty() || joursDuMois.isNotEmpty() || mois.isNotEmpty()) return Repetition.Particuliere
            Repetition.Simple(frequence, intervalle, jusquAu = jusquAu, fois = fois)
        }
        Frequence.SEMAINE -> {
            if (joursDuMois.isNotEmpty() || mois.isNotEmpty() || jours.any { it.rang != null }) return Repetition.Particuliere
            // Sans jour écrit, c'est le jour de la semaine du premier passage.
            val choisis = jours.map { it.jour }.distinct().sorted().ifEmpty { listOf(debut.dayOfWeek) }
            Repetition.Simple(frequence, intervalle, jours = choisis.map { JourDeRepetition(it) }, jusquAu = jusquAu, fois = fois)
        }
        Frequence.MOIS -> {
            if (mois.isNotEmpty()) return Repetition.Particuliere
            when {
                jours.isNotEmpty() && joursDuMois.isNotEmpty() -> Repetition.Particuliere
                jours.isNotEmpty() -> {
                    // « Le 2ᵉ mardi », « le dernier vendredi » : un seul jour, avec un rang simple.
                    val seul = jours.singleOrNull()?.takeIf { it.rang != null && (it.rang in 1..5 || it.rang == -1) }
                        ?: return Repetition.Particuliere
                    Repetition.Simple(frequence, intervalle, jours = listOf(seul), jusquAu = jusquAu, fois = fois)
                }
                else -> {
                    val choisis = joursDuMois.distinct().ifEmpty { listOf(debut.dayOfMonth) }
                    if (!choisis.all { it in 1..31 || it == -1 }) return Repetition.Particuliere
                    Repetition.Simple(
                        frequence, intervalle, joursDuMois = choisis.sortedBy { if (it == -1) 32 else it },
                        jusquAu = jusquAu, fois = fois,
                    )
                }
            }
        }
        Frequence.ANNEE -> {
            // « Chaque année », à la date du premier passage : rien d'autre, ou cette date redite.
            val memeDate = jours.isEmpty() &&
                (mois.isEmpty() || mois == listOf(debut.monthValue)) &&
                (joursDuMois.isEmpty() || (joursDuMois == listOf(debut.dayOfMonth) && mois.isNotEmpty()))
            if (!memeDate) return Repetition.Particuliere
            Repetition.Simple(frequence, intervalle, jusquAu = jusquAu, fois = fois)
        }
    }
}

/** Le dernier jour d'une répétition : « 20270630 », ou « 20270630T215959Z » en temps universel. */
private fun lireLaFin(ecrit: String, zone: ZoneId): LocalDate? = try {
    when {
        ecrit.length == 8 -> LocalDate.parse(ecrit, DATE)
        ecrit.endsWith("Z") -> LocalDateTime.parse(ecrit.dropLast(1), DATE_ET_HEURE).atZone(ZoneOffset.UTC).withZoneSameInstant(zone).toLocalDate()
        else -> LocalDateTime.parse(ecrit, DATE_ET_HEURE).toLocalDate()
    }
} catch (e: DateTimeParseException) {
    null
}

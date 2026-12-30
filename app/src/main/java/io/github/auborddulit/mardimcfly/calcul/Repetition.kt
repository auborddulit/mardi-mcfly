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
data class JourDeRepetition(val jour: DayOfWeek, val rang: Int? = null) : java.io.Serializable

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

// ----- Écrire une répétition (morceau 7)

private val CODES = JOURS.entries.associate { it.value to it.key }
private val FIN_EN_TEMPS_UNIVERSEL: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")

/** Le jour de la semaine d'une date et son rang dans le mois : « le 3ᵉ mercredi ». Un 5ᵉ se dit « le dernier ». */
fun rangDansLeMois(date: LocalDate): JourDeRepetition {
    val rang = (date.dayOfMonth - 1) / 7 + 1
    return JourDeRepetition(date.dayOfWeek, if (rang == 5) -1 else rang)
}

/** Les répétitions toutes faites de la liste (maquette 45), pour un événement qui commence le [debut]. */
fun repetitionsProposees(debut: LocalDate): List<Repetition.Simple> = listOf(
    Repetition.Simple(Frequence.JOUR),
    Repetition.Simple(Frequence.SEMAINE, jours = listOf(JourDeRepetition(debut.dayOfWeek))),
    Repetition.Simple(Frequence.MOIS, joursDuMois = listOf(debut.dayOfMonth)),
    Repetition.Simple(Frequence.ANNEE),
)

/**
 * Vrai si l'écran « Personnaliser » sait montrer et changer cette répétition pour un événement qui
 * commence le [debut]. Sinon (« le 1ᵉʳ et le 15 », « le dernier jour du mois »…), elle est
 * affichée en toutes lettres mais reste telle qu'une autre app l'a écrite.
 */
fun Repetition.Simple.modifiableIci(debut: LocalDate): Boolean = intervalle in 1..99 && (fois == null || fois in 1..999) && when (frequence) {
    Frequence.JOUR, Frequence.ANNEE -> true
    Frequence.SEMAINE -> jours.isNotEmpty() && jours.all { it.rang == null }
    Frequence.MOIS -> joursDuMois == listOf(debut.dayOfMonth) || (joursDuMois.isEmpty() && jours.size == 1 && jours[0].tombeLe(debut))
}

/** Vrai si « le 3ᵉ mercredi » ou « le dernier mercredi » désigne bien le jour [date]. */
private fun JourDeRepetition.tombeLe(date: LocalDate): Boolean = jour == date.dayOfWeek && when (rang) {
    -1 -> date.dayOfMonth > date.lengthOfMonth() - 7
    else -> rang == (date.dayOfMonth - 1) / 7 + 1
}

/**
 * La répétition suit le premier jour quand on le déplace : « chaque semaine, le vendredi » devient
 * « le samedi », « chaque mois, le 19 » devient « le 20 ».
 */
fun Repetition.Simple.suivre(ancien: LocalDate, nouveau: LocalDate): Repetition.Simple = when (frequence) {
    Frequence.JOUR, Frequence.ANNEE -> this
    Frequence.SEMAINE -> {
        val sansLAncien = jours.map { it.jour }.filter { it != ancien.dayOfWeek }
        copy(jours = (sansLAncien + nouveau.dayOfWeek).distinct().sorted().map { JourDeRepetition(it) })
    }
    Frequence.MOIS -> when {
        joursDuMois == listOf(ancien.dayOfMonth) -> copy(joursDuMois = listOf(nouveau.dayOfMonth))
        jours.size == 1 && jours[0].rang != null && jours[0].jour == ancien.dayOfWeek -> copy(jours = listOf(rangDansLeMois(nouveau)))
        else -> this
    }
}

/** Ce qu'il faut savoir d'une série d'événements pour écrire dedans. Les instants sont en millisecondes. */
data class Serie(
    /** Sa règle, telle que le téléphone la range. */
    val regle: String,
    /** Le début de son premier passage. */
    val premierDebut: Long,
    /** Le fuseau horaire de l'événement dans le téléphone. */
    val fuseau: String? = null,
    /** Le début de son dernier passage, si elle a une fin et que le téléphone la connaît. */
    val dernierDebut: Long? = null,
    /** L'état de l'événement (confirmé, provisoire), recopié dans un passage modifié à part. */
    val statut: Int? = null,
    /** Vrai si l'app sait arrêter la série à une date : une seule règle, sans dates ajoutées ni autre règle d'exclusion. */
    val coupable: Boolean = true,
    /** Vrai si l'événement a des invités : l'app n'en écrit jamais, elle ne recopie donc pas la série. */
    val aDesInvites: Boolean = false,
)

/** Les choix proposés avant de supprimer un événement répété (maquette 49). */
fun porteesPourSupprimer(serie: Serie): List<Portee> = listOfNotNull(Portee.SEUL, Portee.SUIVANTS.takeIf { serie.coupable }, Portee.TOUS)

/**
 * Les choix proposés au moment d'enregistrer un événement répété (maquette 48). « Seulement
 * celui-ci » n'a pas de sens quand la répétition elle-même change, et le téléphone ne sait pas
 * faire d'un seul passage une « Journée » (ou l'inverse). « Celui-ci et les suivants » crée un
 * nouvel événement pour la suite : il faut une série que l'app sait arrêter à une date, sans
 * invités (l'app n'en écrit jamais, ils seraient perdus), et une règle connue pour la suite
 * ([suiteConnue]).
 */
fun porteesPourEnregistrer(serie: Serie, repetitionChangee: Boolean, journeeChangee: Boolean, suiteConnue: Boolean): List<Portee> = listOfNotNull(
    Portee.SEUL.takeIf { !repetitionChangee && !journeeChangee },
    Portee.SUIVANTS.takeIf { serie.coupable && !serie.aDesInvites && suiteConnue },
    Portee.TOUS,
)

/**
 * Écrit la règle telle que le calendrier du téléphone la range : « FREQ=WEEKLY;INTERVAL=2;WKST=MO;BYDAY=WE ».
 * La fin « jusqu'au » compte le jour dit en entier : pour une « Journée » ([journee]) elle s'écrit
 * en date seule, sinon à la dernière seconde de ce jour dans le fuseau du téléphone ([zone]),
 * traduite en temps universel.
 */
fun ecrireRegle(r: Repetition.Simple, journee: Boolean, zone: ZoneId): String {
    val parties = ArrayList<String>()
    parties += "FREQ=" + when (r.frequence) {
        Frequence.JOUR -> "DAILY"
        Frequence.SEMAINE -> "WEEKLY"
        Frequence.MOIS -> "MONTHLY"
        Frequence.ANNEE -> "YEARLY"
    }
    if (r.intervalle > 1) parties += "INTERVAL=${r.intervalle}"
    when {
        r.fois != null -> parties += "COUNT=${r.fois}"
        r.jusquAu != null -> parties += "UNTIL=" + if (journee) {
            r.jusquAu.format(DATE)
        } else {
            r.jusquAu.atTime(23, 59, 59).atZone(zone).withZoneSameInstant(ZoneOffset.UTC).format(FIN_EN_TEMPS_UNIVERSEL)
        }
    }
    when (r.frequence) {
        Frequence.SEMAINE -> if (r.jours.isNotEmpty()) {
            parties += "WKST=MO"
            parties += "BYDAY=" + r.jours.map { it.jour }.distinct().sorted().joinToString(",") { CODES.getValue(it) }
        }
        Frequence.MOIS -> when {
            r.jours.isNotEmpty() -> parties += "BYDAY=" + r.jours.joinToString(",") { "${it.rang ?: ""}${CODES.getValue(it.jour)}" }
            r.joursDuMois.isNotEmpty() -> parties += "BYMONTHDAY=" + r.joursDuMois.joinToString(",")
        }
        else -> Unit
    }
    return parties.joinToString(";")
}

/** Retire d'une règle sa fin (« COUNT » et « UNTIL »), quelle que soit l'app qui l'a écrite. */
private fun sansFin(regle: String): List<String> = regle.trim().removePrefix("RRULE:").split(';')
    .map { it.trim() }.filter { it.isNotEmpty() && !it.uppercase().startsWith("COUNT=") && !it.uppercase().startsWith("UNTIL=") }

/** Un instant écrit comme fin de règle : en date seule pour une « Journée », sinon en temps universel. */
private fun finDeRegle(instant: Long, journee: Boolean): String {
    val quand = java.time.Instant.ofEpochMilli(instant).atZone(ZoneOffset.UTC)
    return if (journee) quand.toLocalDate().format(DATE) else quand.format(FIN_EN_TEMPS_UNIVERSEL)
}

/**
 * « Celui-ci et les suivants » : la règle de la série, arrêtée juste avant le passage qui commence
 * à [passage] (une seconde avant, en temps universel ; la veille pour une « Journée »). Un nombre
 * de fois devient une date : c'est elle qui dit où la série s'arrête.
 */
fun regleCoupeeAvant(regle: String, passage: Long, journee: Boolean): String =
    (sansFin(regle) + "UNTIL=${finDeRegle(passage - 1000, journee)}").joinToString(";")

/**
 * La règle de la série qui continue à partir d'un passage, quand la répétition n'a pas été
 * changée. Une règle « 10 fois » repartirait pour dix fois : elle est donc arrêtée au
 * [dernierJour] de la série d'origine, compris en entier. Sans nombre de fois, la règle est
 * gardée telle quelle. Rend rien si la règle compte les fois et que le dernier jour n'est pas connu.
 */
fun regleDeLaSuite(regle: String, dernierJour: LocalDate?, journee: Boolean, zone: ZoneId): String? {
    val texte = regle.trim().removePrefix("RRULE:")
    if (texte.split(';').none { it.trim().uppercase().startsWith("COUNT=") }) return texte
    if (dernierJour == null) return null
    val fin = if (journee) {
        dernierJour.format(DATE)
    } else {
        dernierJour.atTime(23, 59, 59).atZone(zone).withZoneSameInstant(ZoneOffset.UTC).format(FIN_EN_TEMPS_UNIVERSEL)
    }
    return (sansFin(texte) + "UNTIL=$fin").joinToString(";")
}

/**
 * « Tous » : le nouveau début du premier passage de la série, quand le passage affiché est déplacé
 * d'[ancienPassage] à [nouveauPassage]. Le premier passage bouge du même nombre de jours et prend
 * la nouvelle heure, dans le fuseau [zone] de l'événement : un changement d'heure d'été entre les
 * deux ne décale rien. Pour une « Journée », tout se compte en jours, en temps universel.
 */
fun debutDeSerieDecale(premierDebut: Long, ancienPassage: Long, nouveauPassage: Long, journee: Boolean, zone: ZoneId): Long {
    val fuseau = if (journee) ZoneOffset.UTC else zone
    fun local(instant: Long) = java.time.Instant.ofEpochMilli(instant).atZone(fuseau).toLocalDateTime()
    val jours = java.time.temporal.ChronoUnit.DAYS.between(local(ancienPassage).toLocalDate(), local(nouveauPassage).toLocalDate())
    val premier = local(premierDebut).toLocalDate().plusDays(jours)
    val heure = if (journee) java.time.LocalTime.MIDNIGHT else local(nouveauPassage).toLocalTime()
    return premier.atTime(heure).atZone(fuseau).toInstant().toEpochMilli()
}

/** La durée d'un événement répété, telle que le calendrier du téléphone la range : « P3600S », ou « P1D » pour une « Journée ». */
fun ecrireDuree(debut: Long, fin: Long, journee: Boolean): String =
    if (journee) "P${maxOf((fin - debut) / 86_400_000L, 1)}D" else "P${maxOf((fin - debut) / 1000L, 0)}S"

/** Pour quels événements d'une série un changement vaut (maquettes 48 et 49). */
enum class Portee { SEUL, SUIVANTS, TOUS }

/** La fin d'une répétition, telle que l'écran « Personnaliser » la propose. */
sealed interface FinDeRepetition : java.io.Serializable {
    data object Jamais : FinDeRepetition
    data class Le(val jour: LocalDate) : FinDeRepetition
    data class Apres(val fois: Int?) : FinDeRepetition
}

/**
 * Ce que l'écran « Personnaliser » montre (maquettes 46 et 47). [intervalle] et le nombre de fois
 * sont ce qui est saisi : rien, tant que le champ est vide.
 */
data class Personnalisation(
    val frequence: Frequence,
    val intervalle: Int?,
    /** Chaque semaine : les jours cochés. */
    val jours: Set<DayOfWeek>,
    /** Chaque mois : vrai pour « le 3ᵉ mercredi », faux pour « le 17 ». */
    val parRang: Boolean,
    val fin: FinDeRepetition,
    /** Le jour et son rang déjà écrits dans la répétition (« le dernier mercredi »), gardés tels quels. */
    val rang: JourDeRepetition? = null,
) : java.io.Serializable

/** L'écran « Personnaliser » rempli avec la répétition [r], ou avec « chaque semaine » s'il n'y en a pas encore. */
fun personnalisationDe(r: Repetition.Simple?, debut: LocalDate): Personnalisation = Personnalisation(
    frequence = r?.frequence ?: Frequence.SEMAINE,
    intervalle = r?.intervalle ?: 1,
    jours = r?.takeIf { it.frequence == Frequence.SEMAINE }?.jours?.map { it.jour }?.toSet()?.ifEmpty { null } ?: setOf(debut.dayOfWeek),
    parRang = r?.frequence == Frequence.MOIS && r.jours.isNotEmpty(),
    fin = when {
        r?.jusquAu != null -> FinDeRepetition.Le(r.jusquAu)
        r?.fois != null -> FinDeRepetition.Apres(r.fois)
        else -> FinDeRepetition.Jamais
    },
    rang = r?.takeIf { it.frequence == Frequence.MOIS }?.jours?.singleOrNull()?.takeIf { it.tombeLe(debut) },
)

/** Le jour et son rang que l'écran « Personnaliser » propose pour « chaque mois » : « le 3ᵉ mercredi ». */
fun Personnalisation.rangPropose(debut: LocalDate): JourDeRepetition = rang?.takeIf { it.jour == debut.dayOfWeek } ?: rangDansLeMois(debut)

/**
 * La répétition que dit l'écran « Personnaliser », pour un événement qui commence le [debut]. Rend
 * rien tant que la saisie ne tient pas : pas de nombre, un nombre hors de 1 à 99 (999 pour les
 * fois), ou une fin avant le début. Le jour du début fait toujours partie des jours de la semaine.
 */
fun Personnalisation.repetition(debut: LocalDate): Repetition.Simple? {
    val tous = intervalle?.takeIf { it in 1..99 } ?: return null
    val (jusquAu, fois) = when (fin) {
        FinDeRepetition.Jamais -> null to null
        is FinDeRepetition.Le -> (fin.jour.takeIf { it >= debut } ?: return null) to null
        is FinDeRepetition.Apres -> null to (fin.fois?.takeIf { it in 1..999 } ?: return null)
    }
    return when (frequence) {
        Frequence.JOUR, Frequence.ANNEE -> Repetition.Simple(frequence, tous, jusquAu = jusquAu, fois = fois)
        Frequence.SEMAINE -> Repetition.Simple(
            frequence, tous, jours = (jours + debut.dayOfWeek).sorted().map { JourDeRepetition(it) }, jusquAu = jusquAu, fois = fois,
        )
        Frequence.MOIS -> if (parRang) {
            Repetition.Simple(frequence, tous, jours = listOf(rangPropose(debut)), jusquAu = jusquAu, fois = fois)
        } else {
            Repetition.Simple(frequence, tous, joursDuMois = listOf(debut.dayOfMonth), jusquAu = jusquAu, fois = fois)
        }
    }
}

/** La date proposée quand on choisit « À une date » : assez loin pour quelques passages. */
fun finProposee(frequence: Frequence, debut: LocalDate): LocalDate = when (frequence) {
    Frequence.JOUR -> debut.plusWeeks(1)
    Frequence.SEMAINE -> debut.plusMonths(1)
    Frequence.MOIS -> debut.plusYears(1)
    Frequence.ANNEE -> debut.plusYears(5)
}

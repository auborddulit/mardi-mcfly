package io.github.auborddulit.mardimcfly.calcul

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset

// Les calculs du formulaire d'un événement (maquettes 07 et 35 à 42) : ce que l'écran propose au
// départ, ce qui bouge quand une date change, et ce qui sera écrit dans l'agenda. Aucun écran ici.

/** Le rappel donné d'office à un nouvel événement à heures : 30 minutes avant. */
const val RAPPEL_D_OFFICE = 30

/** Le rappel donné d'office à un nouvel événement « Toute la journée » : le jour même à 9:00. */
const val RAPPEL_D_OFFICE_JOURNEE = -9 * 60

/** La liste de la maquette 41 : à l'heure, 10 min, 30 min, 1 h, 1 jour avant. */
val RAPPELS_PROPOSES: List<Int> = listOf(0, 10, 30, 60, 24 * 60)

/** Pour une « Journée » : le jour même à 9:00, la veille à 18:00, la veille à 9:00, 1 semaine avant à 9:00. */
val RAPPELS_PROPOSES_JOURNEE: List<Int> = listOf(-9 * 60, 6 * 60, 15 * 60, 7 * 24 * 60 - 9 * 60)



/**
 * Ce que le formulaire contient. Pour une « Journée », seules les dates de [debut] et de [fin]
 * comptent, et [fin] est le dernier jour compris ; les heures sont gardées pour le cas où
 * « Toute la journée » serait éteint à nouveau. Les deux listes de rappels sont gardées de la
 * même façon : [rappels] pour un événement à heures, [rappelsJournee] pour une « Journée ».
 */
data class Saisie(
    val titre: String = "",
    val journee: Boolean = false,
    val debut: LocalDateTime,
    val fin: LocalDateTime,
    val lieu: String = "",
    val note: String = "",
    val idAgenda: Long,
    /** En minutes avant le début. */
    val rappels: List<Int> = listOf(RAPPEL_D_OFFICE),
    /** En minutes avant minuit du premier jour (négatif : après minuit, donc le jour même). */
    val rappelsJournee: List<Int> = listOf(RAPPEL_D_OFFICE_JOURNEE),
    /** La répétition choisie, ou rien pour « Jamais ». */
    val repetition: Repetition.Simple? = null,
) {
    /** Les rappels qui comptent : ceux de la sorte d'événement affichée. */
    val rappelsChoisis: List<Int> get() = if (journee) rappelsJournee else rappels

    /** Vrai si la fin tombe avant le début (maquette 37) : rien ne peut être enregistré. */
    val finAvantDebut: Boolean
        get() = if (journee) fin.toLocalDate() < debut.toLocalDate() else fin < debut

    /** Vrai si la répétition s'arrête à une date qui tombe avant le début : rien ne peut être enregistré. */
    val repetitionFinieAvantDebut: Boolean
        get() = repetition?.jusquAu?.let { it < debut.toLocalDate() } ?: false
}

/**
 * Le formulaire d'un nouvel événement d'une heure, le [jour] donné. Avec une [heure] (l'appui long
 * sur la mini-grille), il commence à cette heure. Sinon : à la prochaine demi-heure si c'est
 * aujourd'hui, à 9:00 un autre jour.
 */
fun nouvelleSaisie(jour: LocalDate, heure: LocalTime?, maintenant: LocalDateTime, idAgenda: Long): Saisie {
    val debut = when {
        heure != null -> jour.atTime(heure)
        jour == maintenant.toLocalDate() -> prochaineDemiHeure(maintenant)
        else -> jour.atTime(9, 0)
    }
    return Saisie(debut = debut, fin = debut.plusHours(1), idAgenda = idAgenda)
}

/** La demi-heure ronde qui suit : 10:00 à 9:42, 10:30 à 10:00 passées d'une minute. Jamais le lendemain. */
internal fun prochaineDemiHeure(maintenant: LocalDateTime): LocalDateTime {
    val minutes = maintenant.hour * 60 + maintenant.minute
    val arrondi = minOf((minutes / 30 + 1) * 30, 23 * 60)
    return maintenant.toLocalDate().atTime(arrondi / 60, arrondi % 60)
}

/** Change la date du début : la fin suit, pour garder la même durée. */
fun Saisie.avecDateDeDebut(date: LocalDate): Saisie = avecDebut(date.atTime(debut.toLocalTime()))

/** Change l'heure du début : la fin suit, pour garder la même durée. */
fun Saisie.avecHeureDeDebut(heure: LocalTime): Saisie = avecDebut(debut.toLocalDate().atTime(heure))

private fun Saisie.avecDebut(nouveau: LocalDateTime): Saisie {
    // La répétition suit le jour du début : « chaque semaine, le vendredi » devient « le samedi ».
    val suivie = repetition?.takeIf { nouveau.toLocalDate() != debut.toLocalDate() }?.suivre(debut.toLocalDate(), nouveau.toLocalDate()) ?: repetition
    // Une fin déjà avant le début ne suit pas : l'erreur reste affichée jusqu'à ce qu'elle soit corrigée.
    if (finAvantDebut) return copy(debut = nouveau, repetition = suivie)
    return if (journee) {
        val jours = fin.toLocalDate().toEpochDay() - debut.toLocalDate().toEpochDay()
        copy(debut = nouveau, fin = nouveau.toLocalDate().plusDays(jours).atTime(fin.toLocalTime()), repetition = suivie)
    } else {
        copy(debut = nouveau, fin = nouveau.plus(Duration.between(debut, fin)), repetition = suivie)
    }
}

/** Change la date de la fin. Le début ne bouge pas : une fin avant le début est une erreur à corriger. */
fun Saisie.avecDateDeFin(date: LocalDate): Saisie = copy(fin = date.atTime(fin.toLocalTime()))

fun Saisie.avecHeureDeFin(heure: LocalTime): Saisie = copy(fin = fin.toLocalDate().atTime(heure))

/** Remplace les rappels de la sorte d'événement affichée, rangés du plus proche au plus lointain, sans doublon. */
fun Saisie.avecRappels(minutes: List<Int>): Saisie {
    val ranges = minutes.distinct().sorted()
    return if (journee) copy(rappelsJournee = ranges) else copy(rappels = ranges)
}

/**
 * Les lignes de la boîte « Rappels » : la liste proposée, plus les délais choisis qui n'y sont
 * pas (ceux d'« Autre… », ou ceux d'un événement créé ailleurs), du plus proche au plus lointain.
 */
fun rappelsAProposer(journee: Boolean, choisis: List<Int>): List<Int> =
    ((if (journee) RAPPELS_PROPOSES_JOURNEE else RAPPELS_PROPOSES) + choisis).distinct().sorted()

/** L'unité d'un délai saisi dans « Autre rappel » (maquette 42). */
enum class UniteDeRappel(val minutes: Int) { MINUTES(1), HEURES(60), JOURS(MINUTES_PAR_JOUR), SEMAINES(7 * MINUTES_PAR_JOUR) }

/** Les unités proposées : minutes, heures, jours ; pour une « Journée », jours et semaines. */
fun unitesDeRappel(journee: Boolean): List<UniteDeRappel> =
    if (journee) listOf(UniteDeRappel.JOURS, UniteDeRappel.SEMAINES) else listOf(UniteDeRappel.MINUTES, UniteDeRappel.HEURES, UniteDeRappel.JOURS)

/**
 * Le délai saisi dans « Autre rappel », en minutes : « 2 » et « heures » donnent 120. Pour une
 * « Journée », le rappel sonne à 9:00, ce nombre de jours avant. Rien si la saisie n'est pas un
 * nombre entier de 0 à 999 : le bouton « Ajouter » reste alors grisé.
 */
fun rappelSaisi(saisie: String, unite: UniteDeRappel, journee: Boolean): Int? {
    val nombre = saisie.trim().toIntOrNull()?.takeIf { it in 0..999 } ?: return null
    val minutes = nombre.toLong() * unite.minutes + if (journee) RAPPEL_D_OFFICE_JOURNEE else 0
    return minutes.takeIf { it <= 4 * 7 * MINUTES_PAR_JOUR * 13L }?.toInt()
}

/** Le rappel d'une « Journée », en clair : [joursAvant] le premier jour (0 : le jour même), à l'[heure] dite. */
data class RappelDeJournee(val joursAvant: Int, val heure: LocalTime)

/**
 * Traduit les [minutes] d'un rappel de « Journée », comptées avant minuit du premier jour :
 * -540 est le jour même à 9:00, 360 la veille à 18:00, 1440 la veille à 0:00. Rien pour un
 * rappel qui sonnerait après le premier jour : il s'écrit alors comme un délai ordinaire.
 */
fun rappelDeJournee(minutes: Int): RappelDeJournee? {
    if (minutes <= -MINUTES_PAR_JOUR) return null
    if (minutes <= 0) return RappelDeJournee(0, LocalTime.ofSecondOfDay(-minutes * 60L))
    val jours = (minutes + MINUTES_PAR_JOUR - 1) / MINUTES_PAR_JOUR
    return RappelDeJournee(jours, LocalTime.ofSecondOfDay((jours * MINUTES_PAR_JOUR - minutes) * 60L))
}

/** Ce que l'app écrit dans l'agenda pour un événement. Les instants sont en millisecondes. */
data class AEcrire(
    val titre: String,
    val lieu: String,
    val note: String,
    val journee: Boolean,
    val debut: Long,
    /** Pour une « Journée » : minuit, en temps universel, le lendemain du dernier jour. */
    val fin: Long,
    /** Le fuseau des heures : celui du téléphone, ou « UTC » pour une « Journée ». */
    val fuseau: String,
    val idAgenda: Long,
    val rappels: List<Int>,
    /** La règle de répétition (« FREQ=WEEKLY;WKST=MO;BYDAY=WE »), ou rien si l'événement ne se répète pas. */
    val regle: String? = null,
)

/**
 * Traduit le formulaire en ce qui sera écrit. Les heures sont celles du fuseau du téléphone
 * ([zone]) ; une « Journée » va de minuit à minuit en temps universel, comme le téléphone la range.
 * Le titre, le lieu et la note sont écrits sans espaces autour. [regleGardee] : la règle d'une
 * répétition créée ailleurs, que le formulaire montre sans savoir la changer.
 */
fun Saisie.aEcrire(zone: ZoneId, regleGardee: String? = null): AEcrire {
    val (debutMs, finMs) = if (journee) {
        debut.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() to
            fin.toLocalDate().plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    } else {
        debut.atZone(zone).toInstant().toEpochMilli() to fin.atZone(zone).toInstant().toEpochMilli()
    }
    return AEcrire(
        titre = titre.trim(), lieu = lieu.trim(), note = note.trim(), journee = journee,
        debut = debutMs, fin = finMs, fuseau = if (journee) "UTC" else zone.id,
        idAgenda = idAgenda, rappels = rappelsChoisis.distinct().sorted(),
        regle = repetition?.let { ecrireRegle(it, journee, zone) } ?: regleGardee,
    )
}

/**
 * Le formulaire rempli avec un événement qui existe, pour le modifier ou le dupliquer. [debut] et
 * [fin] sont ceux du passage affiché. Une « Journée » qu'on repasserait à heures irait de 9:00 à
 * 10:00 ; l'autre sorte d'événement reçoit le rappel d'office, sauf si l'événement n'a aucun rappel.
 */
fun saisieDepuis(
    titre: String, lieu: String, note: String, journee: Boolean, debut: Long, fin: Long,
    idAgenda: Long, rappels: List<Int>, zone: ZoneId, repetition: Repetition.Simple? = null,
): Saisie {
    val ranges = rappels.distinct().sorted()
    return if (journee) {
        val premier = Instant.ofEpochMilli(debut).atZone(ZoneOffset.UTC).toLocalDate()
        val dernier = maxOf(Instant.ofEpochMilli(fin).atZone(ZoneOffset.UTC).toLocalDate().minusDays(1), premier)
        Saisie(
            titre, true, premier.atTime(9, 0), dernier.atTime(10, 0), lieu, note, idAgenda,
            rappels = if (ranges.isEmpty()) emptyList() else listOf(RAPPEL_D_OFFICE), rappelsJournee = ranges,
            repetition = repetition,
        )
    } else {
        Saisie(
            titre, false,
            LocalDateTime.ofInstant(Instant.ofEpochMilli(debut), zone), LocalDateTime.ofInstant(Instant.ofEpochMilli(maxOf(fin, debut)), zone),
            lieu, note, idAgenda,
            rappels = ranges, rappelsJournee = if (ranges.isEmpty()) emptyList() else listOf(RAPPEL_D_OFFICE_JOURNEE),
            repetition = repetition,
        )
    }
}

/**
 * Vrai si l'utilisateur peut modifier l'événement. Jamais dans un agenda en lecture seule. Un
 * événement avec des invités, organisé par quelqu'un d'autre, ne se modifie pas non plus (le
 * changement serait écrasé à la prochaine synchronisation), sauf si l'organisateur l'a permis.
 * Il peut toujours être supprimé de l'agenda.
 */
fun peutEtreModifie(
    lectureSeule: Boolean, aDesInvites: Boolean, organisateur: String?, proprietaire: String?, invitesPeuventModifier: Boolean,
): Boolean = when {
    lectureSeule -> false
    !aDesInvites || organisateur.isNullOrBlank() -> true
    organisateur.trim().equals(proprietaire?.trim(), ignoreCase = true) -> true
    else -> invitesPeuventModifier
}

/**
 * Les cases du calendrier où l'on choisit une date (maquette 38), ligne par ligne de sept : les
 * jours du [mois], précédés de cases vides jusqu'au [premierJour] de la semaine. La dernière
 * ligne est complétée par des cases vides.
 */
fun casesDuMois(mois: YearMonth, premierJour: DayOfWeek): List<LocalDate?> {
    val vides = (mois.atDay(1).dayOfWeek.value - premierJour.value + 7) % 7
    val cases = List<LocalDate?>(vides) { null } + (1..mois.lengthOfMonth()).map { mois.atDay(it) }
    return cases + List<LocalDate?>((7 - cases.size % 7) % 7) { null }
}

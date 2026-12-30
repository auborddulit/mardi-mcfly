package io.github.auborddulit.mardimcfly.ecran

import android.content.res.Resources
import android.text.format.DateFormat
import io.github.auborddulit.mardimcfly.DetailEvenement
import io.github.auborddulit.mardimcfly.R
import io.github.auborddulit.mardimcfly.calcul.Frequence
import io.github.auborddulit.mardimcfly.calcul.Portee
import io.github.auborddulit.mardimcfly.calcul.Repetition
import io.github.auborddulit.mardimcfly.calcul.rappelDeJournee
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

// Les textes du formulaire d'un événement, écrits avec les textes de l'app (français ou anglais).
// Ils sont vérifiés mot pour mot dans EcritureDuFormulaireTest.

/** La date d'un champ : « ven. 19 juin », avec l'année si ce n'est pas celle d'[aujourdHui]. */
internal fun ecrireDateDuChamp(date: LocalDate, aujourdHui: LocalDate, langue: Locale): String {
    val modele = DateFormat.getBestDateTimePattern(langue, if (date.year == aujourdHui.year) "EEEdMMMM" else "EEEdMMMMy")
    return date.format(DateTimeFormatter.ofPattern(modele, langue))
}

/**
 * Un rappel, selon la sorte d'événement. À heures : « 30 min avant ». Pour une « Journée », les
 * minutes comptées depuis minuit se disent en jour et en heure : « Le jour même à 9:00 »,
 * « La veille à 18:00 », « 3 jours avant à 9:00 », « 1 semaine avant à 9:00 ».
 */
internal fun ecrireRappelDe(minutes: Int, journee: Boolean, ecriture: Ecriture, textes: Resources): String {
    val r = (if (journee) rappelDeJournee(minutes) else null) ?: return ecrireRappel(minutes, textes)
    val heure = r.heure.format(ecriture.heureCourte)
    return when {
        r.joursAvant == 0 -> textes.getString(R.string.rappel_le_jour_meme, heure)
        r.joursAvant == 1 -> textes.getString(R.string.rappel_la_veille, heure)
        r.joursAvant % 7 == 0 -> textes.getQuantityString(R.plurals.rappel_semaines_avant_a, r.joursAvant / 7, r.joursAvant / 7, heure)
        else -> textes.getQuantityString(R.plurals.rappel_jours_avant_a, r.joursAvant, r.joursAvant, heure)
    }
}

/**
 * La valeur de la ligne « Rappel » du formulaire : « Aucun », « 30 min avant », « 30 min · 1 jour
 * avant » pour deux délais (maquette 35), puis « 3 rappels » au-delà.
 */
internal fun ecrireLesRappels(rappels: List<Int>, journee: Boolean, ecriture: Ecriture, textes: Resources): String = when {
    rappels.isEmpty() -> textes.getString(R.string.aucun_rappel)
    rappels.size == 1 -> ecrireRappelDe(rappels[0], journee, ecriture, textes)
    rappels.size == 2 && !journee && rappels.all { it > 0 } ->
        textes.getString(R.string.rappel_avant, rappels.joinToString(" · ") { ecrireDelai(it, textes) })
    else -> textes.getQuantityString(R.plurals.n_rappels, rappels.size, rappels.size)
}

/** La phrase sous la saisie d'« Autre rappel » (maquette 42) : « Le rappel sonnera 2 h avant le début. » */
internal fun ecrireCeQueFeraLeRappel(minutes: Int, journee: Boolean, ecriture: Ecriture, textes: Resources): String = when {
    journee -> textes.getString(R.string.rappel_sonnera_journee, ecrireRappelDe(minutes, true, ecriture, textes).replaceFirstChar { it.lowercase(ecriture.langue) })
    minutes == 0 -> textes.getString(R.string.rappel_sonnera_a_l_heure)
    else -> textes.getString(R.string.rappel_sonnera_avant, ecrireRappel(minutes, textes))
}

/**
 * Ce que « Partager » envoie à l'app choisie : le titre, la date et les heures, puis le lieu, une
 * ligne chacun. Ni la note, ni les invités, ni le nom de l'agenda ne sont envoyés.
 */
internal fun ecrirePartage(detail: DetailEvenement, zone: ZoneId, aujourdHui: LocalDate, ecriture: Ecriture, textes: Resources): String {
    val o = detail.occurrence
    return (listOf(o.titre.ifBlank { textes.getString(R.string.sans_titre) }) + ecrireQuand(o, zone, aujourdHui, ecriture, textes) + listOf(o.lieu))
        .filter { it.isNotBlank() }.joinToString("\n")
}

/** La conséquence écrite dans « Supprimer cet événement ? » (maquette 44), selon que l'agenda est synchronisé ou non. */
internal fun ecrireCeQuiSeraSupprime(detail: DetailEvenement, textes: Resources): String {
    val titre = detail.occurrence.titre
    val agenda = detail.agenda.nom
    return when {
        titre.isBlank() && detail.local -> textes.getString(R.string.supprimer_sans_titre_local, agenda)
        titre.isBlank() -> textes.getString(R.string.supprimer_sans_titre_synchronise, agenda)
        detail.local -> textes.getString(R.string.supprimer_texte_local, titre, agenda)
        else -> textes.getString(R.string.supprimer_texte_synchronise, titre, agenda)
    }
}

/** La ligne « Répétition » du formulaire : « Jamais », la répétition en toutes lettres, ou « Particulière » (maquette 50). */
internal fun ecrireLaRepetitionChoisie(choisie: Repetition.Simple?, fixe: Repetition?, aujourdHui: LocalDate, ecriture: Ecriture, textes: Resources): String = when {
    fixe is Repetition.Particuliere -> textes.getString(R.string.repet_particuliere_courte)
    fixe != null -> ecrireRepetition(fixe, ecriture, textes, aujourdHui)
    choisie != null -> ecrireRepetition(choisie, ecriture, textes, aujourdHui)
    else -> textes.getString(R.string.jamais)
}

/** Le petit texte à droite d'une répétition toute faite (maquette 45) : « le vendredi », « le 19 », « le 19 juin ». */
internal fun ecrireLeJourDeLaRepetition(r: Repetition.Simple, debut: LocalDate, ecriture: Ecriture, textes: Resources): String? = when (r.frequence) {
    Frequence.JOUR -> null
    Frequence.ANNEE -> textes.getString(R.string.repet_le_date, debut.format(ecriture.jourDuMoisEtMois))
    else -> ecrireQuandSeRepete(r, ecriture, textes)
}

/** La conséquence écrite dans « Enregistrer pour… » (maquette 48), pour le passage du [jour] dit. */
internal fun ecrireCeQuiChange(portee: Portee, jour: LocalDate, ecriture: Ecriture, textes: Resources): String = when (portee) {
    Portee.SEUL -> textes.getString(R.string.changer_seul, jour.format(ecriture.jourEtMois))
    Portee.SUIVANTS -> textes.getString(R.string.changer_suivants, jour.format(ecriture.jourEtMois))
    Portee.TOUS -> textes.getString(R.string.changer_tous)
}

/** La première phrase de la question pour un événement répété (maquette 49) : « « Revue de sprint » se répète toutes les 2 semaines, le mercredi. » */
internal fun ecrireQuIlSeRepete(detail: DetailEvenement, aujourdHui: LocalDate, ecriture: Ecriture, textes: Resources): String {
    val titre = detail.occurrence.titre
    val comment = (detail.repetition as? Repetition.Simple)
        ?.let { ecrireRepetition(it, ecriture, textes, aujourdHui).replaceFirstChar { c -> c.lowercase(ecriture.langue) } }
    return when {
        comment == null && titre.isBlank() -> textes.getString(R.string.se_repete_sans_titre_sans_dire)
        comment == null -> textes.getString(R.string.se_repete_sans_dire, titre)
        titre.isBlank() -> textes.getString(R.string.se_repete_sans_titre, comment)
        else -> textes.getString(R.string.se_repete, titre, comment)
    }
}

/** La conséquence écrite sous les trois choix de « Supprimer cet événement ? » (maquette 49), selon que l'agenda est synchronisé ou non. */
internal fun ecrireCeQuiSeraSupprimeDeLaSerie(detail: DetailEvenement, portee: Portee, zone: ZoneId, ecriture: Ecriture, textes: Resources): String {
    val o = detail.occurrence
    val jour = Instant.ofEpochMilli(o.debut).atZone(if (o.journee) ZoneOffset.UTC else zone).toLocalDate().format(ecriture.jourEtMois)
    val agenda = detail.agenda.nom
    return when (portee) {
        Portee.SEUL -> textes.getString(if (detail.local) R.string.supprimer_seul_local else R.string.supprimer_seul_synchronise, jour, agenda)
        Portee.SUIVANTS -> textes.getString(if (detail.local) R.string.supprimer_suivants_local else R.string.supprimer_suivants_synchronise, jour, agenda)
        Portee.TOUS -> textes.getString(if (detail.local) R.string.supprimer_tous_local else R.string.supprimer_tous_synchronise, agenda)
    }
}

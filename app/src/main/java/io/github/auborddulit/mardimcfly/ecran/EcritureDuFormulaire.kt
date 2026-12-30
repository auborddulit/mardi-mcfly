package io.github.auborddulit.mardimcfly.ecran

import android.content.res.Resources
import android.text.format.DateFormat
import io.github.auborddulit.mardimcfly.DetailEvenement
import io.github.auborddulit.mardimcfly.R
import io.github.auborddulit.mardimcfly.calcul.rappelDeJournee
import java.time.LocalDate
import java.time.ZoneId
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

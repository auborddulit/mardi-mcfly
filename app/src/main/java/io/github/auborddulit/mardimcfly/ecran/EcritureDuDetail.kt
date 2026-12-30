package io.github.auborddulit.mardimcfly.ecran

import android.content.res.Resources
import io.github.auborddulit.mardimcfly.R
import io.github.auborddulit.mardimcfly.calcul.DureeEcrite
import io.github.auborddulit.mardimcfly.calcul.Echeance
import io.github.auborddulit.mardimcfly.calcul.Frequence
import io.github.auborddulit.mardimcfly.calcul.JourDeRepetition
import io.github.auborddulit.mardimcfly.calcul.Occurrence
import io.github.auborddulit.mardimcfly.calcul.Repetition
import io.github.auborddulit.mardimcfly.calcul.Unite
import io.github.auborddulit.mardimcfly.calcul.etendue
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

// Les phrases du détail d'un événement, écrites avec les textes de l'app (français ou anglais).
// Elles sont vérifiées mot pour mot dans EcritureDuDetailTest.

/**
 * La date et les heures d'un événement, sur une ligne, ou sur deux quand il dure plusieurs jours :
 * « Mercredi 17 juin · 10:00 – 11:30 », « Dimanche 21 juin · Journée »,
 * « Du mardi 16 juin, 22:00 » puis « au mercredi 17 juin, 07:30 ».
 * L'année n'est écrite que si ce n'est pas celle d'[aujourdHui].
 */
internal fun ecrireQuand(o: Occurrence, zone: ZoneId, aujourdHui: LocalDate, ecriture: Ecriture, textes: Resources): List<String> {
    val e = etendue(o, zone)
    // Pour un événement à heures sur plusieurs jours, la fin s'écrit à son vrai jour, même à minuit.
    val dernierJour = if (!o.journee && e.nombreDeJours > 1) {
        Instant.ofEpochMilli(maxOf(o.fin, o.debut)).atZone(zone).toLocalDate()
    } else {
        e.dernierJour
    }
    val avecAnnee = e.premierJour.year != aujourdHui.year || dernierJour.year != aujourdHui.year
    fun jour(jour: LocalDate) = jour.format(if (avecAnnee) ecriture.jourMoisEtAnnee else ecriture.jourEtMois)

    if (e.nombreDeJours == 1) {
        val date = ecriture.enTete(jour(e.premierJour))
        val debut = e.heureDebut?.format(ecriture.heure)
        val fin = e.heureFin?.format(ecriture.heure)
        return listOf(
            when {
                debut == null || fin == null -> textes.getString(R.string.quand_jour_et_heure, date, textes.getString(R.string.journee))
                o.fin <= o.debut -> textes.getString(R.string.quand_jour_et_heure, date, debut)
                else -> textes.getString(R.string.quand_jour_et_heures, date, debut, fin)
            },
        )
    }
    val debut = e.heureDebut?.format(ecriture.heure)
    val fin = e.heureFin?.format(ecriture.heure)
    return if (debut == null || fin == null) {
        listOf(textes.getString(R.string.quand_du_jour, jour(e.premierJour)), textes.getString(R.string.quand_au_jour, jour(dernierJour)))
    } else {
        listOf(
            textes.getString(R.string.quand_du_jour_heure, jour(e.premierJour), debut),
            textes.getString(R.string.quand_au_jour_heure, jour(dernierJour), fin),
        )
    }
}

/** La pastille sous le titre : « Aujourd'hui · dans 20 min », « Demain », « Il y a 4 jours »… */
internal fun ecrireEcheance(e: Echeance, textes: Resources): String = when (e) {
    is Echeance.AujourdHuiDans -> textes.getString(R.string.echeance_dans, ecrireDuree(e.minutes, textes))
    is Echeance.EnCours -> textes.getString(R.string.echeance_en_cours, ecrireDuree(e.resteMinutes, textes))
    is Echeance.EnCoursJour -> textes.getString(R.string.echeance_en_cours_jour, e.jour, e.sur)
    Echeance.AujourdHui -> textes.getString(R.string.aujourd_hui)
    Echeance.Terminee -> textes.getString(R.string.echeance_terminee)
    Echeance.Demain -> textes.getString(R.string.demain)
    Echeance.Hier -> textes.getString(R.string.hier)
    is Echeance.Dans -> textes.getQuantityString(
        when (e.unite) {
            Unite.JOURS -> R.plurals.dans_jours
            Unite.SEMAINES -> R.plurals.dans_semaines
            Unite.MOIS -> R.plurals.dans_mois
            Unite.ANS -> R.plurals.dans_ans
        },
        e.nombre, e.nombre,
    )
    is Echeance.IlYA -> textes.getQuantityString(
        when (e.unite) {
            Unite.JOURS -> R.plurals.il_y_a_jours
            Unite.SEMAINES -> R.plurals.il_y_a_semaines
            Unite.MOIS -> R.plurals.il_y_a_mois
            Unite.ANS -> R.plurals.il_y_a_ans
        },
        e.nombre, e.nombre,
    )
}

/** La durée après la pastille : « 1 h 30 », « 3 jours ». */
internal fun ecrireDureeDuDetail(d: DureeEcrite, textes: Resources): String = when (d) {
    is DureeEcrite.Minutes -> ecrireDuree(d.minutes, textes)
    is DureeEcrite.Jours -> textes.getQuantityString(R.plurals.duree_jours, d.jours, d.jours)
}

/** Un rappel : « À l'heure », « 10 min avant », « 1 h avant », « 1 jour avant » ; « 10 min après » s'il sonne après le début. */
internal fun ecrireRappel(minutes: Int, textes: Resources): String {
    if (minutes == 0) return textes.getString(R.string.rappel_a_l_heure)
    return textes.getString(if (minutes > 0) R.string.rappel_avant else R.string.rappel_apres, ecrireDelai(minutes, textes))
}

/** Le délai d'un rappel, sans « avant » ni « après » : « 30 min », « 1 h », « 2 jours ». */
internal fun ecrireDelai(minutes: Int, textes: Resources): String {
    val ecart = kotlin.math.abs(minutes.toLong())
    return if (ecart % MINUTES_DANS_UN_JOUR == 0L) {
        val jours = (ecart / MINUTES_DANS_UN_JOUR).toInt()
        textes.getQuantityString(R.plurals.duree_jours, jours, jours)
    } else {
        ecrireDuree(ecart, textes)
    }
}

private const val MINUTES_DANS_UN_JOUR = 24 * 60L

/**
 * La répétition en toutes lettres : « Toutes les 2 semaines, le mercredi », « Chaque mois, le 17,
 * jusqu'au 30 juin 2027 ». Une répétition trop particulière le dit, sans inventer de phrase.
 */
internal fun ecrireRepetition(r: Repetition, ecriture: Ecriture, textes: Resources, aujourdHui: LocalDate? = null): String {
    if (r !is Repetition.Simple) return textes.getString(R.string.repet_particuliere)
    val rythme = textes.getQuantityString(
        when (r.frequence) {
            Frequence.JOUR -> R.plurals.repet_jour
            Frequence.SEMAINE -> R.plurals.repet_semaine
            Frequence.MOIS -> R.plurals.repet_mois
            Frequence.ANNEE -> R.plurals.repet_annee
        },
        r.intervalle, r.intervalle,
    )
    val fin = when {
        // Dans le formulaire, une fin dans l'année en cours s'écrit sans l'année : « jusqu'au 30 juin » (maquette 46).
        r.jusquAu != null -> textes.getString(
            R.string.repet_jusqu_au,
            r.jusquAu.format(if (aujourdHui?.year == r.jusquAu.year) ecriture.jourDuMoisEtMois else ecriture.dateLongue),
        )
        r.fois != null -> textes.getQuantityString(R.plurals.repet_fois, r.fois, r.fois)
        else -> null
    }
    return listOfNotNull(rythme, ecrireQuandSeRepete(r, ecriture, textes), fin).joinToString(", ")
}

/** Le jour d'une répétition : « le mercredi », « le 17 », « le 3ᵉ mercredi ». Rien pour « chaque jour » et « chaque année ». */
internal fun ecrireQuandSeRepete(r: Repetition.Simple, ecriture: Ecriture, textes: Resources): String? {
    val langue = ecriture.langue
    return when (r.frequence) {
        Frequence.SEMAINE -> r.jours.takeIf { it.isNotEmpty() }?.let { jours ->
            textes.getString(
                R.string.repet_jours_de_semaine,
                enListe(jours.map { textes.getString(R.string.repet_jour_de_semaine, nomDuJour(it, langue)) }, textes),
            )
        }
        Frequence.MOIS -> {
            val avecRang = r.jours.singleOrNull()?.takeIf { it.rang != null }
            when {
                avecRang != null -> textes.getString(
                    R.string.repet_jours_du_mois,
                    textes.getString(
                        R.string.repet_rang_jour,
                        if (avecRang.rang == -1) textes.getString(R.string.repet_dernier) else ordinal(avecRang.rang ?: 1, langue),
                        nomDuJour(avecRang, langue),
                    ),
                )
                r.joursDuMois.isNotEmpty() -> textes.getString(
                    R.string.repet_jours_du_mois,
                    enListe(
                        r.joursDuMois.map {
                            if (it == -1) textes.getString(R.string.repet_dernier_jour)
                            else textes.getString(R.string.repet_jour_du_mois, numeroDuJour(it, langue))
                        },
                        textes,
                    ),
                )
                else -> null
            }
        }
        else -> null
    }
}

private fun nomDuJour(jour: JourDeRepetition, langue: Locale): String = jour.jour.getDisplayName(TextStyle.FULL, langue)

/** « a », « a et b », « a, b et c ». */
private fun enListe(elements: List<String>, textes: Resources): String = when (elements.size) {
    0 -> ""
    1 -> elements[0]
    else -> textes.getString(R.string.repet_et, elements.dropLast(1).joinToString(", "), elements.last())
}

/** Un rang : « 1ᵉʳ », « 2ᵉ » en français ; « 1st », « 2nd », « 3rd », « 4th » en anglais. */
internal fun ordinal(n: Int, langue: Locale): String = when (langue.language) {
    "fr" -> if (n == 1) "1ᵉʳ" else "${n}ᵉ"
    else -> n.toString() + when {
        n % 100 in 11..13 -> "th"
        n % 10 == 1 -> "st"
        n % 10 == 2 -> "nd"
        n % 10 == 3 -> "rd"
        else -> "th"
    }
}

/** Le numéro d'un jour du mois : « 1ᵉʳ », « 2 », « 17 » en français ; « 1st », « 17th » en anglais. */
private fun numeroDuJour(n: Int, langue: Locale): String =
    if (langue.language == "fr" && n != 1) n.toString() else ordinal(n, langue)

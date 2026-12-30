package io.github.auborddulit.mardimcfly.ecran

import android.content.res.Resources
import io.github.auborddulit.mardimcfly.R
import io.github.auborddulit.mardimcfly.calcul.Occurrence
import io.github.auborddulit.mardimcfly.calcul.decouperLeLieu
import io.github.auborddulit.mardimcfly.calcul.etendue
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter

// Le texte de la notification d'un rappel (maquettes 15, 51 et 52), vérifié mot pour mot dans EcritureDuRappelTest.

/**
 * La ligne sous le titre : « 10:00 – 11:30 · Visio » pour un événement d'aujourd'hui, et la date en
 * plus pour un autre jour : « Jeudi 18 juin · 08:00 – 10:00 · Gare de Lyon ». Le temps qui reste
 * n'y est pas écrit : c'est le téléphone qui le compte, en haut de la notification.
 */
internal fun ecrireLigneDuRappel(o: Occurrence, zone: ZoneId, aujourdHui: LocalDate, ecriture: Ecriture, textes: Resources): String {
    val e = etendue(o, zone)
    val debut = e.heureDebut?.format(ecriture.heure)
    val fin = e.heureFin?.format(ecriture.heure)
    val quand = when {
        debut != null && fin != null && e.nombreDeJours == 1 && e.premierJour == aujourdHui ->
            if (o.fin <= o.debut) debut else textes.getString(R.string.rappel_heures, debut, fin)
        o.journee && e.nombreDeJours > 1 -> {
            val memeAnnee = e.premierJour.year == aujourdHui.year && e.dernierJour.year == aujourdHui.year
            val entier = if (memeAnnee) ecriture.jourEtMois else ecriture.jourMoisEtAnnee
            // En français, le mois n'est écrit qu'une fois : « Du jeudi 18 au samedi 20 juin ».
            val memeMois = YearMonth.from(e.premierJour) == YearMonth.from(e.dernierJour)
            val premier = if (memeMois && ecriture.langue.language == "fr") DateTimeFormatter.ofPattern("EEEE d", ecriture.langue) else entier
            textes.getString(R.string.rappel_plusieurs_journees, e.premierJour.format(premier), e.dernierJour.format(entier), textes.getString(R.string.journee))
        }
        else -> ecrireQuand(o, zone, aujourdHui, ecriture, textes).joinToString(" ")
    }
    // Une adresse de visio est longue et illisible : le nom de l'endroit suffit s'il y en a un.
    val lieu = decouperLeLieu(o.lieu).endroit.ifBlank { o.lieu }.replace(Regex("\\s+"), " ").trim()
    return if (lieu.isEmpty()) quand else textes.getString(R.string.quand_jour_et_heure, quand, lieu)
}

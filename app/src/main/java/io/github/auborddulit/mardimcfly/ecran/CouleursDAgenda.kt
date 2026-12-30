package io.github.auborddulit.mardimcfly.ecran

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.mardimcfly.AgendaAffiche
import io.github.auborddulit.mardimcfly.calcul.couleurLisible

/**
 * La couleur de la barre, des blocs et des points d'un agenda. Mode « De l'app » : son accent du
 * kit. Mode « Des agendas » : sa couleur d'origine, ajustée si elle se voit mal sur une carte
 * (éclaircie en thème sombre, foncée en thème clair).
 */
@Composable
internal fun couleurDe(agenda: AgendaAffiche): Color {
    val origine = agenda.couleur ?: return Kit.teintes(agenda.accent).accent
    return couleurDOrigine(origine)
}

/** La couleur d'origine d'un agenda, telle qu'elle peut être dessinée dans le thème en cours. */
@Composable
internal fun couleurDOrigine(origine: Int): Color {
    val c = Kit.couleurs
    return Color(couleurLisible(origine, c.carte.toArgb(), c.sombre))
}

/**
 * La couleur du nom de l'agenda sous un titre : celle de son accent en mode « De l'app », du gris
 * en mode « Des agendas ». Un titre, lui, n'est jamais écrit dans la couleur de l'événement.
 */
@Composable
internal fun couleurDuNomDe(agenda: AgendaAffiche): Color =
    if (agenda.couleur == null) Kit.teintes(agenda.accent).texteDoux else Kit.couleurs.texteSecondaire

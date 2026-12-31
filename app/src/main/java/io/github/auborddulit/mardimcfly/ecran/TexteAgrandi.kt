package io.github.auborddulit.mardimcfly.ecran

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp

// Le texte suit la taille choisie dans le téléphone, et rien n'est coupé quand elle est grande
// (guide de style, § 11). Android va de 85 % à 200 %.

/** Le texte est nettement agrandi (130 % et plus) : les textes d'une ligne ont le droit d'en prendre plusieurs. */
@Composable
internal fun texteAgrandi(): Boolean = LocalDensity.current.fontScale >= 1.3f

/** Le texte est très agrandi (150 % et plus) : les titres ne tiennent plus dans les colonnes du mois. */
@Composable
internal fun texteTresAgrandi(): Boolean = LocalDensity.current.fontScale >= 1.5f

/** Le nombre de lignes d'un texte prévu sur une ligne : autant qu'il en faut quand le texte est agrandi. */
@Composable
internal fun lignesAuPlus(): Int = if (texteAgrandi()) Int.MAX_VALUE else 1

/** Une [taille] prévue pour un texte de taille [texte] : elle grandit avec lui, et ne rétrécit jamais. */
@Composable
internal fun suivreLeTexte(taille: Dp, texte: TextUnit): Dp =
    with(LocalDensity.current) { (taille * (texte.toDp() / texte.value.dp)).coerceAtLeast(taille) }

/** La place que prend un [texte] écrit sur une ligne, arrondie au-dessus. */
internal fun TextMeasurer.largeur(texte: String, style: TextStyle, densite: Density): Dp =
    with(densite) { measure(texte, style, softWrap = false, maxLines = 1).size.width.toDp() + 0.5.dp }

/**
 * Deux textes côte à côte, [debut] puis [fin]. S'il n'y a pas la place, c'est [debut] qui est
 * coupé : [fin] (le nom de l'agenda) reste lisible, et ne cède que s'il prend plus de 60 % de la ligne.
 */
@Composable
internal fun DebutPuisFin(modifier: Modifier = Modifier, debut: @Composable () -> Unit, fin: @Composable () -> Unit) {
    Layout(contents = listOf(debut, fin), modifier = modifier) { (debuts, fins), contraintes ->
        val libre = contraintes.copy(minWidth = 0, minHeight = 0)
        val total = contraintes.maxWidth
        val pourLeDebut = debuts.first().maxIntrinsicWidth(contraintes.maxHeight)
        val pourLaFin = maxOf(total - pourLeDebut, total * 6 / 10)
        val placeFin = fins.first().measure(libre.copy(maxWidth = pourLaFin))
        val placeDebut = debuts.first().measure(libre.copy(maxWidth = total - placeFin.width))
        layout(placeDebut.width + placeFin.width, maxOf(placeDebut.height, placeFin.height)) {
            placeDebut.place(0, 0)
            placeFin.place(placeDebut.width, 0)
        }
    }
}

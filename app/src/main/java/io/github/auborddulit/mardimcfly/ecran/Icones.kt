package io.github.auborddulit.mardimcfly.ecran

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import io.github.auborddulit.mardimcfly.calcul.tracesDeLIcone

/**
 * Les icônes propres à Mardi McFly, dessinées au trait comme celles du kit
 * (24 × 24, trait de 1,8, bouts ronds). Elles prennent la couleur qu'on leur donne.
 */
object Icones {
    /** Onglet Agenda : une liste. */
    val Agenda: ImageVector by lazy { icone("Agenda", "M5 7.5h14M5 12h14M5 16.5h9") }

    /** Effacer ce qui est écrit dans un champ. */
    val Croix: ImageVector by lazy { icone("Croix", "M6 6l12 12M18 6L6 18") }

    /** Onglet Semaine : des colonnes. */
    val Semaine: ImageVector by lazy {
        icone(
            "Semaine",
            "M6.5 5.5h11a2.5 2.5 0 0 1 2.5 2.5v8a2.5 2.5 0 0 1-2.5 2.5h-11A2.5 2.5 0 0 1 4 16V8a2.5 2.5 0 0 1 2.5-2.5z",
            "M9.3 5.5v13M14.7 5.5v13",
        )
    }

    /** Onglet Mois, et « Tes agendas » : un calendrier. */
    val Calendrier: ImageVector by lazy {
        icone(
            "Calendrier",
            "M6.5 5.5h11a2.5 2.5 0 0 1 2.5 2.5v9a2.5 2.5 0 0 1-2.5 2.5h-11A2.5 2.5 0 0 1 4 17V8a2.5 2.5 0 0 1 2.5-2.5z",
            "M4 10h16",
            "M8.5 3.5v4M15.5 3.5v4",
        )
    }

    val Cadenas: ImageVector by lazy {
        icone(
            "Cadenas",
            "M8 10.5h8a2.5 2.5 0 0 1 2.5 2.5v4.5a2.5 2.5 0 0 1-2.5 2.5H8a2.5 2.5 0 0 1-2.5-2.5V13A2.5 2.5 0 0 1 8 10.5z",
            "M8.5 10.5V8a3.5 3.5 0 0 1 7 0v2.5",
        )
    }

    val Cloche: ImageVector by lazy {
        icone("Cloche", "M6.5 16.5V11a5.5 5.5 0 0 1 11 0v5.5l1.5 2h-14z", "M10 20.5a2.2 2.2 0 0 0 4 0")
    }

    /** Détail d'un événement : le lieu. */
    val Lieu: ImageVector by lazy {
        icone("Lieu", "M12 21s-6.5-6-6.5-11a6.5 6.5 0 0 1 13 0c0 5-6.5 11-6.5 11z", "M14.3 10a2.3 2.3 0 1 1-4.6 0a2.3 2.3 0 0 1 4.6 0z")
    }

    /** Détail d'un événement : la répétition. */
    val Repetition: ImageVector by lazy {
        icone("Repetition", "M19.5 12a7.5 7.5 0 0 1-13 5M4.5 12a7.5 7.5 0 0 1 13-5", "M18 3.5v4h-4M6 20.5v-4h4")
    }

    /** Détail d'un événement : les invités. */
    val Invites: ImageVector by lazy {
        icone(
            "Invites",
            "M12.7 8.5a3.2 3.2 0 1 1-6.4 0a3.2 3.2 0 0 1 6.4 0z",
            "M3.5 19.5c0-3.3 2.7-5.5 6-5.5s6 2.2 6 5.5",
            "M15.5 5.6a3.2 3.2 0 0 1 0 5.8M17.5 14.5c1.9.7 3 2.6 3 5",
        )
    }

    /** Détail d'un événement : la note. */
    val Note: ImageVector by lazy { icone("Note", "M5 7h14M5 11h14M5 15h14M5 19h9") }

    private val jours = arrayOfNulls<ImageVector>(32)

    /**
     * L'icône de l'app avec le [jour] du mois écrit dans ses deux cases (1 à 31), comme sur les
     * maquettes. Mêmes tracés que branding/arcticons/ (grille de 48).
     */
    fun jour(jour: Int): ImageVector {
        val n = jour.coerceIn(1, 31)
        return jours[n] ?: ImageVector.Builder("Jour$n", 48.dp, 48.dp, 48f, 48f).apply {
            tracesDeLIcone(n).forEach { trace(it, 1.5f) }
        }.build().also { jours[n] = it }
    }

    private fun icone(nom: String, vararg chemins: String): ImageVector =
        ImageVector.Builder(nom, 24.dp, 24.dp, 24f, 24f).apply {
            chemins.forEach { trace(it, 1.8f) }
        }.build()

    private fun ImageVector.Builder.trace(chemin: String, epaisseur: Float) {
        addPath(
            pathData = addPathNodes(chemin),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = epaisseur,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
    }
}

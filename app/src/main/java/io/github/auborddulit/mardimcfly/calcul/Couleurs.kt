package io.github.auborddulit.mardimcfly.calcul

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

// Mode « De l'app » : chaque agenda est rangé dans l'un des six accents du kit,
// d'abord le plus proche de sa couleur d'origine. Du code sans écran, couvert par des tests.

/** La teinte d'une couleur sur le cercle des couleurs (0 à 360), ou rien pour un gris, un noir ou un blanc. */
fun teinte(rvb: Int): Float? {
    val r = (rvb shr 16 and 0xFF) / 255f
    val v = (rvb shr 8 and 0xFF) / 255f
    val b = (rvb and 0xFF) / 255f
    val maxi = max(r, max(v, b))
    val mini = min(r, min(v, b))
    val ecart = maxi - mini
    // Trop gris, trop sombre : la teinte ne veut plus rien dire.
    if (maxi < 0.12f || ecart / maxi < 0.12f) return null
    val t = when (maxi) {
        r -> ((v - b) / ecart).mod(6f)
        v -> (b - r) / ecart + 2f
        else -> (r - v) / ecart + 4f
    }
    return (t * 60f).mod(360f)
}

/** L'écart entre deux teintes, par le plus court chemin autour du cercle (0 à 180). */
fun ecartDeTeinte(a: Float, b: Float): Float {
    val d = abs(a - b) % 360f
    return if (d > 180f) 360f - d else d
}

/**
 * Parmi [palette] (nom de l'accent → sa couleur), le nom de l'accent le plus proche de [couleur].
 * Une couleur sans teinte (gris, noir, blanc) reçoit le premier accent de la palette.
 */
fun <T> accentLePlusProche(couleur: Int, palette: List<Pair<T, Int>>): T {
    require(palette.isNotEmpty())
    val t = teinte(couleur) ?: return palette.first().first
    return palette.minBy { (_, c) -> teinte(c)?.let { ecartDeTeinte(t, it) } ?: Float.MAX_VALUE }.first
}

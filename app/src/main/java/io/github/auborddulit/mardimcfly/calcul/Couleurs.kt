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

// Mode « Des agendas » : la barre, les blocs et les points prennent la couleur de l'agenda. Si elle
// se voit mal sur le fond (moins de 3:1), elle est éclaircie en thème sombre, foncée en thème clair.

/** La clarté d'une couleur, de 0 (noir) à 1 (blanc), telle que la définissent les règles d'accessibilité (WCAG). */
fun clarte(rvb: Int): Double {
    fun canal(v: Int): Double {
        val x = v / 255.0
        return if (x <= 0.03928) x / 12.92 else Math.pow((x + 0.055) / 1.055, 2.4)
    }
    return 0.2126 * canal(rvb shr 16 and 0xFF) + 0.7152 * canal(rvb shr 8 and 0xFF) + 0.0722 * canal(rvb and 0xFF)
}

/** Le contraste entre deux couleurs, de 1 (les mêmes) à 21 (noir sur blanc). */
fun contraste(a: Int, b: Int): Double {
    val ca = clarte(a)
    val cb = clarte(b)
    return (max(ca, cb) + 0.05) / (min(ca, cb) + 0.05)
}

/** Le contraste en dessous duquel une couleur d'agenda est ajustée. */
const val CONTRASTE_MINIMUM = 3.0

/**
 * La [couleur] d'un agenda, telle qu'elle peut être dessinée sur le [fond] : inchangée si elle s'y
 * voit bien, sinon mêlée de blanc (thème [sombre]) ou de noir (thème clair), par petits pas, juste
 * assez pour atteindre 3:1. La transparence de la couleur d'origine est ignorée.
 */
fun couleurLisible(couleur: Int, fond: Int, sombre: Boolean): Int {
    val vers = if (sombre) 0xFFFFFF else 0x000000
    var pas = 0
    var essai = couleur and 0xFFFFFF
    while (contraste(essai, fond) < CONTRASTE_MINIMUM && pas < 50) {
        pas++
        essai = melange(couleur, vers, pas / 50f)
    }
    return essai or (0xFF shl 24)
}

private fun melange(couleur: Int, vers: Int, part: Float): Int {
    fun canal(decalage: Int): Int {
        val a = couleur shr decalage and 0xFF
        val b = vers shr decalage and 0xFF
        return Math.round(a + (b - a) * part)
    }
    return (canal(16) shl 16) or (canal(8) shl 8) or canal(0)
}

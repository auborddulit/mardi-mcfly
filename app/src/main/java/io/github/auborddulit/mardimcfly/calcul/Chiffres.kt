package io.github.auborddulit.mardimcfly.calcul

// L'icône de l'app, dessinée trait par trait : un calendrier de bureau, une barre de reliure
// au-dessus de deux cases, et deux chiffres à segments penchés. Mêmes tracés que
// branding/arcticons/ (grille de 48 × 48), ce que vérifie ChiffresTest.

/** Le calendrier sans ses chiffres : la barre de reliure, ses deux anneaux, les deux cases. */
val CADRE_ICONE: List<String> = listOf(
    "M9.5 8.5h29a3 3 0 0 1 3 3v1a3 3 0 0 1-3 3h-29a3 3 0 0 1-3-3v-1a3 3 0 0 1 3-3Z",
    "M14.5 10.5v3",
    "M33.5 10.5v3",
    "M9.5 17.5h10a3 3 0 0 1 3 3v17a3 3 0 0 1-3 3h-10a3 3 0 0 1-3-3v-17a3 3 0 0 1 3-3Z",
    "M28.5 17.5h10a3 3 0 0 1 3 3v17a3 3 0 0 1-3 3h-10a3 3 0 0 1-3-3v-17a3 3 0 0 1 3-3Z",
)

/** Les sept segments d'un chiffre, dans l'ordre des dessins : trois barres, puis quatre montants. */
private enum class Segment(val x1: Int, val y1: Int, val x2: Int, val y2: Int) {
    HAUT(1291, 2250, 1791, 2250),
    MILIEU(1200, 2900, 1700, 2900),
    BAS(1109, 3550, 1609, 3550),
    HAUT_GAUCHE(1177, 2350, 1114, 2800),
    HAUT_DROITE(1877, 2350, 1814, 2800),
    BAS_GAUCHE(1086, 3000, 1023, 3450),
    BAS_DROITE(1786, 3000, 1723, 3450),
}

private val SEGMENTS_DU_CHIFFRE: List<Set<Segment>> = Segment.entries.let { s ->
    fun de(vararg lesquels: Segment) = lesquels.toSet()
    listOf(
        /* 0 */ s.toSet() - Segment.MILIEU,
        /* 1 */ de(Segment.HAUT_DROITE, Segment.BAS_DROITE),
        /* 2 */ de(Segment.HAUT, Segment.HAUT_DROITE, Segment.MILIEU, Segment.BAS_GAUCHE, Segment.BAS),
        /* 3 */ de(Segment.HAUT, Segment.HAUT_DROITE, Segment.MILIEU, Segment.BAS_DROITE, Segment.BAS),
        /* 4 */ de(Segment.HAUT_GAUCHE, Segment.HAUT_DROITE, Segment.MILIEU, Segment.BAS_DROITE),
        /* 5 */ de(Segment.HAUT, Segment.HAUT_GAUCHE, Segment.MILIEU, Segment.BAS_DROITE, Segment.BAS),
        /* 6 */ s.toSet() - Segment.HAUT_DROITE,
        /* 7 */ de(Segment.HAUT, Segment.HAUT_DROITE, Segment.BAS_DROITE),
        /* 8 */ s.toSet(),
        /* 9 */ s.toSet() - Segment.BAS_GAUCHE,
    )
}

/** Décalage de la case de droite par rapport à celle de gauche, en centièmes. */
private const val CASE_DE_DROITE = 1900

private fun centiemes(n: Int): String {
    val entier = n / 100
    val reste = n % 100
    return when {
        reste == 0 -> "$entier"
        reste % 10 == 0 -> "$entier.${reste / 10}"
        else -> "$entier.${reste.toString().padStart(2, '0')}"
    }
}

/** Les tracés d'un [chiffre] (0 à 9), dans la case de gauche ou de droite. */
fun tracesDuChiffre(chiffre: Int, aDroite: Boolean): List<String> {
    require(chiffre in 0..9)
    val dx = if (aDroite) CASE_DE_DROITE else 0
    return Segment.entries.filter { it in SEGMENTS_DU_CHIFFRE[chiffre] }.map {
        "M${centiemes(it.x1 + dx)} ${centiemes(it.y1)}L${centiemes(it.x2 + dx)} ${centiemes(it.y2)}"
    }
}

/** Tous les tracés de l'icône pour un [jour] du mois (1 à 31) : le cadre, puis les deux chiffres. */
fun tracesDeLIcone(jour: Int): List<String> {
    require(jour in 1..31)
    return CADRE_ICONE + tracesDuChiffre(jour / 10, aDroite = false) + tracesDuChiffre(jour % 10, aDroite = true)
}

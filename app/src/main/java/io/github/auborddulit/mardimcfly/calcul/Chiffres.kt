package io.github.auborddulit.mardimcfly.calcul

// L'icône de l'app, dessinée trait par trait : un calendrier de bureau, une barre de reliure
// au-dessus de deux cases, et deux chiffres à segments penchés. Mêmes tracés que
// branding/arcticons/ (grille de 48 × 48), ce que vérifie ChiffresTest.

/** Le calendrier sans ses chiffres : la barre de reliure, ses deux anneaux, les deux cases. */
val CADRE_ICONE: List<String> = listOf(
    "M6 4.5h36a3.5 3.5 0 0 1 3.5 3.5v1a3.5 3.5 0 0 1-3.5 3.5h-36a3.5 3.5 0 0 1-3.5-3.5v-1a3.5 3.5 0 0 1 3.5-3.5Z",
    "M12.5 6.5v4",
    "M35.5 6.5v4",
    "M6 15.5h13a3.5 3.5 0 0 1 3.5 3.5v21a3.5 3.5 0 0 1-3.5 3.5h-13a3.5 3.5 0 0 1-3.5-3.5v-21a3.5 3.5 0 0 1 3.5-3.5Z",
    "M29 15.5h13a3.5 3.5 0 0 1 3.5 3.5v21a3.5 3.5 0 0 1-3.5 3.5h-13a3.5 3.5 0 0 1-3.5-3.5v-21a3.5 3.5 0 0 1 3.5-3.5Z",
)

/** Les sept segments d'un chiffre, dans l'ordre des dessins : trois barres, puis quatre montants. */
private enum class Segment(val x1: Int, val y1: Int, val x2: Int, val y2: Int) {
    HAUT(1062, 2150, 1662, 2150),
    MILIEU(950, 2950, 1550, 2950),
    BAS(838, 3750, 1438, 3750),
    HAUT_GAUCHE(920, 2275, 843, 2825),
    HAUT_DROITE(1770, 2275, 1693, 2825),
    BAS_GAUCHE(808, 3075, 731, 3625),
    BAS_DROITE(1658, 3075, 1581, 3625),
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
private const val CASE_DE_DROITE = 2300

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

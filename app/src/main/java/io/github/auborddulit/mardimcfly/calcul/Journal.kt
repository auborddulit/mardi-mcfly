package io.github.auborddulit.mardimcfly.calcul

// L'écran « Quoi de neuf » lit le journal des changements du dépôt (CHANGELOG.md), rangé ainsi :
// « ## version — date », puis « ### Français » et « ### English », chacun avec sa liste de lignes.

/** Une version du journal : son numéro (« 0.1 ») et ses nouveautés, dans une langue. */
data class VersionDuJournal(val numero: String, val nouveautes: List<String>)

/**
 * Les versions du [journal], de la plus récente à la plus ancienne, dans la langue voulue
 * ([francais] ou anglais). Une version sans rien dans cette langue n'est pas rendue.
 */
fun lireLeJournal(journal: String, francais: Boolean): List<VersionDuJournal> {
    val versions = ArrayList<VersionDuJournal>()
    var numero: String? = null
    var bonneLangue = false
    var lignes = ArrayList<String>()

    fun ranger() {
        val n = numero
        if (n != null && lignes.isNotEmpty()) versions.add(VersionDuJournal(n, lignes))
        lignes = ArrayList()
    }

    for (brute in journal.lines()) {
        val ligne = brute.trim()
        when {
            ligne.startsWith("### ") -> {
                val langue = ligne.removePrefix("### ").trim().lowercase()
                bonneLangue = if (francais) langue.startsWith("fran") else langue.startsWith("engl")
            }
            ligne.startsWith("## ") -> {
                ranger()
                // « 0.1 — en cours », « 0.2 — 2027-01-15 » : seul le numéro est gardé.
                numero = ligne.removePrefix("## ").split(" — ", " - ", " – ").first().trim()
                bonneLangue = false
            }
            ligne.startsWith("# ") -> Unit
            bonneLangue && (ligne.startsWith("- ") || ligne.startsWith("* ")) -> lignes.add(ligne.drop(2).trim())
            // Une ligne qui continue la précédente.
            bonneLangue && ligne.isNotEmpty() && lignes.isNotEmpty() -> lignes[lignes.lastIndex] = lignes.last() + " " + ligne
        }
    }
    ranger()
    return versions
}

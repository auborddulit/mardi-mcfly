package io.github.auborddulit.mardimcfly.calcul

import java.text.Normalizer
import java.time.ZoneId
import java.util.Locale

// Chercher un événement par son titre ou son lieu : du code sans écran, couvert par des tests (RechercheTest).

/** Un événement tel que le téléphone le range : une seule fois, même s'il se répète. */
data class Fiche(
    /** L'événement et ses heures ; celles du tout premier passage s'il se répète. */
    val premier: Occurrence,
    val repete: Boolean,
    /** Pour un passage modifié à part : le numéro de sa série. */
    val serie: Long? = null,
    /** La fin du dernier passage d'une série qui s'arrête, si le téléphone la connaît. */
    val dernier: Long? = null,
)

/** Les événements trouvés, rangés par jour : le plus proche d'aujourd'hui en premier dans les deux listes. */
data class Trouves(
    val aVenir: List<JourAgenda>,
    val passes: List<JourAgenda>,
    /** Les numéros des événements qui se répètent : une seule ligne les résume. */
    val repetes: Set<Long> = emptySet(),
) {
    val nombre: Int get() = (aVenir + passes).sumOf { it.lignes.size }
}

private val ACCENTS = Regex("\\p{Mn}+")
private val ESPACES = Regex("\\s+")

/** Un texte sans majuscules ni accents : « Fête » et « fete » se valent. */
fun simplifier(texte: String): String = Normalizer.normalize(texte, Normalizer.Form.NFD).replace(ACCENTS, "")
    .lowercase(Locale.ROOT).replace("œ", "oe").replace("æ", "ae").replace('’', '\'')

/** Les mots cherchés, simplifiés. Vide si rien n'est écrit. */
fun motsCherches(saisie: String): List<String> = simplifier(saisie).split(ESPACES).filter { it.isNotEmpty() }

/** Vrai si chaque mot se trouve dans le titre ou dans le lieu, dans n'importe quel ordre. */
fun correspond(o: Occurrence, mots: List<String>): Boolean {
    val titre = simplifier(o.titre)
    val lieu = simplifier(o.lieu)
    return mots.isNotEmpty() && mots.all { it in titre || it in lieu }
}

/** Vrai si l'événement n'est pas encore fini. */
fun estAVenir(o: Occurrence, maintenant: Long, zone: ZoneId): Boolean =
    vraieFin(o, zone) > maintenant || vraiDebut(o, zone) >= maintenant

/** Entre plusieurs passages d'une série, celui à montrer : le prochain, sinon le dernier. */
fun passageAMontrer(passages: List<Occurrence>, maintenant: Long, zone: ZoneId): Occurrence? =
    passages.filter { estAVenir(it, maintenant, zone) }.minByOrNull { vraiDebut(it, zone) }
        ?: passages.maxByOrNull { vraiDebut(it, zone) }

/**
 * Range les [fiches] qui correspondent aux [mots]. Un événement qui se répète n'apparaît qu'une
 * fois : [passages] donne ses passages connus (au moins le prochain, ou le dernier). Un passage
 * modifié à part compte avec sa série si elle correspond aussi, et tout seul sinon.
 */
fun ranger(fiches: List<Fiche>, mots: List<String>, passages: Map<Long, List<Occurrence>>, maintenant: Long, zone: ZoneId): Trouves {
    val trouvees = fiches.filter { correspond(it.premier, mots) }
    val series = trouvees.filter { it.repete }.map { it.premier.idEvenement }.toSet()
    val aPart = trouvees.filter { it.serie in series }.groupBy({ it.serie }, { it.premier })
    val seuls = trouvees.filter { !it.repete && it.serie !in series }.map { it.premier }
    val resumes = series.mapNotNull { id -> passageAMontrer(passages[id].orEmpty() + aPart[id].orEmpty(), maintenant, zone) }
    val (aVenir, passes) = (seuls + resumes).partition { estAVenir(it, maintenant, zone) }
    return Trouves(
        aVenir = parPremierJour(aVenir, zone).sortedBy { it.jour },
        passes = parPremierJour(passes, zone).sortedByDescending { it.jour },
        repetes = resumes.map { it.idEvenement }.toSet(),
    )
}

/** Une ligne par événement, sous son premier jour, même s'il en couvre plusieurs. */
private fun parPremierJour(occurrences: List<Occurrence>, zone: ZoneId): List<JourAgenda> = occurrences
    .map { o -> etendue(o, zone).premierJour.let { lignes(o, zone, it, it).single() } }
    .groupBy { it.jour }
    .map { (jour, lignes) -> JourAgenda(jour, lignes.sortedWith(ordreDesLignes)) }

private val DUREE = Regex("([+-])?P(?:(\\d+)W)?(?:(\\d+)D)?(?:T?(?:(\\d+)H)?(?:(\\d+)M)?(?:(\\d+)S)?)?")

/** Une durée écrite par le téléphone (« PT1H », « P3600S », « P1D »), en millisecondes ; 0 si elle est illisible. */
fun lireDuree(ecrite: String?): Long {
    val lue = DUREE.matchEntire(ecrite.orEmpty().trim()) ?: return 0
    val (signe, semaines, jours, heures, minutes, secondes) = lue.destructured
    if (signe == "-") return 0
    fun n(texte: String) = texte.toLongOrNull() ?: 0
    return ((((n(semaines) * 7 + n(jours)) * 24 + n(heures)) * 60 + n(minutes)) * 60 + n(secondes)) * 1000
}

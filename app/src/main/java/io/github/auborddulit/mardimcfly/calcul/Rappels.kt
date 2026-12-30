package io.github.auborddulit.mardimcfly.calcul

import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

// Quels rappels doivent sonner : du code sans écran, couvert par des tests (RappelsTest).

private const val MINUTE = 60_000L
private const val HEURE = 60 * MINUTE
private const val JOUR = 24 * HEURE

/**
 * Jusqu'à quand un rappel découvert en retard sonne quand même : un événement ajouté à 9:45 par
 * une synchronisation, avec un rappel prévu à 9:30. C'est aussi la limite du téléphone.
 */
const val RETARD_ACCEPTE = 2 * HEURE

/** De combien de temps l'app note les rappels d'avance, pour les rattraper si le téléphone est éteint. */
const val RAPPELS_D_AVANCE = 8 * JOUR

/** Un rappel d'un passage d'un événement : il sonne [minutes] avant le début (négatif : après). */
data class Rappel(
    val passage: Occurrence,
    val minutes: Int,
    /** Le numéro de la série pour un passage modifié à part, celui de l'événement sinon. */
    val serie: Long = passage.idEvenement,
) {
    /**
     * Ce qui distingue ce rappel de tous les autres. Un passage mis à part garde la clé qu'il avait
     * dans sa série : modifier sa note ne fait pas sonner son rappel une deuxième fois.
     */
    val cle: String get() = "$serie/${passage.debut}/$minutes"
}

/** Le vrai début d'un passage. Une « Journée » commence à minuit dans le fuseau [zone] du téléphone. */
fun vraiDebut(o: Occurrence, zone: ZoneId): Long = if (o.journee) minuitIci(o.debut, zone) else o.debut

/** La vraie fin d'un passage. */
fun vraieFin(o: Occurrence, zone: ZoneId): Long {
    val fin = maxOf(o.debut, o.fin)
    return if (o.journee) minuitIci(fin, zone) else fin
}

private fun minuitIci(instant: Long, zone: ZoneId): Long =
    Instant.ofEpochMilli(instant).atZone(ZoneOffset.UTC).toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()

/**
 * L'heure où sonne un rappel. Pour une « Journée », c'est une heure de la montre : « le jour même à
 * 9:00 » sonne à 9:00, même le jour du changement d'heure.
 */
fun quandSonne(r: Rappel, zone: ZoneId): Long {
    if (!r.passage.journee) return r.passage.debut - r.minutes * MINUTE
    return Instant.ofEpochMilli(r.passage.debut).atZone(ZoneOffset.UTC).toLocalDate().atStartOfDay()
        .minusMinutes(r.minutes.toLong()).atZone(zone).toInstant().toEpochMilli()
}

/** Une notification affichée et pas encore vue : quel passage, et quand son rappel a sonné. */
data class RappelAffiche(val idEvenement: Long, val debut: Long, val sonneA: Long)

/** Ce que l'app retient d'une vérification à l'autre, pour ne perdre aucun rappel et n'en répéter aucun. */
data class MemoireDesRappels(
    /** Les rappels déjà sonnés (leur clé), et l'heure où ils devaient sonner. */
    val sonnes: Map<String, Long> = emptyMap(),
    /** Les rappels à venir déjà connus. S'ils sont passés à la vérification suivante, c'est qu'ils ont été manqués. */
    val attendus: Set<String> = emptySet(),
    /** Les notifications affichées, pas encore vues. */
    val affiches: List<RappelAffiche> = emptyList(),
)

/** Le résultat d'une vérification. */
data class Verification(
    /** Les rappels à faire sonner maintenant, un seul par passage, du plus ancien au plus récent. */
    val aSonner: List<Rappel>,
    val memoire: MemoireDesRappels,
    /** L'heure du prochain rappel connu, s'il y en a un dans les jours qui viennent. */
    val prochain: Long?,
)

/**
 * Décide quels [rappels] doivent sonner à l'instant [maintenant] :
 * - un rappel déjà sonné ne sonne plus jamais ;
 * - un rappel attendu dont l'heure est passée sonne toujours, même si le téléphone était éteint et
 *   même si l'événement est fini ;
 * - un rappel que l'app découvre en retard ne sonne que s'il a moins de deux heures et si l'événement
 *   n'est pas fini : ajouter un événement passé, ou un rappel « 1 semaine avant » pour demain, ne
 *   fait rien sonner.
 */
fun verifierLesRappels(rappels: List<Rappel>, memoire: MemoireDesRappels, maintenant: Long, zone: ZoneId): Verification {
    val dates = rappels.distinctBy { it.cle }.map { it to quandSonne(it, zone) }.sortedBy { it.second }
    val dus = dates.filter { (r, quand) ->
        quand <= maintenant && quand > maintenant - RAPPELS_D_AVANCE && r.cle !in memoire.sonnes &&
            (r.cle in memoire.attendus || decouvertATemps(r, quand, maintenant, zone))
    }
    val aVenir = dates.filter { it.second > maintenant }
    // Un événement a deux rappels manqués : une seule notification, celle du plus récent.
    val aSonner = dus.asReversed().distinctBy { (r, _) -> r.passage.idEvenement to r.passage.debut }.asReversed()
    val touches = aSonner.map { (r, _) -> r.passage.idEvenement to r.passage.debut }.toSet()
    return Verification(
        aSonner = aSonner.map { it.first },
        memoire = MemoireDesRappels(
            sonnes = memoire.sonnes.filterValues { it > maintenant - RAPPELS_D_AVANCE } + dus.associate { (r, quand) -> r.cle to quand },
            attendus = aVenir.filter { it.second <= maintenant + RAPPELS_D_AVANCE }.map { it.first.cle }.toSet(),
            affiches = memoire.affiches.filter { (it.idEvenement to it.debut) !in touches } +
                aSonner.map { (r, quand) -> RappelAffiche(r.passage.idEvenement, r.passage.debut, quand) },
        ),
        prochain = aVenir.firstOrNull()?.second,
    )
}

private fun decouvertATemps(r: Rappel, quand: Long, maintenant: Long, zone: ZoneId): Boolean {
    val fin = vraieFin(r.passage, zone)
    // Un rappel réglé pour sonner après la fin sonne quand même.
    return quand >= maintenant - RETARD_ACCEPTE && (fin > maintenant || quand >= fin)
}

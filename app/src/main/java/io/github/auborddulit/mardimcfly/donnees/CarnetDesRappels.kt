package io.github.auborddulit.mardimcfly.donnees

import android.content.Context
import android.util.AtomicFile
import io.github.auborddulit.mardimcfly.calcul.MemoireDesRappels
import io.github.auborddulit.mardimcfly.calcul.RappelAffiche
import java.io.File
import java.io.IOException

/**
 * Garde la [MemoireDesRappels] sur le téléphone, pour qu'elle survive à la fermeture de l'app et au
 * redémarrage. Le fichier ne contient que des numéros et des heures, aucun titre, et il reste hors
 * des sauvegardes : ces numéros n'ont de sens que sur ce téléphone.
 */
class CarnetDesRappels(context: Context) {
    private val fichier = AtomicFile(File(context.noBackupFilesDir, "rappels.txt"))

    /** Un fichier absent ou abîmé donne une mémoire vide. */
    fun lire(): MemoireDesRappels {
        val lignes = try {
            fichier.openRead().bufferedReader().use { it.readLines() }
        } catch (e: IOException) {
            return MemoireDesRappels()
        }
        val sonnes = HashMap<String, Long>()
        val attendus = HashSet<String>()
        val affiches = ArrayList<RappelAffiche>()
        for (ligne in lignes) {
            val mots = ligne.split(' ')
            when (mots[0]) {
                SONNE -> mots.getOrNull(2)?.toLongOrNull()?.let { sonnes[mots[1]] = it }
                ATTENDU -> mots.getOrNull(1)?.let(attendus::add)
                AFFICHE -> mots.drop(1).mapNotNull(String::toLongOrNull).takeIf { it.size == 3 }
                    ?.let { (id, debut, sonneA) -> affiches.add(RappelAffiche(id, debut, sonneA)) }
            }
        }
        return MemoireDesRappels(sonnes, attendus, affiches)
    }

    fun ecrire(m: MemoireDesRappels) {
        val texte = buildString {
            m.sonnes.forEach { (cle, quand) -> append("$SONNE $cle $quand\n") }
            m.attendus.forEach { append("$ATTENDU $it\n") }
            m.affiches.forEach { append("$AFFICHE ${it.idEvenement} ${it.debut} ${it.sonneA}\n") }
        }
        val sortie = fichier.startWrite()
        try {
            sortie.write(texte.toByteArray())
            fichier.finishWrite(sortie)
        } catch (e: IOException) {
            fichier.failWrite(sortie)
            throw e
        }
    }

    private companion object {
        const val SONNE = "sonne"
        const val ATTENDU = "attendu"
        const val AFFICHE = "affiche"
    }
}

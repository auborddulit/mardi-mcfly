package io.github.auborddulit.mardimcfly.rappels

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlin.concurrent.thread

/**
 * Écoute les annonces du téléphone : un rappel doit sonner, un agenda a changé, le téléphone vient de
 * redémarrer, l'app vient d'être mise à jour, l'heure, le fuseau ou la langue ont changé. Chacune
 * lance la même vérification : l'app relit les rappels et ne fait sonner que ceux qui le doivent.
 */
class AnnoncesDuTelephone : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = horsDeLEcran { Rappels(context).verifier() }
}

/** Les actions de l'app elle-même : « Vu » ou une notification balayée, et l'alarme de secours. Aucune autre app ne peut l'appeler. */
class RappelVu : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = horsDeLEcran {
        when (intent.action) {
            Rappels.VU -> Rappels.passageDe(intent)?.let { (id, debut) -> Rappels(context).vu(id, debut) }
            Rappels.VERIFIER -> Rappels(context).verifier()
        }
    }
}

private fun BroadcastReceiver.horsDeLEcran(travail: () -> Unit) {
    // Absent seulement dans les tests, qui appellent l'écoute sans passer par le téléphone.
    val suite: BroadcastReceiver.PendingResult? = goAsync()
    thread(name = "rappels") {
        try {
            travail()
        } finally {
            suite?.finish()
        }
    }
}

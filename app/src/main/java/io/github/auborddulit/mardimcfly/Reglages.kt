package io.github.auborddulit.mardimcfly

import android.content.Context

/** Les réglages de l'app, gardés sur le téléphone. L'app n'a pas d'autre donnée à elle. */
class Reglages(context: Context) {
    private val prefs = context.getSharedPreferences("reglages", Context.MODE_PRIVATE)

    /** Vrai une fois que l'utilisateur a répondu à l'écran du premier lancement. */
    var premierLancementVu: Boolean
        get() = prefs.getBoolean("premier_lancement_vu", false)
        set(valeur) = prefs.edit().putBoolean("premier_lancement_vu", valeur).apply()
}

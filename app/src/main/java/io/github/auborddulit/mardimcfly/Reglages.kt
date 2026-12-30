package io.github.auborddulit.mardimcfly

import android.content.Context
import io.github.auborddulit.kit.Accent
import io.github.auborddulit.kit.ModeTheme
import java.time.DayOfWeek

/** Les réglages de l'app, gardés sur le téléphone. L'app n'a pas d'autre donnée à elle. */
class Reglages(context: Context) {
    private val prefs = context.getSharedPreferences("reglages", Context.MODE_PRIVATE)

    /** Vrai une fois que l'utilisateur a répondu à l'écran du premier lancement. */
    var premierLancementVu: Boolean
        get() = prefs.getBoolean("premier_lancement_vu", false)
        set(valeur) = prefs.edit().putBoolean("premier_lancement_vu", valeur).apply()

    /**
     * La dernière vue utilisée (« AGENDA », « SEMAINE » ou « MOIS ») : l'app se rouvre dessus.
     * Absente tant qu'aucun onglet n'a été touché.
     */
    var derniereVue: String?
        get() = prefs.getString("derniere_vue", null)
        set(valeur) = prefs.edit().putString("derniere_vue", valeur).apply()

    /**
     * L'agenda du dernier événement créé : le formulaire le propose pour le suivant. Absent tant
     * qu'aucun événement n'a été créé avec l'app.
     */
    var dernierAgenda: Long?
        get() = prefs.getLong("dernier_agenda", -1).takeIf { it >= 0 }
        set(valeur) = prefs.edit().apply { if (valeur == null) remove("dernier_agenda") else putLong("dernier_agenda", valeur) }.apply()

    /**
     * Vrai une fois que l'utilisateur a répondu à la demande des notifications, oui ou non : la carte
     * de l'accueil (maquette 16) ne revient plus. La ligne « Notifications » des réglages permet de changer d'avis.
     */
    var notificationsRepondues: Boolean
        get() = prefs.getBoolean("notifications_repondues", false)
        set(valeur) = prefs.edit().putBoolean("notifications_repondues", valeur).apply()

    /** Vrai si la question du téléphone a déjà été posée sans recevoir de réponse. */
    var notificationsSansReponse: Boolean
        get() = prefs.getBoolean("notifications_sans_reponse", false)
        set(valeur) = prefs.edit().putBoolean("notifications_sans_reponse", valeur).apply()

    /** « Thème » : Système, Clair ou Sombre. */
    var theme: ModeTheme
        get() = ModeTheme.depuisCle(prefs.getString("theme", null))
        set(valeur) = prefs.edit().putString("theme", valeur.cle).apply()

    /** « Couleur d'accent » : Système ou l'un des six accents du kit. */
    var accent: Accent
        get() = Accent.depuisCle(prefs.getString("accent", null))
        set(valeur) = prefs.edit().putString("accent", valeur.cle).apply()

    /**
     * « Couleurs des événements » : faux pour « De l'app » (chaque agenda est rangé dans l'un des
     * six accents du kit), vrai pour « Des agendas » (la couleur choisie dans chaque agenda).
     */
    var couleursDesAgendas: Boolean
        get() = prefs.getString("couleurs_des_evenements", null) == "agendas"
        set(valeur) = prefs.edit().putString("couleurs_des_evenements", if (valeur) "agendas" else "app").apply()

    /** « Premier jour de la semaine » : lundi ou dimanche. */
    var premierJour: DayOfWeek
        get() = if (prefs.getString("premier_jour", null) == "dimanche") DayOfWeek.SUNDAY else DayOfWeek.MONDAY
        set(valeur) = prefs.edit().putString("premier_jour", if (valeur == DayOfWeek.SUNDAY) "dimanche" else "lundi").apply()

    /** « Langue », pour Android 10 à 12 seulement : « fr », « en », ou rien pour suivre le téléphone. */
    var langue: String?
        get() = prefs.getString("langue", null)
        set(valeur) = prefs.edit().apply { if (valeur == null) remove("langue") else putString("langue", valeur) }.apply()

    /**
     * L'accent choisi à la main pour l'agenda [id] dans « Agendas affichés », ou rien tant que
     * l'app le range d'elle-même dans l'accent le plus proche de sa couleur d'origine.
     */
    fun accentDeLAgenda(id: Long): Accent? =
        prefs.getString("accent_agenda_$id", null)?.let { cle -> Accent.entries.firstOrNull { it.cle == cle && it != Accent.SYSTEME } }

    fun choisirLAccentDeLAgenda(id: Long, accent: Accent) = prefs.edit().putString("accent_agenda_$id", accent.cle).apply()
}

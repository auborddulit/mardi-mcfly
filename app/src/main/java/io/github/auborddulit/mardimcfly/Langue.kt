package io.github.auborddulit.mardimcfly

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/** Le réglage « Langue » : suivre le téléphone, ou écrire l'app en français ou en anglais. */
enum class Langue(val code: String?) {
    SYSTEME(null),
    FRANCAIS("fr"),
    ANGLAIS("en");

    companion object {
        fun depuisCode(code: String?): Langue = entries.firstOrNull { it.code != null && it.code == code } ?: SYSTEME
    }
}

/**
 * Lit et change la langue de l'app. À partir d'Android 13, c'est le téléphone qui la garde (le même
 * choix se voit dans ses réglages, à la page de l'app). Sur Android 10 à 12, l'app la garde
 * elle-même et l'applique à chaque ouverture ([contexte]).
 */
object Langues {
    fun choisie(context: Context): Langue =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val langues = context.getSystemService(LocaleManager::class.java).applicationLocales
            Langue.depuisCode(if (langues.isEmpty) null else langues[0].language)
        } else {
            Langue.depuisCode(Reglages(context).langue)
        }

    /** Applique la [langue] tout de suite : l'écran se redessine dans la nouvelle langue. */
    fun choisir(activite: Activity, langue: Langue) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            activite.getSystemService(LocaleManager::class.java).applicationLocales =
                if (langue.code == null) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(langue.code)
        } else {
            Reglages(activite).langue = langue.code
            activite.recreate()
        }
    }

    /** Android 10 à 12 : le contexte de l'écran, dans la langue choisie. Sans choix, ou à partir d'Android 13, [base] tel quel. */
    fun contexte(base: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return base
        val code = Reglages(base).langue ?: return base
        val configuration = Configuration(base.resources.configuration)
        configuration.setLocale(Locale.forLanguageTag(code))
        return base.createConfigurationContext(configuration)
    }
}

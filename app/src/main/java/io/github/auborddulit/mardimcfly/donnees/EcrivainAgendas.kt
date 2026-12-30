package io.github.auborddulit.mardimcfly.donnees

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.provider.CalendarContract

/**
 * Ce que l'app écrit dans le calendrier du téléphone. Pour l'instant, une seule chose : la case
 * « affiché » d'un agenda, commune à toutes les apps de calendrier. Rien ne sort du téléphone.
 */
class EcrivainAgendas(private val context: Context) {

    /**
     * Affiche ou cache l'agenda [id] dans le téléphone, puis relit pour vérifier. Rend vrai
     * seulement si le téléphone dit bien ce qui a été demandé : l'app n'affirme que ce qu'elle a vérifié.
     */
    fun afficher(id: Long, oui: Boolean): Boolean {
        val adresse = ContentUris.withAppendedId(CalendarContract.Calendars.CONTENT_URI, id)
        val valeurs = ContentValues().apply { put(CalendarContract.Calendars.VISIBLE, if (oui) 1 else 0) }
        return try {
            context.contentResolver.update(adresse, valeurs, null, null)
            context.contentResolver.query(adresse, arrayOf(CalendarContract.Calendars.VISIBLE), null, null, null)
                ?.use { c -> c.moveToFirst() && (c.getInt(0) != 0) == oui } ?: false
        } catch (e: SecurityException) {
            false
        } catch (e: RuntimeException) {
            false
        }
    }
}

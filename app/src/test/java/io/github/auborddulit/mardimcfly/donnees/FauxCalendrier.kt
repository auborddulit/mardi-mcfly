package io.github.auborddulit.mardimcfly.donnees

import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.CalendarContract

/**
 * Un faux calendrier du téléphone pour les tests, sans téléphone : il range les événements et
 * les rappels qu'on lui écrit et les rend à la lecture. Il peut aussi mal se conduire, pour
 * vérifier que l'app ne dit jamais « enregistré » sans l'avoir relu.
 */
class FauxCalendrier : ContentProvider() {
    val evenements = LinkedHashMap<Long, ContentValues>()
    /** Chaque rappel : le numéro de son événement, ses minutes et sa méthode. */
    val rappels = ArrayList<ContentValues>()
    /** Les agendas du téléphone, tels que l'app les lit. */
    val agendas = ArrayList<ContentValues>()
    /** Les colonnes touchées par chaque modification d'événement, dans l'ordre. */
    val modifications = ArrayList<Set<String>>()
    /** Le nombre d'écritures reçues (créations, modifications, suppressions), rappels compris. */
    var ecritures = 0

    /** Le téléphone refuse toute écriture, comme pour un accès retiré. */
    var refuse = false
    /** Le téléphone dit oui mais ne range rien. */
    var oublie = false
    /** Le téléphone range l'événement mais perd ses rappels. */
    var perdLesRappels = false
    /** Une suppression marque l'événement « supprimé » au lieu de l'enlever, comme pour un agenda synchronisé. */
    var marqueSupprime = false
    /** Une suppression est acceptée mais l'événement reste là. */
    var gardeTout = false

    private var suivant = 100L

    override fun onCreate() = true
    override fun getType(uri: Uri): String? = null

    private fun estUnEvenement(uri: Uri) = uri.pathSegments.firstOrNull() == "events"
    private fun estUnRappel(uri: Uri) = uri.pathSegments.firstOrNull() == "reminders"

    override fun insert(uri: Uri, values: ContentValues?): Uri? {
        if (refuse) throw SecurityException("écriture refusée")
        ecritures++
        val valeurs = ContentValues(values)
        return when {
            estUnEvenement(uri) -> {
                val id = suivant++
                if (!oublie) evenements[id] = valeurs.apply { put(CalendarContract.Events.DELETED, 0) }
                ContentUris.withAppendedId(uri, id)
            }
            estUnRappel(uri) -> {
                if (!oublie && !perdLesRappels) rappels.add(valeurs)
                ContentUris.withAppendedId(uri, suivant++)
            }
            else -> null
        }
    }

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int {
        if (refuse) throw SecurityException("écriture refusée")
        ecritures++
        val evenement = evenements[ContentUris.parseId(uri)] ?: return 0
        modifications.add(values!!.keySet().toSet())
        if (!oublie) evenement.putAll(values)
        return 1
    }

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int {
        if (refuse) throw SecurityException("écriture refusée")
        ecritures++
        if (estUnRappel(uri)) {
            val id = selectionArgs!![0].toLong()
            if (oublie) return 0
            val avant = rappels.size
            rappels.removeAll { it.getAsLong(CalendarContract.Reminders.EVENT_ID) == id }
            return avant - rappels.size
        }
        val id = ContentUris.parseId(uri)
        if (gardeTout || oublie || id !in evenements) return 0
        if (marqueSupprime) evenements.getValue(id).put(CalendarContract.Events.DELETED, 1) else evenements.remove(id)
        return 1
    }

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor {
        val colonnes = projection!!
        val curseur = MatrixCursor(colonnes)
        val lignes = when {
            estUnEvenement(uri) -> listOfNotNull(evenements[ContentUris.parseId(uri)])
            estUnRappel(uri) -> rappels.filter { it.getAsLong(CalendarContract.Reminders.EVENT_ID) == selectionArgs!![0].toLong() }
            uri.pathSegments.firstOrNull() == "calendars" -> agendas
            else -> emptyList()
        }
        lignes.forEach { ligne -> curseur.addRow(colonnes.map { ligne.get(it) }) }
        return curseur
    }

    /** Ajoute un agenda fictif au faux téléphone. */
    fun agenda(id: Long, nom: String, compte: String = "Nextcloud · camille", affiche: Boolean = true, lectureSeule: Boolean = false) {
        agendas.add(
            ContentValues().apply {
                put(CalendarContract.Calendars._ID, id)
                put(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME, nom)
                put(CalendarContract.Calendars.ACCOUNT_NAME, compte)
                put(CalendarContract.Calendars.CALENDAR_COLOR, 0x039BE5)
                put(CalendarContract.Calendars.VISIBLE, if (affiche) 1 else 0)
                put(
                    CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL,
                    if (lectureSeule) CalendarContract.Calendars.CAL_ACCESS_READ else CalendarContract.Calendars.CAL_ACCESS_OWNER,
                )
                put(CalendarContract.Calendars.ACCOUNT_TYPE, "bitfire.at.davdroid")
            },
        )
    }
}

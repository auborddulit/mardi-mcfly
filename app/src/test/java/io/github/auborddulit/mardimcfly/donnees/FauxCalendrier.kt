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

    /** Le téléphone ne répond pas à la lecture. */
    var muet = false

    /** Les débuts des passages d'une série, par numéro d'événement : ce faux téléphone ne sait pas les calculer. */
    val debutsDesPassages = HashMap<Long, List<Long>>()
    /** Le nombre de lectures reçues. */
    var lectures = 0

    /** Le téléphone refuse de mettre à part un passage d'une série. */
    var refuseLesPassages = false

    private var suivant = 100L

    override fun onCreate() = true
    override fun getType(uri: Uri): String? = null

    private fun estUnEvenement(uri: Uri) = uri.pathSegments.firstOrNull() == "events"
    private fun estUnRappel(uri: Uri) = uri.pathSegments.firstOrNull() == "reminders"
    private fun estUnPassage(uri: Uri) = uri.pathSegments.firstOrNull() == "exception"

    /** « P3600S » ou « P1D », en millisecondes. */
    private fun duree(ecrite: String?): Long {
        val lue = Regex("P(\\d+)([SD])").matchEntire(ecrite.orEmpty()) ?: return 0
        return lue.groupValues[1].toLong() * if (lue.groupValues[2] == "D") 86_400_000L else 1000L
    }

    /**
     * Met à part un passage d'une série, comme le fait le vrai calendrier : une copie de la série
     * sans sa règle, rattachée à elle, « provisoire » si rien n'est dit, avec les mêmes rappels.
     */
    private fun mettreAPart(uri: Uri, valeurs: ContentValues): Uri? {
        val idSerie = ContentUris.parseId(uri)
        val serie = evenements[idSerie]
        val quand = valeurs.getAsLong(CalendarContract.Events.ORIGINAL_INSTANCE_TIME)
        if (refuseLesPassages || serie == null || quand == null || serie.getAsString(CalendarContract.Events.RRULE).isNullOrBlank()) return null
        val id = suivant++
        if (oublie) return ContentUris.withAppendedId(uri, id)
        val passage = ContentValues(serie)
        listOf(
            CalendarContract.Events.RRULE, CalendarContract.Events.RDATE, CalendarContract.Events.EXRULE,
            CalendarContract.Events.EXDATE, CalendarContract.Events.DURATION, CalendarContract.Events._SYNC_ID,
        ).forEach(passage::remove)
        val duree = duree(valeurs.getAsString(CalendarContract.Events.DURATION) ?: serie.getAsString(CalendarContract.Events.DURATION))
        valeurs.remove(CalendarContract.Events.DURATION)
        passage.put(CalendarContract.Events.STATUS, CalendarContract.Events.STATUS_TENTATIVE)
        passage.putAll(valeurs)
        val debut = valeurs.getAsLong(CalendarContract.Events.DTSTART) ?: quand
        passage.put(CalendarContract.Events.ORIGINAL_ID, idSerie)
        passage.put(CalendarContract.Events.DTSTART, debut)
        passage.put(CalendarContract.Events.DTEND, debut + duree)
        evenements[id] = passage
        if (!perdLesRappels) {
            rappels.addAll(
                rappels.filter { it.getAsLong(CalendarContract.Reminders.EVENT_ID) == idSerie }
                    .map { ContentValues(it).apply { put(CalendarContract.Reminders.EVENT_ID, id) } },
            )
        }
        return ContentUris.withAppendedId(uri, id)
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? {
        if (refuse) throw SecurityException("écriture refusée")
        ecritures++
        val valeurs = ContentValues(values)
        return when {
            estUnPassage(uri) -> mettreAPart(uri, valeurs)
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

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor? {
        lectures++
        if (muet) return null
        val colonnes = projection!!
        val curseur = MatrixCursor(colonnes)
        val lignes = when {
            estUnEvenement(uri) && uri.pathSegments.size == 1 -> evenements.map { (id, e) -> ContentValues(e).apply { put(CalendarContract.Events._ID, id) } }
                .filter { it.getAsInteger(CalendarContract.Events.DELETED) != 1 && it.getAsInteger(CalendarContract.Events.VISIBLE) != 0 }
            estUnEvenement(uri) -> listOfNotNull(evenements[ContentUris.parseId(uri)])
            estUnRappel(uri) -> rappels.filter { selectionArgs == null || it.getAsLong(CalendarContract.Reminders.EVENT_ID) == selectionArgs[0].toLong() }
            uri.pathSegments.firstOrNull() == "instances" -> {
                val voulus = Regex("event_id IN \\(([0-9,]+)\\)").find(selection.orEmpty())?.groupValues?.get(1)?.split(',')?.map { it.toLong() }
                passages(uri.pathSegments[2].toLong(), uri.pathSegments[3].toLong())
                    .filter { voulus == null || it.getAsLong(CalendarContract.Instances.EVENT_ID) in voulus }
            }
            uri.pathSegments.firstOrNull() == "calendars" -> agendas
            else -> emptyList()
        }
        lignes.forEach { ligne -> curseur.addRow(colonnes.map { ligne.get(it) }) }
        return curseur
    }

    /** Les passages qui touchent la période. Un passage par événement, sauf si [debutsDesPassages] en donne d'autres. */
    private fun passages(du: Long, au: Long) = evenements.filterValues { it.getAsInteger(CalendarContract.Events.DELETED) != 1 }
        .flatMap { (id, e) ->
            val premier = e.getAsLong(CalendarContract.Events.DTSTART)
            val duree = e.getAsLong(CalendarContract.Events.DTEND)?.minus(premier) ?: duree(e.getAsString(CalendarContract.Events.DURATION))
            (debutsDesPassages[id] ?: listOf(premier)).map { debut ->
                ContentValues(e).apply {
                    put(CalendarContract.Instances.EVENT_ID, id)
                    put(CalendarContract.Instances.BEGIN, debut)
                    put(CalendarContract.Instances.END, debut + duree)
                }
            }
        }
        .filter { it.getAsLong(CalendarContract.Instances.BEGIN) <= au && it.getAsLong(CalendarContract.Instances.END) >= du }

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

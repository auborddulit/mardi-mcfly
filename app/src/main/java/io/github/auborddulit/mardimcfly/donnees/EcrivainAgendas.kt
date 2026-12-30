package io.github.auborddulit.mardimcfly.donnees

import android.content.ContentProviderOperation
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.provider.CalendarContract
import io.github.auborddulit.mardimcfly.calcul.AEcrire

/**
 * Ce que l'app écrit dans le calendrier du téléphone : la case « affiché » d'un agenda, et les
 * événements que l'utilisateur crée, modifie ou supprime. Chaque écriture est relue pour être
 * vérifiée : l'app n'affirme que ce qu'elle a vérifié. Rien ne sort du téléphone, et aucun invité
 * n'est écrit : l'app n'envoie ni invitation ni mail.
 */
class EcrivainAgendas(private val context: Context) {
    private val telephone get() = context.contentResolver

    /**
     * Affiche ou cache l'agenda [id] dans le téléphone, puis relit pour vérifier. Rend vrai
     * seulement si le téléphone dit bien ce qui a été demandé.
     */
    fun afficher(id: Long, oui: Boolean): Boolean = essayer(false) {
        val adresse = ContentUris.withAppendedId(CalendarContract.Calendars.CONTENT_URI, id)
        val valeurs = ContentValues().apply { put(CalendarContract.Calendars.VISIBLE, if (oui) 1 else 0) }
        telephone.update(adresse, valeurs, null, null)
        telephone.query(adresse, arrayOf(CalendarContract.Calendars.VISIBLE), null, null, null)
            ?.use { c -> c.moveToFirst() && (c.getInt(0) != 0) == oui } ?: false
    }

    /**
     * Crée l'événement et ses rappels en une seule fois, puis relit. Rend son numéro, ou rien si
     * le téléphone a refusé ou si ce qui est relu n'est pas ce qui a été demandé.
     */
    fun creer(e: AEcrire): Long? = essayer(null) {
        val valeurs = ContentValues().apply {
            put(CalendarContract.Events.CALENDAR_ID, e.idAgenda)
            put(CalendarContract.Events.TITLE, e.titre)
            put(CalendarContract.Events.EVENT_LOCATION, e.lieu)
            put(CalendarContract.Events.DESCRIPTION, e.note)
            put(CalendarContract.Events.ALL_DAY, if (e.journee) 1 else 0)
            put(CalendarContract.Events.DTSTART, e.debut)
            put(CalendarContract.Events.DTEND, e.fin)
            put(CalendarContract.Events.EVENT_TIMEZONE, e.fuseau)
            put(CalendarContract.Events.HAS_ALARM, if (e.rappels.isEmpty()) 0 else 1)
        }
        val ecritures = arrayListOf(ContentProviderOperation.newInsert(CalendarContract.Events.CONTENT_URI).withValues(valeurs).build())
        e.rappels.forEach { minutes ->
            ecritures += ContentProviderOperation.newInsert(CalendarContract.Reminders.CONTENT_URI)
                .withValueBackReference(CalendarContract.Reminders.EVENT_ID, 0)
                .withValue(CalendarContract.Reminders.MINUTES, minutes)
                .withValue(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT)
                .build()
        }
        val id = telephone.applyBatch(CalendarContract.AUTHORITY, ecritures).firstOrNull()?.uri?.let(ContentUris::parseId)
        id?.takeIf { estEcrit(it, e) }
    }

    /**
     * Modifie l'événement [id] : seul ce qui diffère entre [avant] et [apres] est écrit, puis tout
     * est relu. Les rappels ne sont remplacés que s'ils ont changé. L'agenda ne change jamais.
     */
    fun modifier(id: Long, avant: AEcrire, apres: AEcrire): Boolean = essayer(false) {
        val valeurs = ContentValues().apply {
            if (apres.titre != avant.titre) put(CalendarContract.Events.TITLE, apres.titre)
            if (apres.lieu != avant.lieu) put(CalendarContract.Events.EVENT_LOCATION, apres.lieu)
            if (apres.note != avant.note) put(CalendarContract.Events.DESCRIPTION, apres.note)
            if (apres.debut != avant.debut || apres.fin != avant.fin || apres.journee != avant.journee) {
                put(CalendarContract.Events.ALL_DAY, if (apres.journee) 1 else 0)
                put(CalendarContract.Events.DTSTART, apres.debut)
                put(CalendarContract.Events.DTEND, apres.fin)
                // Un événement simple a une fin, pas une durée.
                putNull(CalendarContract.Events.DURATION)
            }
            // Le fuseau d'origine est gardé, sauf quand l'événement devient ou cesse d'être une « Journée ».
            if (apres.journee != avant.journee) put(CalendarContract.Events.EVENT_TIMEZONE, apres.fuseau)
            if (apres.rappels != avant.rappels) put(CalendarContract.Events.HAS_ALARM, if (apres.rappels.isEmpty()) 0 else 1)
        }
        val ecritures = ArrayList<ContentProviderOperation>()
        if (valeurs.size() > 0) {
            ecritures += ContentProviderOperation.newUpdate(ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id)).withValues(valeurs).build()
        }
        if (apres.rappels != avant.rappels) {
            ecritures += ContentProviderOperation.newDelete(CalendarContract.Reminders.CONTENT_URI)
                .withSelection("${CalendarContract.Reminders.EVENT_ID}=?", arrayOf(id.toString())).build()
            apres.rappels.forEach { minutes ->
                ecritures += ContentProviderOperation.newInsert(CalendarContract.Reminders.CONTENT_URI)
                    .withValue(CalendarContract.Reminders.EVENT_ID, id)
                    .withValue(CalendarContract.Reminders.MINUTES, minutes)
                    .withValue(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT)
                    .build()
            }
        }
        if (ecritures.isNotEmpty()) telephone.applyBatch(CalendarContract.AUTHORITY, ecritures)
        // Des dates que l'utilisateur n'a pas touchées ne sont ni écrites ni comparées.
        estEcrit(id, apres, avecLesDates = valeurs.containsKey(CalendarContract.Events.DTSTART))
    }

    /** Supprime l'événement [id], puis vérifie qu'il n'est plus là (ou qu'il est marqué supprimé, en attendant la synchronisation). */
    fun supprimer(id: Long): Boolean = essayer(false) {
        val adresse = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id)
        telephone.delete(adresse, null, null)
        telephone.query(adresse, arrayOf(CalendarContract.Events.DELETED), null, null, null)
            ?.use { c -> !c.moveToFirst() || c.getInt(0) != 0 } ?: false
    }

    /** Relit l'événement [id] : vrai s'il est là, pas supprimé, et s'il dit bien ce que [e] demandait, rappels compris. */
    private fun estEcrit(id: Long, e: AEcrire, avecLesDates: Boolean = true): Boolean {
        val colonnes = arrayOf(
            CalendarContract.Events.TITLE, CalendarContract.Events.EVENT_LOCATION, CalendarContract.Events.DESCRIPTION,
            CalendarContract.Events.ALL_DAY, CalendarContract.Events.DTSTART, CalendarContract.Events.DTEND,
            CalendarContract.Events.CALENDAR_ID, CalendarContract.Events.DELETED,
        )
        val evenement = telephone.query(ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id), colonnes, null, null, null)
            ?.use { c ->
                c.moveToFirst() && c.getInt(7) == 0 &&
                    c.getString(0).orEmpty().trim() == e.titre && c.getString(1).orEmpty().trim() == e.lieu &&
                    c.getString(2).orEmpty().trim() == e.note && c.getLong(6) == e.idAgenda &&
                    (!avecLesDates || ((c.getInt(3) != 0) == e.journee && c.getLong(4) == e.debut && c.getLong(5) == e.fin))
            } ?: false
        if (!evenement) return false
        val rappels = telephone.query(
            CalendarContract.Reminders.CONTENT_URI, arrayOf(CalendarContract.Reminders.MINUTES),
            "${CalendarContract.Reminders.EVENT_ID}=?", arrayOf(id.toString()), null,
        )?.use { c ->
            val minutes = ArrayList<Int>(c.count)
            while (c.moveToNext()) minutes.add(c.getInt(0))
            minutes.distinct().sorted()
        } ?: return false
        return rappels == e.rappels
    }

    /** Une écriture refusée (accès retiré, téléphone qui ne répond pas, agenda en lecture seule) rend [echec], sans planter. */
    private inline fun <T> essayer(echec: T, ecriture: () -> T): T = try {
        ecriture()
    } catch (e: SecurityException) {
        echec
    } catch (e: android.content.OperationApplicationException) {
        echec
    } catch (e: android.os.RemoteException) {
        echec
    } catch (e: RuntimeException) {
        echec
    }
}

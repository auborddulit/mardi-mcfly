package io.github.auborddulit.mardimcfly.donnees

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import io.github.auborddulit.mardimcfly.calcul.Occurrence

/** Un agenda du téléphone (Travail, Perso…), tel que le calendrier du téléphone le décrit. */
data class Agenda(
    val id: Long,
    val nom: String,
    val compte: String,
    /** Sa couleur d'origine, choisie dans l'app qui l'a installé. */
    val couleur: Int,
    /** La case « affiché » du téléphone, commune à toutes les apps de calendrier. */
    val affiche: Boolean,
    val lectureSeule: Boolean,
)

/** Le téléphone n'a pas répondu à la demande de lecture. */
class LectureImpossible(cause: Throwable? = null) : Exception(cause)

/**
 * Lit les agendas et les événements dans le calendrier du téléphone (le « Calendar Provider »
 * d'Android). Rien n'est écrit ici, et rien ne sort du téléphone.
 */
class LecteurAgendas(private val context: Context) {

    fun accesAccorde(): Boolean =
        context.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    /** Tous les agendas du téléphone, affichés ou cachés. */
    fun agendas(): List<Agenda> {
        val colonnes = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Calendars.CALENDAR_COLOR,
            CalendarContract.Calendars.VISIBLE,
            CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL,
        )
        val curseur = try {
            context.contentResolver.query(CalendarContract.Calendars.CONTENT_URI, colonnes, null, null, null)
        } catch (e: SecurityException) {
            throw e
        } catch (e: RuntimeException) {
            throw LectureImpossible(e)
        } ?: throw LectureImpossible()
        return curseur.use { c ->
            val resultat = ArrayList<Agenda>(c.count)
            while (c.moveToNext()) {
                resultat.add(
                    Agenda(
                        id = c.getLong(0),
                        nom = c.getString(1).orEmpty(),
                        compte = c.getString(2).orEmpty(),
                        couleur = c.getInt(3),
                        affiche = c.getInt(4) != 0,
                        lectureSeule = c.getInt(5) < CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR,
                    ),
                )
            }
            resultat
        }
    }

    /**
     * Les événements des agendas affichés qui touchent la période [debut]..[fin] (en millisecondes),
     * une fois par répétition.
     */
    fun occurrences(debut: Long, fin: Long): List<Occurrence> {
        val adresse = CalendarContract.Instances.CONTENT_URI.buildUpon()
            .also { ContentUris.appendId(it, debut); ContentUris.appendId(it, fin) }
            .build()
        val colonnes = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.EVENT_LOCATION,
            CalendarContract.Instances.CALENDAR_ID,
        )
        val curseur = try {
            context.contentResolver.query(adresse, colonnes, "${CalendarContract.Instances.VISIBLE}=1", null, null)
        } catch (e: SecurityException) {
            throw e
        } catch (e: RuntimeException) {
            throw LectureImpossible(e)
        } ?: throw LectureImpossible()
        return curseur.use { c ->
            val resultat = ArrayList<Occurrence>(c.count)
            while (c.moveToNext()) {
                resultat.add(
                    Occurrence(
                        idEvenement = c.getLong(0),
                        debut = c.getLong(1),
                        fin = c.getLong(2),
                        journee = c.getInt(3) != 0,
                        titre = c.getString(4).orEmpty().trim(),
                        lieu = c.getString(5).orEmpty().trim(),
                        idAgenda = c.getLong(6),
                    ),
                )
            }
            resultat
        }
    }
}

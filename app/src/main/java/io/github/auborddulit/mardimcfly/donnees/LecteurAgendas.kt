package io.github.auborddulit.mardimcfly.donnees

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.provider.CalendarContract
import io.github.auborddulit.mardimcfly.calcul.Fiche
import io.github.auborddulit.mardimcfly.calcul.Occurrence
import io.github.auborddulit.mardimcfly.calcul.Rappel
import io.github.auborddulit.mardimcfly.calcul.estAVenir
import io.github.auborddulit.mardimcfly.calcul.lireDuree
import io.github.auborddulit.mardimcfly.calcul.quandSonne
import java.time.ZoneId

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
    /** Vrai pour un agenda rangé sur le téléphone seul, sans compte qui le synchronise. */
    val local: Boolean = false,
)

/** Un invité d'un événement : son nom s'il est connu, et son adresse. L'app ne lui écrit jamais. */
data class Invite(val nom: String, val adresse: String)

/** Tout ce que le téléphone sait d'un événement, pour l'un de ses passages ([debut]..[fin]). */
data class EvenementLu(
    val id: Long,
    val debut: Long,
    val fin: Long,
    val journee: Boolean,
    val titre: String,
    val lieu: String,
    val note: String,
    /** La règle de répétition (« FREQ=WEEKLY;BYDAY=WE »), celle de la série pour un passage modifié. */
    val regle: String?,
    /** Les dates ajoutées à la main à la répétition. */
    val datesEnPlus: String?,
    /** Le début du premier passage de la série, en millisecondes. */
    val premierDebut: Long,
    val idAgenda: Long,
    val nomAgenda: String,
    val compte: String,
    val couleurAgenda: Int,
    val lectureSeule: Boolean,
    /** Les rappels, en minutes avant le début (négatif : après le début). */
    val rappels: List<Int>,
    val invites: List<Invite>,
    /** Vrai si l'événement se répète, ou s'il est un passage modifié d'une série. */
    val serie: Boolean = false,
    /** L'adresse de la personne qui organise l'événement, si le téléphone la connaît. */
    val organisateur: String? = null,
    /** L'adresse du propriétaire de l'agenda : l'utilisateur. */
    val proprietaire: String? = null,
    /** Vrai si l'organisateur a permis aux invités de modifier l'événement. */
    val invitesPeuventModifier: Boolean = false,
    /** Vrai si l'événement est un passage d'une série, modifié à part. */
    val exception: Boolean = false,
    /** Le fuseau horaire de l'événement dans le téléphone. */
    val fuseau: String? = null,
    /** La fin du dernier passage de la série, si elle a une fin et que le téléphone la connaît. */
    val dernier: Long? = null,
    /** L'état de l'événement dans le téléphone (confirmé, provisoire…). */
    val statut: Int? = null,
    /** Vrai si la série a aussi une règle d'exclusion, que l'app ne sait pas reprendre. */
    val exclusion: Boolean = false,
    /** Vrai si l'agenda est rangé sur le téléphone seul, sans compte qui le synchronise. */
    val local: Boolean = false,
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
            CalendarContract.Calendars.ACCOUNT_TYPE,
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
                        local = c.getString(6) == CalendarContract.ACCOUNT_TYPE_LOCAL,
                    ),
                )
            }
            resultat
        }
    }

    /**
     * Le détail de l'événement [id] pour son passage qui commence à [debut] (en millisecondes).
     * Rend rien si ce passage n'existe plus : l'événement a été supprimé ou déplacé.
     */
    fun evenement(id: Long, debut: Long, fin: Long): EvenementLu? {
        // Le passage existe-t-il toujours ? Une minute de marge de chaque côté de la période.
        val adresse = CalendarContract.Instances.CONTENT_URI.buildUpon()
            .also { ContentUris.appendId(it, debut - 60_000); ContentUris.appendId(it, maxOf(fin, debut) + 60_000) }
            .build()
        val passage = lire(
            adresse, arrayOf(CalendarContract.Instances.BEGIN, CalendarContract.Instances.END),
            "${CalendarContract.Instances.EVENT_ID}=? AND ${CalendarContract.Instances.BEGIN}=?", arrayOf(id.toString(), debut.toString()),
        ) { c -> if (c.moveToFirst()) c.getLong(0) to c.getLong(1) else null } ?: return null

        val colonnes = arrayOf(
            CalendarContract.Events.TITLE,
            CalendarContract.Events.EVENT_LOCATION,
            CalendarContract.Events.DESCRIPTION,
            CalendarContract.Events.ALL_DAY,
            CalendarContract.Events.RRULE,
            CalendarContract.Events.RDATE,
            CalendarContract.Events.DTSTART,
            CalendarContract.Events.CALENDAR_ID,
            CalendarContract.Events.CALENDAR_DISPLAY_NAME,
            CalendarContract.Events.ACCOUNT_NAME,
            CalendarContract.Events.CALENDAR_COLOR,
            CalendarContract.Events.CALENDAR_ACCESS_LEVEL,
            CalendarContract.Events.ORIGINAL_ID,
            CalendarContract.Events.DELETED,
            CalendarContract.Events.ORGANIZER,
            CalendarContract.Events.OWNER_ACCOUNT,
            CalendarContract.Events.GUESTS_CAN_MODIFY,
            CalendarContract.Events.ACCOUNT_TYPE,
            CalendarContract.Events.EVENT_TIMEZONE,
            CalendarContract.Events.LAST_DATE,
            CalendarContract.Events.STATUS,
            CalendarContract.Events.EXRULE,
        )
        val evenement = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id)
        return lire(evenement, colonnes, null, null) { c ->
            if (!c.moveToFirst() || c.getInt(13) != 0) return@lire null
            var regle = c.getString(4)
            var datesEnPlus = c.getString(5)
            var premierDebut = c.getLong(6)
            val serie = !regle.isNullOrBlank() || !datesEnPlus.isNullOrBlank() || !c.isNull(12)
            // Un passage modifié d'une série n'a pas de règle à lui : c'est celle de la série qui compte.
            if (regle.isNullOrBlank() && !c.isNull(12)) {
                val serie = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, c.getLong(12))
                val colonnesDeSerie = arrayOf(CalendarContract.Events.RRULE, CalendarContract.Events.RDATE, CalendarContract.Events.DTSTART)
                lire(serie, colonnesDeSerie, null, null) { s ->
                    if (s.moveToFirst()) {
                        regle = s.getString(0)
                        datesEnPlus = s.getString(1)
                        premierDebut = s.getLong(2)
                    }
                }
            }
            EvenementLu(
                id = id,
                debut = passage.first,
                fin = passage.second,
                journee = c.getInt(3) != 0,
                titre = c.getString(0).orEmpty().trim(),
                lieu = c.getString(1).orEmpty().trim(),
                note = c.getString(2).orEmpty().trim(),
                regle = regle,
                datesEnPlus = datesEnPlus,
                premierDebut = premierDebut,
                idAgenda = c.getLong(7),
                nomAgenda = c.getString(8).orEmpty(),
                compte = c.getString(9).orEmpty(),
                couleurAgenda = c.getInt(10),
                lectureSeule = c.getInt(11) < CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR,
                rappels = rappels(id),
                invites = invites(id),
                serie = serie,
                organisateur = c.getString(14),
                proprietaire = c.getString(15),
                invitesPeuventModifier = c.getInt(16) != 0,
                exception = !c.isNull(12),
                fuseau = c.getString(18),
                dernier = if (c.isNull(19)) null else c.getLong(19),
                statut = if (c.isNull(20)) null else c.getInt(20),
                exclusion = !c.getString(21).isNullOrBlank(),
                local = c.getString(17) == CalendarContract.ACCOUNT_TYPE_LOCAL,
            )
        }
    }

    private fun rappels(id: Long): List<Int> = lire(
        CalendarContract.Reminders.CONTENT_URI, arrayOf(CalendarContract.Reminders.MINUTES),
        "${CalendarContract.Reminders.EVENT_ID}=?", arrayOf(id.toString()),
    ) { c ->
        val minutes = ArrayList<Int>(c.count)
        while (c.moveToNext()) minutes.add(c.getInt(0))
        minutes.distinct().sorted()
    }

    private fun invites(id: Long): List<Invite> = lire(
        CalendarContract.Attendees.CONTENT_URI,
        arrayOf(CalendarContract.Attendees.ATTENDEE_NAME, CalendarContract.Attendees.ATTENDEE_EMAIL),
        "${CalendarContract.Attendees.EVENT_ID}=?", arrayOf(id.toString()),
    ) { c ->
        val invites = ArrayList<Invite>(c.count)
        while (c.moveToNext()) invites.add(Invite(c.getString(0).orEmpty().trim(), c.getString(1).orEmpty().trim()))
        invites.distinct()
    }

    /** Pose une question au calendrier du téléphone. Un refus d'accès passe tel quel ; toute autre panne devient [LectureImpossible]. */
    private fun <T> lire(adresse: Uri, colonnes: Array<String>, condition: String?, valeurs: Array<String>?, lecture: (Cursor) -> T): T {
        val curseur = try {
            context.contentResolver.query(adresse, colonnes, condition, valeurs, null)
        } catch (e: SecurityException) {
            throw e
        } catch (e: RuntimeException) {
            throw LectureImpossible(e)
        } ?: throw LectureImpossible()
        return curseur.use(lecture)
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

    /** Le passage de l'événement [id] qui commence à [debut], s'il existe toujours et que son agenda est affiché. */
    fun passage(id: Long, debut: Long): Occurrence? =
        occurrences(debut - 60_000, debut + 60_000).firstOrNull { it.idEvenement == id && it.debut == debut }

    /**
     * Les rappels des agendas affichés qui sonnent entre [du] et [au] (en millisecondes). Ni ceux d'un
     * événement annulé ou refusé, ni ceux qui partent par mail : l'app n'envoie rien.
     */
    fun rappels(du: Long, au: Long, zone: ZoneId): List<Rappel> {
        val minutesParEvenement = HashMap<Long, MutableSet<Int>>()
        lire(
            CalendarContract.Reminders.CONTENT_URI,
            arrayOf(CalendarContract.Reminders.EVENT_ID, CalendarContract.Reminders.MINUTES, CalendarContract.Reminders.METHOD),
            null, null,
        ) { c ->
            while (c.moveToNext()) {
                val methode = c.getInt(2)
                if (methode == CalendarContract.Reminders.METHOD_ALERT || methode == CalendarContract.Reminders.METHOD_DEFAULT) {
                    minutesParEvenement.getOrPut(c.getLong(0)) { HashSet() }.add(c.getInt(1))
                }
            }
        }
        if (minutesParEvenement.isEmpty()) return emptyList()

        // Un rappel « 1 semaine avant » sonne pour un événement plus loin que la période : il faut lire jusque-là.
        val minutes = minutesParEvenement.values.flatten()
        val avant = minOf(maxOf(minutes.max(), 0) * 60_000L, AVANCE_MAXIMUM)
        val apres = minOf(maxOf(-minutes.min(), 0) * 60_000L, AVANCE_MAXIMUM)
        val adresse = CalendarContract.Instances.CONTENT_URI.buildUpon()
            // Un jour de marge de chaque côté : les événements « Journée » sont rangés en temps universel.
            .also { ContentUris.appendId(it, du - apres - UN_JOUR); ContentUris.appendId(it, au + avant + UN_JOUR) }
            .build()
        val colonnes = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.EVENT_LOCATION,
            CalendarContract.Instances.CALENDAR_ID,
            CalendarContract.Instances.ORIGINAL_ID,
            CalendarContract.Instances.STATUS,
            CalendarContract.Instances.SELF_ATTENDEE_STATUS,
        )
        return lire(adresse, colonnes, "${CalendarContract.Instances.VISIBLE}=1", null) { c ->
            val resultat = ArrayList<Rappel>()
            while (c.moveToNext()) {
                val id = c.getLong(0)
                val delais = minutesParEvenement[id] ?: continue
                if (!c.isNull(8) && c.getInt(8) == CalendarContract.Events.STATUS_CANCELED) continue
                if (c.getInt(9) == CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED) continue
                val passage = Occurrence(
                    idEvenement = id,
                    debut = c.getLong(1),
                    fin = c.getLong(2),
                    journee = c.getInt(3) != 0,
                    titre = c.getString(4).orEmpty().trim(),
                    lieu = c.getString(5).orEmpty().trim(),
                    idAgenda = c.getLong(6),
                )
                delais.mapTo(resultat) { Rappel(passage, it, serie = if (c.isNull(7)) id else c.getLong(7)) }
            }
            resultat.filter { quandSonne(it, zone) in du..au }
        }
    }

    /** Tous les événements des agendas affichés, une seule fois chacun, même répétés. Ni les supprimés ni les annulés. */
    fun fiches(): List<Fiche> = lire(
        CalendarContract.Events.CONTENT_URI,
        arrayOf(
            CalendarContract.Events._ID,
            CalendarContract.Events.DTSTART,
            CalendarContract.Events.DTEND,
            CalendarContract.Events.DURATION,
            CalendarContract.Events.ALL_DAY,
            CalendarContract.Events.TITLE,
            CalendarContract.Events.EVENT_LOCATION,
            CalendarContract.Events.CALENDAR_ID,
            CalendarContract.Events.RRULE,
            CalendarContract.Events.RDATE,
            CalendarContract.Events.ORIGINAL_ID,
            CalendarContract.Events.LAST_DATE,
            CalendarContract.Events.STATUS,
        ),
        "${CalendarContract.Events.VISIBLE}=1 AND ${CalendarContract.Events.DELETED}=0", null,
    ) { c ->
        val fiches = ArrayList<Fiche>(c.count)
        while (c.moveToNext()) {
            if (c.isNull(1) || (!c.isNull(12) && c.getInt(12) == CalendarContract.Events.STATUS_CANCELED)) continue
            val debut = c.getLong(1)
            fiches.add(
                Fiche(
                    premier = Occurrence(
                        idEvenement = c.getLong(0),
                        debut = debut,
                        fin = if (c.isNull(2)) debut + lireDuree(c.getString(3)) else c.getLong(2),
                        journee = c.getInt(4) != 0,
                        titre = c.getString(5).orEmpty().trim(),
                        lieu = c.getString(6).orEmpty().trim(),
                        idAgenda = c.getLong(7),
                    ),
                    repete = !c.getString(8).isNullOrBlank() || !c.getString(9).isNullOrBlank(),
                    serie = if (c.isNull(10)) null else c.getLong(10),
                    dernier = if (c.isNull(11)) null else c.getLong(11),
                ),
            )
        }
        fiches
    }

    /**
     * Pour chacune des [series], son prochain passage ; sinon son dernier. Le téléphone calcule les
     * passages période par période : on regarde d'abord tout près, puis plus loin pour ce qui manque.
     */
    fun passagesAMontrer(series: List<Fiche>, maintenant: Long, zone: ZoneId): Map<Long, Occurrence> {
        val trouves = HashMap<Long, Occurrence>()
        fun manquants(liste: List<Fiche>) = liste.filter { it.premier.idEvenement !in trouves }

        // Une série dont la fin est connue et passée n'a plus rien à venir. Un jour de marge : « Journée » est en temps universel.
        val enCours = series.filter { it.dernier == null || it.dernier > maintenant - UN_JOUR }
        for (loin in VERS_LE_FUTUR) {
            val reste = manquants(enCours)
            if (reste.isEmpty()) break
            // Une série peut ne commencer que dans plusieurs années.
            val jusquA = if (loin == VERS_LE_FUTUR.last()) maxOf(maintenant, reste.maxOf { it.premier.debut }) + loin else maintenant + loin
            passagesDesSeries(reste, maintenant - UN_JOUR, jusquA)
                .filter { estAVenir(it, maintenant, zone) }.groupBy { it.idEvenement }
                .forEach { (id, passages) -> trouves[id] = passages.minBy { it.debut } }
        }
        val finies = manquants(series)
        for (depuis in listOf(maintenant - UN_AN, finies.minOfOrNull { it.premier.debut } ?: maintenant)) {
            val reste = manquants(finies)
            if (reste.isEmpty()) break
            passagesDesSeries(reste, depuis - UN_JOUR, maintenant + UN_JOUR).groupBy { it.idEvenement }
                .forEach { (id, passages) -> trouves[id] = passages.maxBy { it.debut } }
        }
        return trouves
    }

    private fun passagesDesSeries(series: List<Fiche>, du: Long, au: Long): List<Occurrence> {
        val parNumero = series.associateBy { it.premier.idEvenement }
        val adresse = CalendarContract.Instances.CONTENT_URI.buildUpon()
            .also { ContentUris.appendId(it, minOf(du, au)); ContentUris.appendId(it, au) }
            .build()
        val colonnes = arrayOf(CalendarContract.Instances.EVENT_ID, CalendarContract.Instances.BEGIN, CalendarContract.Instances.END)
        return parNumero.keys.chunked(500).flatMap { numeros ->
            lire(adresse, colonnes, "${CalendarContract.Instances.EVENT_ID} IN (${numeros.joinToString(",")})", null) { c ->
                val passages = ArrayList<Occurrence>(c.count)
                while (c.moveToNext()) {
                    val serie = parNumero[c.getLong(0)] ?: continue
                    passages.add(serie.premier.copy(debut = c.getLong(1), fin = c.getLong(2)))
                }
                passages
            }
        }
    }

    private companion object {
        const val UN_JOUR = 24 * 60 * 60_000L
        const val UN_AN = 366 * UN_JOUR
        /** Où chercher le prochain passage d'une série : deux mois, un an, puis six ans (un anniversaire du 29 février). */
        val VERS_LE_FUTUR = listOf(62 * UN_JOUR, UN_AN, 6 * UN_AN)
        /** Un rappel réglé plus de deux ans avant l'événement n'est lu qu'à deux ans : chercher plus loin serait trop long. */
        const val AVANCE_MAXIMUM = 2 * 366 * UN_JOUR
    }
}

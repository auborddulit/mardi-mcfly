package io.github.auborddulit.mardimcfly.donnees

import android.content.ContentProviderOperation
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.provider.CalendarContract
import io.github.auborddulit.mardimcfly.calcul.AEcrire
import io.github.auborddulit.mardimcfly.calcul.Serie
import io.github.auborddulit.mardimcfly.calcul.debutDeSerieDecale
import io.github.auborddulit.mardimcfly.calcul.ecrireDuree
import io.github.auborddulit.mardimcfly.calcul.regleCoupeeAvant
import java.time.DateTimeException
import java.time.ZoneId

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
        val ecritures = arrayListOf(ContentProviderOperation.newInsert(CalendarContract.Events.CONTENT_URI).withValues(valeursDeCreation(e)).build())
        ecritures += rappelsDe(e.rappels, evenementEcritEn = 0)
        val id = telephone.applyBatch(CalendarContract.AUTHORITY, ecritures).firstOrNull()?.uri?.let(ContentUris::parseId)
        id?.takeIf { estEcrit(it, e) }
    }

    /**
     * Modifie l'événement [id], qui ne fait pas partie d'une série (ou qui en est un passage déjà
     * modifié à part) : seul ce qui diffère entre [avant] et [apres] est écrit, puis tout est
     * relu. Les rappels ne sont remplacés que s'ils ont changé. L'agenda ne change jamais.
     */
    fun modifier(id: Long, avant: AEcrire, apres: AEcrire): Boolean = essayer(false) {
        val dates = apres.debut != avant.debut || apres.fin != avant.fin || apres.journee != avant.journee || apres.regle != avant.regle
        val valeurs = textesChanges(avant, apres).apply {
            if (dates) {
                put(CalendarContract.Events.ALL_DAY, if (apres.journee) 1 else 0)
                put(CalendarContract.Events.DTSTART, apres.debut)
                mettreLaFin(apres)
            }
            // Le fuseau d'origine est gardé, sauf quand l'événement devient ou cesse d'être une « Journée ».
            if (apres.journee != avant.journee) put(CalendarContract.Events.EVENT_TIMEZONE, apres.fuseau)
        }
        val ecritures = ArrayList<ContentProviderOperation>()
        if (valeurs.size() > 0) {
            ecritures += ContentProviderOperation.newUpdate(ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id)).withValues(valeurs).build()
        }
        if (apres.rappels != avant.rappels) ecritures += rappelsRemplaces(id, apres.rappels)
        if (ecritures.isNotEmpty()) telephone.applyBatch(CalendarContract.AUTHORITY, ecritures)
        // Des dates que l'utilisateur n'a pas touchées ne sont ni écrites ni comparées.
        estEcrit(id, apres, avecLesDates = dates)
    }

    /** Supprime l'événement [id] (toute la série, s'il se répète), puis vérifie qu'il n'est plus là (ou qu'il est marqué supprimé, en attendant la synchronisation). */
    fun supprimer(id: Long): Boolean = essayer(false) {
        val adresse = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id)
        telephone.delete(adresse, null, null)
        telephone.query(adresse, arrayOf(CalendarContract.Events.DELETED), null, null, null)
            ?.use { c -> !c.moveToFirst() || c.getInt(0) != 0 } ?: false
    }

    // ----- Écrire dans une série

    /**
     * « Seulement celui-ci » : le passage de la série [idSerie] qui commençait à [avant].debut
     * devient un événement à part. C'est le téléphone qui le fabrique en recopiant la série, ses
     * rappels et ses invités ; l'app n'y change que ce qui diffère entre [avant] et [apres]. Rend
     * le numéro du nouvel événement, ou rien si ce qui est relu n'est pas ce qui a été demandé.
     */
    fun modifierCePassage(idSerie: Long, avant: AEcrire, apres: AEcrire, statut: Int?): Long? = essayer(null) {
        val valeurs = textesChanges(avant, apres).apply {
            put(CalendarContract.Events.ORIGINAL_INSTANCE_TIME, avant.debut)
            // Sans état dit, le téléphone rangerait le passage comme « provisoire ».
            put(CalendarContract.Events.STATUS, statut ?: CalendarContract.Events.STATUS_CONFIRMED)
            if (apres.debut != avant.debut || apres.fin != avant.fin) {
                put(CalendarContract.Events.DTSTART, apres.debut)
                put(CalendarContract.Events.DURATION, ecrireDuree(apres.debut, apres.fin, apres.journee))
            }
        }
        val ecritures = arrayListOf(ContentProviderOperation.newInsert(passagesDe(idSerie)).withValues(valeurs).build())
        if (apres.rappels != avant.rappels) {
            // Les rappels recopiés de la série sont remplacés par ceux du formulaire.
            ecritures += ContentProviderOperation.newDelete(CalendarContract.Reminders.CONTENT_URI)
                .withSelection("${CalendarContract.Reminders.EVENT_ID}=?", arrayOf("")).withSelectionBackReference(0, 0).build()
            ecritures += rappelsDe(apres.rappels, evenementEcritEn = 0)
        }
        val id = telephone.applyBatch(CalendarContract.AUTHORITY, ecritures).firstOrNull()?.uri?.let(ContentUris::parseId)?.takeIf { it > 0 }
        id?.takeIf { estUnPassageDe(it, idSerie, avant.debut) && estEcrit(it, apres.copy(regle = null)) }
    }

    /**
     * « Tous » : modifie la série [id] entière. Si le passage affiché a été déplacé, le premier
     * passage de la série l'est d'autant ; si rien n'a bougé, ni les dates ni la règle ne sont
     * écrites. Une série qui ne se répète plus ([apres] sans règle) devient un seul événement, à
     * la date affichée.
     */
    fun modifierLaSerie(id: Long, serie: Serie, avant: AEcrire, apres: AEcrire): Boolean = essayer(false) {
        val dates = apres.debut != avant.debut || apres.fin != avant.fin || apres.journee != avant.journee || apres.regle != avant.regle
        // Une règle que l'utilisateur n'a pas changée est gardée telle que l'autre app l'a écrite.
        val regle = if (apres.regle != avant.regle) apres.regle else serie.regle
        val premier = when {
            regle == null -> apres.debut
            else -> debutDeSerieDecale(serie.premierDebut, avant.debut, apres.debut, apres.journee, fuseauDe(serie))
        }
        val attendu = apres.copy(debut = premier, fin = premier + (apres.fin - apres.debut), regle = regle)
        val valeurs = textesChanges(avant, apres).apply {
            if (dates) {
                put(CalendarContract.Events.ALL_DAY, if (apres.journee) 1 else 0)
                put(CalendarContract.Events.DTSTART, premier)
                mettreLaFin(attendu)
            }
            if (apres.journee != avant.journee) put(CalendarContract.Events.EVENT_TIMEZONE, apres.fuseau)
        }
        val ecritures = ArrayList<ContentProviderOperation>()
        if (valeurs.size() > 0) {
            ecritures += ContentProviderOperation.newUpdate(ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id)).withValues(valeurs).build()
        }
        if (apres.rappels != avant.rappels) ecritures += rappelsRemplaces(id, apres.rappels)
        if (ecritures.isNotEmpty()) telephone.applyBatch(CalendarContract.AUTHORITY, ecritures)
        estEcrit(id, attendu, avecLesDates = dates)
    }

    /**
     * « Celui-ci et les suivants », pour un passage qui n'est pas le premier : en une seule fois,
     * la série [idSerie] est arrêtée juste avant le passage qui commençait à [passage], et un
     * nouvel événement [suite] est créé pour la suite. Rend le numéro du nouvel événement, ou rien
     * si l'une des deux écritures n'est pas relue telle quelle.
     */
    fun modifierLaSuite(idSerie: Long, serie: Serie, passage: Long, journee: Boolean, suite: AEcrire): Long? = essayer(null) {
        val coupee = regleCoupeeAvant(serie.regle, passage, journee)
        val ecritures = arrayListOf(
            arreter(idSerie, serie, coupee),
            ContentProviderOperation.newInsert(CalendarContract.Events.CONTENT_URI).withValues(valeursDeCreation(suite)).build(),
        )
        ecritures += rappelsDe(suite.rappels, evenementEcritEn = 1)
        val id = telephone.applyBatch(CalendarContract.AUTHORITY, ecritures).getOrNull(1)?.uri?.let(ContentUris::parseId)
        id?.takeIf { regleDe(idSerie) == coupee && estEcrit(it, suite) }
    }

    /**
     * Supprime un seul passage de la série [idSerie], celui qui commence à [passage] : le
     * téléphone le garde comme un passage « annulé », et la synchronisation le retire partout.
     */
    fun supprimerCePassage(idSerie: Long, passage: Long): Boolean = essayer(false) {
        val valeurs = ContentValues().apply {
            put(CalendarContract.Events.ORIGINAL_INSTANCE_TIME, passage)
            put(CalendarContract.Events.STATUS, CalendarContract.Events.STATUS_CANCELED)
        }
        val id = telephone.insert(passagesDe(idSerie), valeurs)?.let(ContentUris::parseId)?.takeIf { it > 0 } ?: return@essayer false
        estUnPassageDe(id, idSerie, passage) && estAnnule(id)
    }

    /** Supprime le passage de la série [idSerie] qui commence à [passage] et tous les suivants : la série est arrêtée juste avant. */
    fun supprimerLaSuite(idSerie: Long, serie: Serie, passage: Long, journee: Boolean): Boolean = essayer(false) {
        // Depuis le premier passage, c'est toute la série.
        if (passage <= serie.premierDebut) return@essayer supprimer(idSerie)
        val coupee = regleCoupeeAvant(serie.regle, passage, journee)
        telephone.applyBatch(CalendarContract.AUTHORITY, arrayListOf(arreter(idSerie, serie, coupee)))
        regleDe(idSerie) == coupee
    }

    /** Supprime un passage déjà modifié à part ([id]) : il devient un passage « annulé » de sa série, au lieu de laisser revenir le passage d'origine. */
    fun annuler(id: Long): Boolean = essayer(false) {
        val valeurs = ContentValues().apply { put(CalendarContract.Events.STATUS, CalendarContract.Events.STATUS_CANCELED) }
        telephone.update(ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id), valeurs, null, null)
        estAnnule(id)
    }

    // ----- Les morceaux communs

    private fun passagesDe(idSerie: Long) = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_EXCEPTION_URI, idSerie)

    private fun fuseauDe(serie: Serie): ZoneId = try {
        serie.fuseau?.let(ZoneId::of) ?: ZoneId.systemDefault()
    } catch (e: DateTimeException) {
        ZoneId.systemDefault()
    }

    private fun valeursDeCreation(e: AEcrire) = ContentValues().apply {
        put(CalendarContract.Events.CALENDAR_ID, e.idAgenda)
        put(CalendarContract.Events.TITLE, e.titre)
        put(CalendarContract.Events.EVENT_LOCATION, e.lieu)
        put(CalendarContract.Events.DESCRIPTION, e.note)
        put(CalendarContract.Events.ALL_DAY, if (e.journee) 1 else 0)
        put(CalendarContract.Events.DTSTART, e.debut)
        if (e.regle == null) {
            put(CalendarContract.Events.DTEND, e.fin)
        } else {
            // Un événement répété a une durée et une règle, pas de fin.
            put(CalendarContract.Events.DURATION, ecrireDuree(e.debut, e.fin, e.journee))
            put(CalendarContract.Events.RRULE, e.regle)
        }
        put(CalendarContract.Events.EVENT_TIMEZONE, e.fuseau)
        put(CalendarContract.Events.HAS_ALARM, if (e.rappels.isEmpty()) 0 else 1)
    }

    /** Le titre, le lieu, la note et la présence de rappels : seulement ce qui a changé. */
    private fun textesChanges(avant: AEcrire, apres: AEcrire) = ContentValues().apply {
        if (apres.titre != avant.titre) put(CalendarContract.Events.TITLE, apres.titre)
        if (apres.lieu != avant.lieu) put(CalendarContract.Events.EVENT_LOCATION, apres.lieu)
        if (apres.note != avant.note) put(CalendarContract.Events.DESCRIPTION, apres.note)
        if (apres.rappels != avant.rappels) put(CalendarContract.Events.HAS_ALARM, if (apres.rappels.isEmpty()) 0 else 1)
    }

    /** Un événement simple a une fin ; un événement répété a une durée et une règle. Jamais les deux. */
    private fun ContentValues.mettreLaFin(e: AEcrire) {
        if (e.regle == null) {
            put(CalendarContract.Events.DTEND, e.fin)
            putNull(CalendarContract.Events.DURATION)
            putNull(CalendarContract.Events.RRULE)
        } else {
            putNull(CalendarContract.Events.DTEND)
            put(CalendarContract.Events.DURATION, ecrireDuree(e.debut, e.fin, e.journee))
            put(CalendarContract.Events.RRULE, e.regle)
        }
    }

    /** Arrête la série à la règle [coupee]. Son début est redit : le téléphone le demande avec toute règle. */
    private fun arreter(idSerie: Long, serie: Serie, coupee: String) =
        ContentProviderOperation.newUpdate(ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, idSerie))
            .withValue(CalendarContract.Events.DTSTART, serie.premierDebut)
            .withValue(CalendarContract.Events.RRULE, coupee)
            .build()

    /** Les rappels d'un événement créé dans le même lot, à la place [evenementEcritEn]. */
    private fun rappelsDe(rappels: List<Int>, evenementEcritEn: Int) = rappels.map { minutes ->
        ContentProviderOperation.newInsert(CalendarContract.Reminders.CONTENT_URI)
            .withValueBackReference(CalendarContract.Reminders.EVENT_ID, evenementEcritEn)
            .withValue(CalendarContract.Reminders.MINUTES, minutes)
            .withValue(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT)
            .build()
    }

    private fun rappelsRemplaces(id: Long, rappels: List<Int>): List<ContentProviderOperation> =
        listOf(
            ContentProviderOperation.newDelete(CalendarContract.Reminders.CONTENT_URI)
                .withSelection("${CalendarContract.Reminders.EVENT_ID}=?", arrayOf(id.toString())).build(),
        ) + rappels.map { minutes ->
            ContentProviderOperation.newInsert(CalendarContract.Reminders.CONTENT_URI)
                .withValue(CalendarContract.Reminders.EVENT_ID, id)
                .withValue(CalendarContract.Reminders.MINUTES, minutes)
                .withValue(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT)
                .build()
        }

    private fun regleDe(id: Long): String? =
        telephone.query(ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id), arrayOf(CalendarContract.Events.RRULE), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }

    /** Vrai si l'événement [id] est bien rangé comme le passage de [idSerie] qui commençait à [passage]. */
    private fun estUnPassageDe(id: Long, idSerie: Long, passage: Long): Boolean = telephone.query(
        ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id),
        arrayOf(CalendarContract.Events.ORIGINAL_ID, CalendarContract.Events.ORIGINAL_INSTANCE_TIME), null, null, null,
    )?.use { c -> c.moveToFirst() && !c.isNull(0) && c.getLong(0) == idSerie && c.getLong(1) == passage } ?: false

    private fun estAnnule(id: Long): Boolean = telephone.query(
        ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id), arrayOf(CalendarContract.Events.STATUS), null, null, null,
    )?.use { c -> c.moveToFirst() && !c.isNull(0) && c.getInt(0) == CalendarContract.Events.STATUS_CANCELED } ?: false

    /**
     * Relit l'événement [id] : vrai s'il est là, pas supprimé, et s'il dit bien ce que [e]
     * demandait, rappels compris. Un événement simple est comparé par sa fin ; un événement répété
     * par sa durée et sa règle.
     */
    private fun estEcrit(id: Long, e: AEcrire, avecLesDates: Boolean = true): Boolean {
        val colonnes = arrayOf(
            CalendarContract.Events.TITLE, CalendarContract.Events.EVENT_LOCATION, CalendarContract.Events.DESCRIPTION,
            CalendarContract.Events.ALL_DAY, CalendarContract.Events.DTSTART, CalendarContract.Events.DTEND,
            CalendarContract.Events.CALENDAR_ID, CalendarContract.Events.DELETED,
            CalendarContract.Events.RRULE, CalendarContract.Events.DURATION,
        )
        val evenement = telephone.query(ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id), colonnes, null, null, null)
            ?.use { c ->
                c.moveToFirst() && c.getInt(7) == 0 &&
                    c.getString(0).orEmpty().trim() == e.titre && c.getString(1).orEmpty().trim() == e.lieu &&
                    c.getString(2).orEmpty().trim() == e.note && c.getLong(6) == e.idAgenda &&
                    (
                        !avecLesDates || (
                            (c.getInt(3) != 0) == e.journee && c.getLong(4) == e.debut &&
                                if (e.regle == null) {
                                    c.getLong(5) == e.fin && c.getString(8).isNullOrBlank()
                                } else {
                                    c.getString(8) == e.regle && c.getString(9) == ecrireDuree(e.debut, e.fin, e.journee)
                                }
                            )
                        )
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

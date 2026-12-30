package io.github.auborddulit.mardimcfly.rappels

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.text.format.DateFormat
import androidx.compose.ui.graphics.toArgb
import io.github.auborddulit.kit.Accent
import io.github.auborddulit.kit.couleurAccent
import io.github.auborddulit.mardimcfly.Langues
import io.github.auborddulit.mardimcfly.MainActivity
import io.github.auborddulit.mardimcfly.R
import io.github.auborddulit.mardimcfly.Reglages
import io.github.auborddulit.mardimcfly.calcul.MemoireDesRappels
import io.github.auborddulit.mardimcfly.calcul.Occurrence
import io.github.auborddulit.mardimcfly.calcul.RAPPELS_D_AVANCE
import io.github.auborddulit.mardimcfly.calcul.RappelAffiche
import io.github.auborddulit.mardimcfly.calcul.verifierLesRappels
import io.github.auborddulit.mardimcfly.calcul.vraiDebut
import io.github.auborddulit.mardimcfly.donnees.CarnetDesRappels
import io.github.auborddulit.mardimcfly.donnees.LecteurAgendas
import io.github.auborddulit.mardimcfly.donnees.LectureImpossible
import io.github.auborddulit.mardimcfly.ecran.Ecriture
import io.github.auborddulit.mardimcfly.ecran.ecrireLigneDuRappel
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Affiche les rappels. Le calendrier du téléphone annonce chaque rappel à toutes les apps de
 * calendrier ; à chaque annonce, l'app relit les rappels et affiche ceux qui doivent sonner
 * ([verifier]). Rien n'est écrit dans les agendas, et rien ne sort du téléphone.
 *
 * Toutes ces fonctions lisent le téléphone : à ne pas appeler depuis l'écran directement.
 */
class Rappels(context: Context, private val maintenant: () -> Long = System::currentTimeMillis) {
    private val app = context.applicationContext
    private val notifications = app.getSystemService(NotificationManager::class.java)
    private val alarmes = app.getSystemService(AlarmManager::class.java)
    private val lecteur = LecteurAgendas(app)
    private val carnet = CarnetDesRappels(app)

    /** Vrai si le téléphone laisse l'app afficher ses rappels. */
    fun autorises(): Boolean = notifications.areNotificationsEnabled() &&
        notifications.getNotificationChannel(CANAL)?.importance != NotificationManager.IMPORTANCE_NONE

    /** Vrai si un événement de l'année qui vient a un rappel. */
    fun unRappelAVenir(): Boolean {
        if (!lecteur.accesAccorde()) return false
        val instant = maintenant()
        return try {
            lecteur.rappels(instant, instant + UN_AN, ZoneId.systemDefault()).isNotEmpty()
        } catch (e: SecurityException) {
            false
        } catch (e: LectureImpossible) {
            false
        }
    }

    /**
     * Fait sonner les rappels dont c'est l'heure, remet sans bruit ceux que le redémarrage a effacés,
     * corrige ceux dont l'événement a changé, retire ceux dont l'événement n'existe plus.
     */
    fun verifier(): Unit = synchronized(VERROU) {
        if (!lecteur.accesAccorde()) return
        if (!autorises()) {
            // Rien ne peut s'afficher. Les rappels déjà sonnés restent notés : ils ne sonneront pas deux fois.
            carnet.ecrire(MemoireDesRappels(sonnes = carnet.lire().sonnes))
            alarmes.cancel(prochaineVerification())
            return
        }
        val instant = maintenant()
        val zone = ZoneId.systemDefault()
        try {
            val rappels = lecteur.rappels(instant - RAPPELS_D_AVANCE, instant + RAPPELS_D_AVANCE, zone)
            val resultat = verifierLesRappels(rappels, carnet.lire(), instant, zone)
            preparerLeCanal()
            val nouveaux = resultat.aSonner.associateBy { it.passage.idEvenement to it.passage.debut }
            val enPlace = notifications.activeNotifications.associate { it.tag to ecritDans(it.notification) }
            val restants = resultat.memoire.affiches.filter { affiche ->
                val nouveau = nouveaux[affiche.idEvenement to affiche.debut]
                val passage = nouveau?.passage ?: lecteur.passage(affiche.idEvenement, affiche.debut)
                if (passage == null) notifications.cancel(etiquette(affiche.idEvenement, affiche.debut), NUMERO)
                else afficher(passage, affiche, zone, sonner = nouveau != null, enPlace)
                passage != null
            }
            carnet.ecrire(resultat.memoire.copy(affiches = restants))
            // Le téléphone annonce chaque rappel à l'heure. Cette alarme-ci est un filet, juste après, au cas où il l'oublierait.
            alarmes.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP, minOf((resultat.prochain ?: Long.MAX_VALUE - FILET) + FILET, instant + UN_JOUR), prochaineVerification(),
            )
        } catch (e: SecurityException) {
            // L'accès aux agendas vient d'être retiré : l'accueil le dira.
        } catch (e: LectureImpossible) {
            reessayerBientot(instant)
        } catch (e: IOException) {
            reessayerBientot(instant)
        }
    }

    /** « Vu », la notification balayée, ou touchée pour ouvrir l'événement : le rappel ne revient plus. */
    fun vu(idEvenement: Long, debut: Long): Unit = synchronized(VERROU) {
        notifications.cancel(etiquette(idEvenement, debut), NUMERO)
        val memoire = carnet.lire()
        try {
            carnet.ecrire(memoire.copy(affiches = memoire.affiches.filterNot { it.idEvenement == idEvenement && it.debut == debut }))
        } catch (e: IOException) {
            // Au pire, la notification revient sans bruit à la prochaine vérification.
        }
    }

    private fun reessayerBientot(instant: Long) =
        alarmes.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, instant + REESSAYER, prochaineVerification())

    private fun textes(): Context = Langues.contexte(app)

    /** « Rappels », dans les réglages du téléphone : son et bandeau en haut de l'écran, que l'utilisateur peut changer. */
    private fun preparerLeCanal() {
        val canal = NotificationChannel(CANAL, textes().getString(R.string.rappels), NotificationManager.IMPORTANCE_HIGH)
        canal.enableVibration(true)
        notifications.createNotificationChannel(canal)
    }

    private fun afficher(o: Occurrence, affiche: RappelAffiche, zone: ZoneId, sonner: Boolean, enPlace: Map<String?, Pair<String?, String?>>) {
        val contexte = textes()
        val textes = contexte.resources
        val ecriture = Ecriture(textes.configuration.locales[0], DateFormat.is24HourFormat(contexte))
        val aujourdHui: LocalDate = Instant.ofEpochMilli(maintenant()).atZone(zone).toLocalDate()
        val titre = o.titre.ifBlank { textes.getString(R.string.sans_titre) }
        val ligne = ecrireLigneDuRappel(o, zone, aujourdHui, ecriture, textes)
        val etiquette = etiquette(o.idEvenement, o.debut)
        if (!sonner && enPlace[etiquette] == titre to ligne) return

        val notification = Notification.Builder(contexte, CANAL)
            .setSmallIcon(R.drawable.ic_rappel)
            .setColor(couleur())
            .setSubText(textes.getString(R.string.rappel))
            .setContentTitle(titre)
            .setContentText(ligne)
            .setStyle(Notification.BigTextStyle().bigText(ligne))
            // Le téléphone écrit lui-même « dans 10 min », puis le temps passé, et le tient à jour. Une « Journée »
            // n'a pas d'heure : on y lit depuis quand le rappel est là.
            .setWhen(if (o.journee) affiche.sonneA else vraiDebut(o, zone))
            .setShowWhen(true)
            .setCategory(Notification.CATEGORY_EVENT)
            .setContentIntent(ouvrir(o))
            .setAutoCancel(true)
            .setDeleteIntent(dejaVu(o))
            .addAction(Notification.Action.Builder(null, textes.getString(R.string.rappel_vu), dejaVu(o)).build())
        if (!sonner) {
            // Sans bruit : dans un groupe où seul le résumé sonne, et il n'y a pas de résumé.
            notification.setGroup(SANS_BRUIT).setGroupAlertBehavior(Notification.GROUP_ALERT_SUMMARY)
        }
        notifications.notify(etiquette, NUMERO, notification.build())
    }

    /** Le titre et le texte d'une notification déjà affichée. */
    private fun ecritDans(n: Notification): Pair<String?, String?> =
        n.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() to n.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()

    /** L'accent choisi dans les réglages ; « Système » prend la couleur du téléphone quand il en a une. */
    private fun couleur(): Int {
        val accent = Reglages(app).accent
        return if (accent == Accent.SYSTEME && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) app.getColor(android.R.color.system_accent1_600)
        else couleurAccent(accent, sombre = false).toArgb()
    }

    private fun ouvrir(o: Occurrence): PendingIntent = PendingIntent.getActivity(
        app, 0,
        Intent(app, MainActivity::class.java).setAction(OUVRIR).setData(adresse(o.idEvenement, o.debut)).putExtra(FIN, o.fin)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun dejaVu(o: Occurrence): PendingIntent = PendingIntent.getBroadcast(
        app, 0,
        Intent(app, RappelVu::class.java).setAction(VU).setData(adresse(o.idEvenement, o.debut)),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun prochaineVerification(): PendingIntent = PendingIntent.getBroadcast(
        app, 0, Intent(app, RappelVu::class.java).setAction(VERIFIER), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    companion object {
        internal const val CANAL = "rappels"
        internal const val VU = "io.github.auborddulit.mardimcfly.VU"
        internal const val VERIFIER = "io.github.auborddulit.mardimcfly.VERIFIER"
        private const val OUVRIR = "io.github.auborddulit.mardimcfly.OUVRIR"
        private const val FIN = "fin"
        private const val SANS_BRUIT = "sans bruit"
        private const val NUMERO = 1
        private const val UN_JOUR = 24 * 60 * 60_000L
        private const val UN_AN = 366 * UN_JOUR
        private const val FILET = 60_000L
        private const val REESSAYER = 2 * 60_000L

        /** Une seule vérification à la fois : deux annonces en même temps ne doivent pas faire sonner deux fois. */
        private val VERROU = Any()

        private fun etiquette(idEvenement: Long, debut: Long) = "$idEvenement/$debut"

        // L'adresse distingue les boutons de deux notifications ; elle ne sert qu'à l'intérieur de l'app.
        private fun adresse(idEvenement: Long, debut: Long): Uri = Uri.parse("rappel:$idEvenement/$debut")

        /** Le passage que désigne une notification : le numéro de l'événement et son début. */
        internal fun passageDe(intention: Intent): Pair<Long, Long>? {
            val nombres = intention.data?.takeIf { it.scheme == "rappel" }?.schemeSpecificPart?.split('/')?.map { it.toLongOrNull() ?: return null }
            return if (nombres?.size == 2) nombres[0] to nombres[1] else null
        }

        /** L'événement à ouvrir quand une notification a été touchée, ou rien pour toute autre ouverture de l'app. */
        fun evenementAOuvrir(intention: Intent?): Occurrence? {
            if (intention?.action != OUVRIR) return null
            // Rouverte depuis la liste des apps récentes, l'app ne revient pas sur un vieux rappel.
            if (intention.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return null
            val (id, debut) = passageDe(intention) ?: return null
            return Occurrence(id, debut, intention.getLongExtra(FIN, debut), journee = false, titre = "", lieu = "", idAgenda = 0)
        }
    }
}

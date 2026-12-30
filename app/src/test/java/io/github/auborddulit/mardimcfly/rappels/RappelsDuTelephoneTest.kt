package io.github.auborddulit.mardimcfly.rappels

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.ContentValues
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import android.service.notification.StatusBarNotification
import io.github.auborddulit.mardimcfly.MainActivity
import io.github.auborddulit.mardimcfly.Reglages
import io.github.auborddulit.mardimcfly.SuiteDeLaDemande
import io.github.auborddulit.mardimcfly.calcul.MemoireDesRappels
import io.github.auborddulit.mardimcfly.calcul.RappelAffiche
import io.github.auborddulit.mardimcfly.donnees.CarnetDesRappels
import io.github.auborddulit.mardimcfly.donnees.FauxCalendrier
import io.github.auborddulit.mardimcfly.suiteDeLaDemande
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.TimeZone

/**
 * Les notifications de rappel, du calendrier du téléphone jusqu'à l'affichage, contre un faux
 * calendrier. Données fictives : on est le mercredi 17 juin 2026, à Paris.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "fr-rFR")
class RappelsDuTelephoneTest {
    private lateinit var telephone: FauxCalendrier
    private val app: Application get() = RuntimeEnvironment.getApplication()
    private val notifications get() = app.getSystemService(NotificationManager::class.java)
    private val fuseauDOrigine = TimeZone.getDefault()
    private var maintenant = 0L

    @Before fun preparer() {
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Paris"))
        telephone = Robolectric.buildContentProvider(FauxCalendrier::class.java).create(CalendarContract.AUTHORITY).get()
        shadowOf(app).grantPermissions(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR, Manifest.permission.POST_NOTIFICATIONS)
    }

    @After fun ranger() = TimeZone.setDefault(fuseauDOrigine)

    private fun a(quand: String) = LocalDateTime.parse("2026-06-$quand").atZone(ZoneId.of("Europe/Paris")).toInstant().toEpochMilli()

    private fun evenement(
        id: Long, titre: String, debut: Long, fin: Long, vararg minutes: Int, lieu: String = "", journee: Boolean = false,
        methode: Int = CalendarContract.Reminders.METHOD_ALERT,
    ) {
        telephone.evenements[id] = ContentValues().apply {
            put(CalendarContract.Events.TITLE, titre)
            put(CalendarContract.Events.EVENT_LOCATION, lieu)
            put(CalendarContract.Events.DTSTART, debut)
            put(CalendarContract.Events.DTEND, fin)
            put(CalendarContract.Events.ALL_DAY, if (journee) 1 else 0)
            put(CalendarContract.Events.CALENDAR_ID, 1)
            put(CalendarContract.Events.STATUS, CalendarContract.Events.STATUS_CONFIRMED)
            put(CalendarContract.Events.SELF_ATTENDEE_STATUS, 0)
            put(CalendarContract.Events.DELETED, 0)
        }
        for (m in minutes) telephone.rappels.add(
            ContentValues().apply {
                put(CalendarContract.Reminders.EVENT_ID, id)
                put(CalendarContract.Reminders.MINUTES, m)
                put(CalendarContract.Reminders.METHOD, methode)
            },
        )
    }

    private fun revue() = evenement(1, "Revue de sprint", a("17T10:00"), a("17T11:30"), 10, lieu = "Visio")

    private fun verifier(quand: String) {
        maintenant = a(quand)
        rappels().verifier()
    }

    private fun rappels() = Rappels(app) { maintenant }
    private fun affichees(): List<StatusBarNotification> = notifications.activeNotifications.toList()
    private fun titre(n: Notification) = n.extras.getCharSequence(Notification.EXTRA_TITLE).toString()
    private fun texte(n: Notification) = n.extras.getCharSequence(Notification.EXTRA_TEXT).toString().replace('\u00A0', ' ')
    private fun sansBruit(n: Notification) = n.group != null && n.groupAlertBehavior == Notification.GROUP_ALERT_SUMMARY

    @Test fun `un rappel s'affiche a son heure, avec son texte et un seul bouton`() {
        revue()
        verifier("17T09:49")
        assertTrue(affichees().isEmpty())
        verifier("17T09:50")
        val n = affichees().single().notification
        assertEquals("Revue de sprint", titre(n))
        assertEquals("10:00 – 11:30 · Visio", texte(n))
        assertEquals("Rappel", n.extras.getCharSequence(Notification.EXTRA_SUB_TEXT).toString())
        assertEquals(listOf("Vu"), n.actions.map { it.title.toString() })
        assertFalse(sansBruit(n))
        // Le compte à rebours du téléphone part du début de l'événement.
        assertEquals(a("17T10:00"), n.`when`)
        assertTrue(n.extras.getBoolean(Notification.EXTRA_SHOW_WHEN))
    }

    @Test fun `le canal sonne, vibre et affiche un bandeau`() {
        revue()
        verifier("17T09:50")
        val canal = notifications.getNotificationChannel(Rappels.CANAL)
        assertEquals("Rappels", canal.name.toString())
        assertEquals(NotificationManager.IMPORTANCE_HIGH, canal.importance)
        assertTrue(canal.shouldVibrate())
        assertNotNull(canal.sound)
    }

    @Test fun `Vu l'enleve pour de bon`() {
        revue()
        verifier("17T09:50")
        rappels().vu(1, a("17T10:00"))
        assertTrue(affichees().isEmpty())
        verifier("17T09:51")
        verifier("17T12:00")
        assertTrue(affichees().isEmpty())
    }

    @Test fun `le bouton Vu et le balayage disent quel rappel est vu, toucher ouvre l'evenement`() {
        revue()
        evenement(2, "Dentiste", a("17T10:00"), a("17T10:30"), 10)
        verifier("17T09:50")
        val parTitre = affichees().associate { titre(it.notification) to it.notification }
        for ((nom, id) in listOf("Revue de sprint" to 1L, "Dentiste" to 2L)) {
            val n = parTitre.getValue(nom)
            for (bouton in listOf(n.actions.single().actionIntent, n.deleteIntent)) {
                val intention = shadowOf(bouton).savedIntent
                assertEquals(RappelVu::class.java.name, intention.component?.className)
                assertEquals(Rappels.VU, intention.action)
                assertEquals(id to a("17T10:00"), Rappels.passageDe(intention))
            }
            val ouvrir = shadowOf(n.contentIntent).savedIntent
            assertEquals(MainActivity::class.java.name, ouvrir.component?.className)
            val evenement = Rappels.evenementAOuvrir(ouvrir)!!
            assertEquals(listOf(id, a("17T10:00")), listOf(evenement.idEvenement, evenement.debut))
        }
        assertEquals(a("17T11:30"), Rappels.evenementAOuvrir(shadowOf(parTitre.getValue("Revue de sprint").contentIntent).savedIntent)!!.fin)
    }

    @Test fun `ouvrir l'app normalement, ou depuis les apps recentes, n'ouvre aucun evenement`() {
        revue()
        verifier("17T09:50")
        assertNull(Rappels.evenementAOuvrir(null))
        assertNull(Rappels.evenementAOuvrir(Intent(Intent.ACTION_MAIN)))
        val touchee = Intent(shadowOf(affichees().single().notification.contentIntent).savedIntent)
        assertNull(Rappels.evenementAOuvrir(touchee.addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)))
        assertNull(Rappels.passageDe(Intent().setData(Uri.parse("rappel:abc/12"))))
    }

    @Test fun `apres un redemarrage, un rappel pas encore vu revient sans bruit`() {
        revue()
        verifier("17T09:50")
        notifications.cancelAll() // le redémarrage efface tout, sans que l'utilisateur ait rien vu
        verifier("17T12:00")
        val n = affichees().single().notification
        assertEquals("Revue de sprint", titre(n))
        assertTrue(sansBruit(n))
    }

    @Test fun `un rappel manque telephone eteint sonne au redemarrage`() {
        revue()
        verifier("16T22:00")
        verifier("17T14:00")
        assertFalse(sansBruit(affichees().single().notification))
    }

    @Test fun `l'evenement change de titre, la notification suit sans bruit`() {
        revue()
        verifier("17T09:50")
        telephone.evenements.getValue(1).put(CalendarContract.Events.TITLE, "Revue de sprint 12")
        verifier("17T09:52")
        val n = affichees().single().notification
        assertEquals("Revue de sprint 12", titre(n))
        assertTrue(sansBruit(n))
    }

    @Test fun `l'evenement est supprime, sa notification disparait`() {
        revue()
        verifier("17T09:50")
        telephone.evenements.clear()
        verifier("17T09:52")
        assertTrue(affichees().isEmpty())
        assertTrue(CarnetDesRappels(app).lire().affiches.isEmpty())
    }

    @Test fun `une Journee montre depuis quand le rappel est la, pas un compte a rebours`() {
        val debut = LocalDateTime.parse("2026-06-17T00:00").toInstant(ZoneOffset.UTC).toEpochMilli()
        evenement(3, "Anniversaire de Camille", debut, debut + 86_400_000, -9 * 60, journee = true)
        verifier("17T08:59")
        assertTrue(affichees().isEmpty())
        verifier("17T09:00")
        val n = affichees().single().notification
        assertEquals("Mercredi 17 juin · Journée", texte(n))
        assertEquals(a("17T09:00"), n.`when`)
    }

    @Test fun `ni un mail, ni un evenement annule ou refuse ne sonne`() {
        evenement(1, "Par mail", a("17T10:00"), a("17T11:00"), 10, methode = CalendarContract.Reminders.METHOD_EMAIL)
        evenement(2, "Annulé", a("17T10:00"), a("17T11:00"), 10)
        telephone.evenements.getValue(2).put(CalendarContract.Events.STATUS, CalendarContract.Events.STATUS_CANCELED)
        evenement(3, "Refusé", a("17T10:00"), a("17T11:00"), 10)
        telephone.evenements.getValue(3).put(CalendarContract.Events.SELF_ATTENDEE_STATUS, CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED)
        verifier("17T09:50")
        assertTrue(affichees().isEmpty())
    }

    @Test fun `un evenement sans titre s'ecrit Sans titre`() {
        evenement(1, "", a("17T10:00"), a("17T11:00"), 10)
        verifier("17T09:50")
        assertEquals("Sans titre", titre(affichees().single().notification))
    }

    @Test fun `les rappels n'ecrivent rien dans les agendas`() {
        revue()
        verifier("17T09:50")
        rappels().vu(1, a("17T10:00"))
        assertEquals(0, telephone.ecritures)
    }

    // ----- L'alarme de secours

    private fun alarme() = shadowOf(app.getSystemService(AlarmManager::class.java)).scheduledAlarms.singleOrNull()

    @Test fun `une alarme de secours suit de pres le prochain rappel, ou revient le lendemain`() {
        revue()
        verifier("17T08:00")
        assertEquals(a("17T09:51"), alarme()!!.triggerAtMs)
        verifier("17T09:51")
        assertEquals(a("18T09:51"), alarme()!!.triggerAtMs)
    }

    @Test fun `le calendrier ne repond pas, l'app reessaie bientot et ne perd rien`() {
        revue()
        verifier("17T09:00")
        telephone.muet = true
        verifier("17T09:50")
        assertTrue(affichees().isEmpty())
        assertEquals(a("17T09:52"), alarme()!!.triggerAtMs)
        telephone.muet = false
        verifier("17T09:52")
        assertEquals(1, affichees().size)
    }

    // ----- Les accords de l'utilisateur

    @Test fun `notifications coupees, rien ne s'affiche ni ne se rattrape en bloc plus tard`() {
        revue()
        verifier("16T08:00")
        shadowOf(notifications).setNotificationsEnabled(false)
        assertFalse(rappels().autorises())
        verifier("17T09:50")
        assertTrue(affichees().isEmpty())
        assertNull(alarme())
        shadowOf(notifications).setNotificationsEnabled(true)
        verifier("18T09:00")
        assertTrue(affichees().isEmpty())
    }

    @Test fun `autorisees juste apres l'heure, le rappel s'affiche encore`() {
        revue()
        shadowOf(notifications).setNotificationsEnabled(false)
        verifier("17T09:50")
        shadowOf(notifications).setNotificationsEnabled(true)
        verifier("17T09:55")
        assertEquals(1, affichees().size)
    }

    @Test fun `sans acces aux agendas, rien ne se passe`() {
        revue()
        shadowOf(app).denyPermissions(Manifest.permission.READ_CALENDAR)
        verifier("17T09:50")
        assertTrue(affichees().isEmpty())
        assertFalse(rappels().unRappelAVenir())
    }

    @Test fun `la carte attend qu'un evenement a venir ait un rappel`() {
        maintenant = a("17T08:00")
        assertFalse(rappels().unRappelAVenir())
        evenement(1, "Sans rappel", a("17T10:00"), a("17T11:00"))
        assertFalse(rappels().unRappelAVenir())
        evenement(2, "Conférence Mobilis", a("17T10:00") + 200 * 86_400_000L, a("17T11:00") + 200 * 86_400_000L, 30)
        assertTrue(rappels().unRappelAVenir())
        // Un rappel déjà passé ne compte pas.
        telephone.evenements.remove(2)
        evenement(3, "Hier", a("16T10:00"), a("16T11:00"), 30)
        assertFalse(rappels().unRappelAVenir())
    }

    @Test fun `la reponse a la question du telephone`() {
        assertEquals(SuiteDeLaDemande.REPONDU, suiteDeLaDemande(accorde = true, expliquer = false, dejaSansReponse = false))
        assertEquals(SuiteDeLaDemande.REPONDU, suiteDeLaDemande(accorde = false, expliquer = true, dejaSansReponse = false))
        assertEquals(SuiteDeLaDemande.SANS_REPONSE, suiteDeLaDemande(accorde = false, expliquer = false, dejaSansReponse = false))
        // Le téléphone ne pose plus la question : le bouton ne doit pas rester sans effet.
        assertEquals(SuiteDeLaDemande.OUVRIR_LES_REGLAGES, suiteDeLaDemande(accorde = false, expliquer = false, dejaSansReponse = true))
    }

    @Test fun `a l'installation, la question n'a pas encore eu de reponse`() {
        assertFalse(Reglages(app).notificationsRepondues)
        assertFalse(Reglages(app).notificationsSansReponse)
    }

    // ----- Le téléphone réveille bien l'app

    @Test fun `l'app ecoute l'annonce de rappel, les changements d'agenda et le redemarrage`() {
        fun ecoute(intention: Intent) = app.packageManager.queryBroadcastReceivers(intention.setPackage(app.packageName), 0)
            .any { it.activityInfo.name == AnnoncesDuTelephone::class.java.name }
        assertTrue(ecoute(Intent(CalendarContract.ACTION_EVENT_REMINDER, Uri.parse("content://com.android.calendar/1781682600000"))))
        assertTrue(ecoute(Intent(Intent.ACTION_PROVIDER_CHANGED, CalendarContract.CONTENT_URI)))
        for (action in listOf(
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED, Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_LOCALE_CHANGED,
        )) assertTrue(action, ecoute(Intent(action)))
    }

    // ----- Le carnet

    @Test fun `le carnet rend ce qu'on y ecrit, et un carnet abime ne bloque rien`() {
        val carnet = CarnetDesRappels(app)
        assertEquals(MemoireDesRappels(), carnet.lire())
        val memoire = MemoireDesRappels(mapOf("1/1781683200000/10" to 5L), setOf("2/3/-540"), listOf(RappelAffiche(1, 2, 3)))
        carnet.ecrire(memoire)
        assertEquals(memoire, CarnetDesRappels(app).lire())
        File(app.noBackupFilesDir, "rappels.txt").writeText("sonne\naffiche 1 x\n\n???\nattendu 7/8/9\n")
        assertEquals(MemoireDesRappels(attendus = setOf("7/8/9")), carnet.lire())
    }
}

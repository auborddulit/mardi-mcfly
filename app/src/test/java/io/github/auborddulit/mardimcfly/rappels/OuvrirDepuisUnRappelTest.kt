package io.github.auborddulit.mardimcfly.rappels

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.ContentValues
import android.content.Intent
import android.provider.CalendarContract
import android.provider.Settings
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import io.github.auborddulit.mardimcfly.MainActivity
import io.github.auborddulit.mardimcfly.Reglages
import io.github.auborddulit.mardimcfly.donnees.FauxCalendrier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** L'app entière, ouverte depuis une notification ou avec les notifications pas encore autorisées. Données fictives. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "fr-rFR-w412dp-h915dp-mdpi")
class OuvrirDepuisUnRappelTest {
    @get:Rule val ecran = createEmptyComposeRule()

    private val app: Application get() = RuntimeEnvironment.getApplication()
    private val notifications get() = app.getSystemService(NotificationManager::class.java)

    @Before fun preparer() {
        // Android garde l'application du premier test pour tout le processus : sans cette remise à zéro,
        // les tests suivants liraient les réglages et la mémoire des rappels d'un autre test.
        ViewModelProvider.AndroidViewModelFactory::class.java.getDeclaredField("_instance").apply { isAccessible = true }.set(null, null)
        val telephone = Robolectric.buildContentProvider(FauxCalendrier::class.java).create(CalendarContract.AUTHORITY).get()
        shadowOf(app).grantPermissions(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
        Reglages(app).premierLancementVu = true
        telephone.agenda(1, "Projet")
        val dansDixMinutes = System.currentTimeMillis() + 10 * 60_000
        telephone.evenements[1] = ContentValues().apply {
            put(CalendarContract.Events.TITLE, "Revue de sprint")
            put(CalendarContract.Events.EVENT_LOCATION, "Visio")
            put(CalendarContract.Events.DTSTART, dansDixMinutes)
            put(CalendarContract.Events.DTEND, dansDixMinutes + 90 * 60_000)
            put(CalendarContract.Events.ALL_DAY, 0)
            put(CalendarContract.Events.CALENDAR_ID, 1)
            put(CalendarContract.Events.CALENDAR_DISPLAY_NAME, "Projet")
            put(CalendarContract.Events.DELETED, 0)
        }
        // Un rappel qui vient de sonner, et un autre dans cinq minutes.
        for (minutes in listOf(15, 5)) telephone.rappels.add(
            ContentValues().apply {
                put(CalendarContract.Reminders.EVENT_ID, 1)
                put(CalendarContract.Reminders.MINUTES, minutes)
                put(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT)
            },
        )
    }

    private fun attendre(texte: String) = ecran.waitUntil(10_000) {
        shadowOf(android.os.Looper.getMainLooper()).idle()
        ecran.onAllNodesWithText(texte).fetchSemanticsNodes().isNotEmpty()
    }

    @Test fun `toucher la notification ouvre l'evenement, et elle s'en va`() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        Rappels(app).verifier()
        val touchee = shadowOf(notifications.activeNotifications.single().notification.contentIntent).savedIntent
        ActivityScenario.launch<MainActivity>(touchee).use {
            attendre("Revue de sprint")
            ecran.onNodeWithText("Événement").assertExists()
            ecran.waitUntil(10_000) { notifications.activeNotifications.isEmpty() }
            // Le retour mène à l'accueil.
            ecran.onNodeWithContentDescription("Retour").performClick()
            attendre("Agenda")
        }
    }

    @Test fun `app deja ouverte dans les reglages, toucher la notification montre l'evenement`() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        Rappels(app).verifier()
        val touchee = shadowOf(notifications.activeNotifications.single().notification.contentIntent).savedIntent
        ActivityScenario.launch(MainActivity::class.java).use { scene ->
            attendre("Agenda")
            ecran.onNodeWithContentDescription("Réglages").performClick()
            attendre("Notifications")
            ecran.onNodeWithText("Notifications").performClick()
            var ouverte: Intent? = null
            scene.onActivity { ouverte = shadowOf(it).nextStartedActivity }
            assertEquals(Settings.ACTION_APP_NOTIFICATION_SETTINGS, ouverte?.action)
            var lancement: Intent? = null
            scene.onActivity { a ->
                lancement = a.intent
                MainActivity::class.java.getDeclaredMethod("onNewIntent", Intent::class.java).apply { isAccessible = true }.invoke(a, touchee)
            }
            attendre("Événement")
            attendre("Revue de sprint")
            // L'outil de test reconnaît l'écran à l'intent de son lancement : sans lui, il attend 45 s à la fermeture.
            scene.onActivity { it.intent = lancement }
        }
    }

    @Test fun `notifications pas encore autorisees, la carte est la`() {
        shadowOf(notifications).setNotificationsEnabled(false)
        ActivityScenario.launch(MainActivity::class.java).use {
            attendre("Autoriser les notifications")
            assertTrue(notifications.activeNotifications.isEmpty())
        }
    }

    @Test fun `apres un refus, la carte ne revient pas`() {
        shadowOf(notifications).setNotificationsEnabled(false)
        Reglages(app).notificationsRepondues = true
        ActivityScenario.launch(MainActivity::class.java).use {
            attendre("Agenda")
            ecran.onNodeWithContentDescription("Réglages").performClick()
            attendre("Coupées")
            ecran.onNodeWithContentDescription("Retour").performClick()
            attendre("Agenda")
            ecran.onAllNodesWithText("Autoriser les notifications").fetchSemanticsNodes().let { assertTrue(it.isEmpty()) }
        }
    }

    @Test fun `chercher, ouvrir un resultat, revenir a la liste, puis a l'accueil`() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        ActivityScenario.launch(MainActivity::class.java).use {
            attendre("Agenda")
            ecran.onNodeWithContentDescription("Chercher").performClick()
            attendre("Que cherches-tu\u00A0?")
            ecran.onNodeWithContentDescription("Titre ou lieu").performTextInput("visio")
            attendre("1 événement, cherché dans les titres et les lieux.")
            ecran.onNodeWithContentDescription("Revue de sprint", substring = true).performClick()
            attendre("Événement")
            ecran.onNodeWithContentDescription("Retour").performClick()
            // La liste est restée là, avec ce qui était cherché, et le clavier ne se rouvre pas.
            attendre("1 événement, cherché dans les titres et les lieux.")
            ecran.onNodeWithContentDescription("Titre ou lieu").assertIsNotFocused()
            ecran.onNodeWithContentDescription("Retour").performClick()
            attendre("Agenda")
            // Rouverte, la recherche est vide.
            ecran.onNodeWithContentDescription("Chercher").performClick()
            attendre("Que cherches-tu\u00A0?")
        }
    }
}

package io.github.auborddulit.mardimcfly

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import io.github.auborddulit.kit.KitTheme
import io.github.auborddulit.mardimcfly.ecran.EcranAccueil
import io.github.auborddulit.mardimcfly.ecran.EcranPremierLancement
import io.github.auborddulit.mardimcfly.ecran.Onglet
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime

class MainActivity : ComponentActivity() {
    private val modele: ModeleAccueil by viewModels()
    private lateinit var reglages: Reglages

    /** Vrai tant que l'utilisateur n'a pas répondu à l'écran du premier lancement. */
    private var premierLancement by mutableStateOf(false)

    /** La date et l'heure qu'il est, remises à jour à chaque minute tant que l'app est à l'écran. */
    private var instant by mutableStateOf(LocalDateTime.now())

    // La question d'Android « Autoriser Mardi McFly à accéder à ton agenda ? ». Quelle que soit
    // la réponse, le premier lancement est fini : un refus mène à la carte « Ouvrir les réglages ».
    private val demandeAcces = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        reglages.premierLancementVu = true
        premierLancement = false
        modele.recharger()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        reglages = Reglages(this)
        premierLancement = !reglages.premierLancementVu

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    val maintenant = LocalDateTime.now()
                    val jourChange = maintenant.toLocalDate() != instant.toLocalDate()
                    instant = maintenant
                    if (jourChange && !premierLancement) modele.recharger()
                    // Jusqu'au début de la minute suivante.
                    delay(60_000L - (maintenant.second * 1000L + maintenant.nano / 1_000_000L) + 20L)
                }
            }
        }

        setContent {
            KitTheme {
                if (premierLancement) {
                    EcranPremierLancement(
                        jour = instant.dayOfMonth,
                        onAutoriser = {
                            demandeAcces.launch(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR))
                        },
                    )
                } else {
                    EcranAccueil(
                        etat = modele.etat,
                        instant = instant,
                        semaines = modele.semaines,
                        mois = modele.lesMois,
                        prochain = modele.prochain,
                        onVoirSemaine = modele::voirSemaine,
                        onVoirMois = modele::voirMois,
                        onJourVide = modele::chercherLeProchain,
                        onOngletChoisi = { reglages.derniereVue = it.name },
                        onOuvrirLesReglages = ::ouvrirLesReglagesDuTelephone,
                        onRecharger = { modele.recharger() },
                        onVoirPlusTot = modele::voirPlusTot,
                        onVoirPlusTard = modele::voirPlusTard,
                        // L'app se rouvre sur la dernière vue utilisée ; la toute première fois, sur Agenda.
                        ongletDeDepart = Onglet.entries.firstOrNull { it.name == reglages.derniereVue } ?: Onglet.AGENDA,
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Au retour dans l'app : l'accès a pu être accordé dans les réglages, les agendas ont pu changer.
        if (!premierLancement) modele.recharger()
    }

    /** Ouvre la page de Mardi McFly dans les réglages du téléphone, où l'accès aux agendas s'accorde. */
    private fun ouvrirLesReglagesDuTelephone() {
        val page = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
        try {
            startActivity(page)
        } catch (e: ActivityNotFoundException) {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }
}

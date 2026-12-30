package io.github.auborddulit.mardimcfly

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import io.github.auborddulit.kit.KitTheme
import io.github.auborddulit.mardimcfly.ecran.EcranAccueil
import io.github.auborddulit.mardimcfly.ecran.EcranDetail
import io.github.auborddulit.mardimcfly.ecran.EcranPremierLancement
import io.github.auborddulit.mardimcfly.ecran.Onglet
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime

class MainActivity : ComponentActivity() {
    private val modele: ModeleAccueil by viewModels()
    private val detail: ModeleDetail by viewModels()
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
                // L'accueil retrouve sa vue, son jour choisi et sa place dans la liste au retour d'un événement.
                val accueil = rememberSaveableStateHolder()
                // L'événement ouvert n'a pas pu être lu : l'écran s'est refermé, l'accueil relit et dit pourquoi.
                LaunchedEffect(detail.echec) {
                    if (detail.echec) {
                        modele.recharger()
                        detail.echecVu()
                    }
                }
                if (premierLancement) {
                    EcranPremierLancement(
                        jour = instant.dayOfMonth,
                        onAutoriser = {
                            demandeAcces.launch(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR))
                        },
                    )
                } else if (detail.etat != EtatDetail.Ferme) {
                    BackHandler { detail.fermer() }
                    EcranDetail(
                        etat = detail.etat,
                        instant = instant,
                        onRetour = detail::fermer,
                        onOuvrirLeLieu = ::ouvrirDansLesCartes,
                        onOuvrirLeLien = ::ouvrirLeLien,
                    )
                } else accueil.SaveableStateProvider("accueil") {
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
                        onEvenement = { detail.ouvrir(it.occurrence) },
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
        if (!premierLancement) {
            modele.recharger()
            detail.recharger()
        }
    }

    /**
     * Passe le [lieu] à l'app de cartes du téléphone. Mardi McFly ne lit pas la position et ne va
     * pas sur Internet : c'est l'autre app qui cherche l'endroit. Rend faux s'il n'y a aucune app de cartes.
     */
    private fun ouvrirDansLesCartes(lieu: String): Boolean =
        ouvrirAilleurs(Uri.parse("geo:0,0?q=" + Uri.encode(lieu)))

    /** Passe l'[adresse] d'un site au navigateur du téléphone. Rend faux s'il n'y a aucune app pour l'ouvrir. */
    private fun ouvrirLeLien(adresse: String): Boolean = ouvrirAilleurs(Uri.parse(adresse))

    private fun ouvrirAilleurs(adresse: Uri): Boolean = try {
        startActivity(Intent(Intent.ACTION_VIEW, adresse))
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: SecurityException) {
        false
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

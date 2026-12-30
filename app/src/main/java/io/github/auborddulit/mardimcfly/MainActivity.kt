package io.github.auborddulit.mardimcfly

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import io.github.auborddulit.kit.KitTheme
import io.github.auborddulit.mardimcfly.calcul.VersionDuJournal
import io.github.auborddulit.mardimcfly.calcul.lireLeJournal
import io.github.auborddulit.mardimcfly.ecran.EcranAPropos
import io.github.auborddulit.mardimcfly.ecran.EcranAccueil
import io.github.auborddulit.mardimcfly.ecran.EcranAgendasAffiches
import io.github.auborddulit.mardimcfly.ecran.EcranDetail
import io.github.auborddulit.mardimcfly.ecran.EcranPremierLancement
import io.github.auborddulit.mardimcfly.ecran.EcranQuoiDeNeuf
import io.github.auborddulit.mardimcfly.ecran.EcranReglages
import io.github.auborddulit.mardimcfly.ecran.Onglet
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.IOException
import java.time.LocalDateTime

/** Les écrans ouverts depuis la roue dentée, par-dessus l'accueil. */
private enum class Ecran { REGLAGES, AGENDAS_AFFICHES, A_PROPOS, QUOI_DE_NEUF }

class MainActivity : ComponentActivity() {
    private val modele: ModeleAccueil by viewModels()
    private val detail: ModeleDetail by viewModels()
    private val choix: ModeleReglages by viewModels()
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

    // Android 10 à 12 : l'écran est écrit dans la langue choisie dans les réglages de l'app.
    override fun attachBaseContext(base: Context) = super.attachBaseContext(Langues.contexte(base))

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

        val langue = Langues.choisie(this)
        val version = versionDeLApp()
        setContent {
            // Le thème et la couleur d'accent choisis dans les réglages s'appliquent tout de suite.
            KitTheme(mode = choix.theme, accent = choix.accent) {
                // Les écrans ouverts par-dessus l'accueil, du plus ancien au plus récent. Le retour ferme le dernier.
                var pile by rememberSaveable { mutableStateOf(listOf<String>()) }
                val ouvert = pile.lastOrNull()?.let { nom -> Ecran.entries.firstOrNull { it.name == nom } }
                val ouvrir: (Ecran) -> Unit = { pile = pile + it.name }
                val fermer: () -> Unit = { pile = pile.dropLast(1) }
                // Un réglage a changé ce que l'accueil affiche (couleurs, premier jour, agenda caché) : il relit.
                LaunchedEffect(choix.changements) { if (choix.changements > 0) modele.recharger() }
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
                } else if (ouvert != null) {
                    BackHandler { fermer() }
                    when (ouvert) {
                        Ecran.REGLAGES -> EcranReglages(
                            agendas = choix.agendas,
                            couleursDesAgendas = choix.couleursDesAgendas,
                            onCouleursDesAgendas = choix::choisirLesCouleurs,
                            premierJour = choix.premierJour,
                            onPremierJour = choix::choisirLePremierJour,
                            theme = choix.theme,
                            onTheme = choix::choisirLeTheme,
                            accent = choix.accent,
                            onAccent = choix::choisirLAccent,
                            langue = langue,
                            onLangue = { Langues.choisir(this@MainActivity, it) },
                            version = version,
                            onAgendasAffiches = { ouvrir(Ecran.AGENDAS_AFFICHES) },
                            onAPropos = { ouvrir(Ecran.A_PROPOS) },
                            onRetour = fermer,
                        )
                        Ecran.AGENDAS_AFFICHES -> EcranAgendasAffiches(
                            agendas = choix.agendas,
                            couleursDesAgendas = choix.couleursDesAgendas,
                            echecDEcriture = choix.echecDEcriture,
                            onEchecVu = choix::echecVu,
                            onAfficher = choix::afficher,
                            onAccent = choix::choisirLAccentDeLAgenda,
                            onOuvrirLesReglages = ::ouvrirLesReglagesDuTelephone,
                            onRecharger = choix::lireLesAgendas,
                            onRetour = fermer,
                        )
                        Ecran.A_PROPOS -> EcranAPropos(
                            jour = instant.dayOfMonth,
                            version = version,
                            onQuoiDeNeuf = { ouvrir(Ecran.QUOI_DE_NEUF) },
                            onOuvrirLeLien = ::ouvrirLeLien,
                            onRetour = fermer,
                        )
                        Ecran.QUOI_DE_NEUF -> EcranQuoiDeNeuf(remember { journal() }, fermer)
                    }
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
                        onReglages = {
                            choix.lireLesAgendas()
                            ouvrir(Ecran.REGLAGES)
                        },
                        onOuvrirLesReglages = ::ouvrirLesReglagesDuTelephone,
                        onRecharger = { modele.recharger() },
                        onVoirPlusTot = modele::voirPlusTot,
                        onVoirPlusTard = modele::voirPlusTard,
                        // L'app se rouvre sur la dernière vue utilisée ; la toute première fois, sur Agenda.
                        ongletDeDepart = Onglet.entries.firstOrNull { it.name == reglages.derniereVue } ?: Onglet.AGENDA,
                        debutDeSemaine = choix.premierJour,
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
            choix.lireLesAgendas()
        }
    }

    /** Le numéro de version de l'app installée (« 0.1.12 »), pour les réglages et « À propos ». */
    private fun versionDeLApp(): String = try {
        packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
    } catch (e: Exception) {
        ""
    }

    /** Le journal des changements emporté dans l'app, dans la langue de l'écran. */
    private fun journal(): List<VersionDuJournal> = try {
        val texte = assets.open("CHANGELOG.md").bufferedReader().use { it.readText() }
        lireLeJournal(texte, francais = resources.configuration.locales[0].language == "fr")
    } catch (e: IOException) {
        emptyList()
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

package io.github.auborddulit.mardimcfly

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.res.stringResource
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
import io.github.auborddulit.mardimcfly.ecran.EcranChercher
import io.github.auborddulit.mardimcfly.ecran.EcranDetail
import io.github.auborddulit.mardimcfly.ecran.EcranFormulaire
import io.github.auborddulit.mardimcfly.ecran.EcranPremierLancement
import io.github.auborddulit.mardimcfly.ecran.EcranQuoiDeNeuf
import io.github.auborddulit.mardimcfly.ecran.EcranReglages
import io.github.auborddulit.mardimcfly.ecran.Onglet
import io.github.auborddulit.mardimcfly.rappels.Rappels
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.IOException
import java.time.LocalDate
import java.time.LocalDateTime

/** Les écrans ouverts depuis la roue dentée, par-dessus l'accueil. */
private enum class Ecran { REGLAGES, AGENDAS_AFFICHES, A_PROPOS, QUOI_DE_NEUF }

class MainActivity : ComponentActivity() {
    private val modele: ModeleAccueil by viewModels()
    private val detail: ModeleDetail by viewModels()
    private val choix: ModeleReglages by viewModels()
    private val formulaire: ModeleFormulaire by viewModels()
    private val rappels: ModeleRappels by viewModels()
    private val recherche: ModeleChercher by viewModels()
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

    /** Change à chaque notification touchée : les écrans ouverts par-dessus l'accueil se ferment pour montrer l'événement. */
    private var ouvertures by mutableIntStateOf(0)

    // La question d'Android « Autoriser Mardi McFly à t'envoyer des notifications ? ».
    private val demandeNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { accorde ->
        val expliquer = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
        if (rappels.reponse(accorde, expliquer) == SuiteDeLaDemande.OUVRIR_LES_REGLAGES) ouvrirLesReglagesDesNotifications()
    }

    // Android 10 à 12 : l'écran est écrit dans la langue choisie dans les réglages de l'app.
    override fun attachBaseContext(base: Context) = super.attachBaseContext(Langues.contexte(base))

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        reglages = Reglages(this)
        premierLancement = !reglages.premierLancementVu
        // Pas après une rotation : l'événement a pu être refermé depuis.
        if (savedInstanceState == null) ouvrirDepuisLaNotification(intent)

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
                LaunchedEffect(ouvertures) { if (ouvertures > 0) pile = emptyList() }
                // Les agendas ont changé, ou l'accès vient d'être accordé : un rappel à venir a pu apparaître.
                LaunchedEffect(modele.etat) { if (modele.etat is EtatAccueil.Pret) rappels.actualiser() }
                // Un réglage a changé ce que l'accueil affiche (couleurs, premier jour, agenda caché) : il relit.
                LaunchedEffect(choix.changements) { if (choix.changements > 0) modele.recharger() }
                // L'accueil retrouve sa vue, son jour choisi et sa place dans la liste au retour d'un événement.
                val accueil = rememberSaveableStateHolder()
                // La recherche garde aussi sa place, tant qu'elle n'est pas fermée.
                val fermerLaRecherche: () -> Unit = {
                    recherche.fermer()
                    accueil.removeState("chercher")
                }
                // Ce que l'app vient d'écrire dans un agenda, ou n'a pas pu écrire : un bandeau le dit sur l'écran affiché.
                var jourDemande by remember { mutableStateOf<LocalDate?>(null) }
                val annonce = formulaire.annonce
                LaunchedEffect(annonce) {
                    when (annonce) {
                        is Annonce.Enregistre -> {
                            modele.recharger()
                            recherche.recharger()
                            rappels.actualiser()
                            // Un événement modifié se rouvre à ses nouvelles heures ; un nouveau se montre à son jour.
                            if (annonce.cree) {
                                detail.fermer()
                                // Dupliqué depuis un résultat : l'accueil montre le jour du nouvel événement.
                                fermerLaRecherche()
                                jourDemande = annonce.jour
                            } else {
                                detail.ouvrir(annonce.occurrence)
                            }
                        }
                        Annonce.Supprime -> {
                            detail.fermer()
                            modele.recharger()
                            recherche.recharger()
                        }
                        Annonce.PasEnregistre, Annonce.PasSupprime, Annonce.AucunAgendaOuEcrire, null -> Unit
                    }
                }
                val bandeau = when (annonce) {
                    is Annonce.Enregistre -> stringResource(R.string.evenement_enregistre)
                    Annonce.Supprime -> stringResource(R.string.evenement_supprime)
                    Annonce.PasEnregistre -> stringResource(R.string.evenement_pas_enregistre)
                    Annonce.PasSupprime -> stringResource(R.string.evenement_pas_supprime)
                    Annonce.AucunAgendaOuEcrire -> stringResource(R.string.aucun_agenda_ou_ecrire)
                    null -> null
                }
                // Chaque annonce est dite par l'écran qui reste affiché après elle : le détail pour un événement
                // modifié, l'accueil pour un événement créé ou supprimé (le détail se referme alors).
                val bandeauDuDetail = bandeau.takeIf {
                    annonce == Annonce.PasSupprime || annonce == Annonce.AucunAgendaOuEcrire || (annonce is Annonce.Enregistre && !annonce.cree)
                }
                val bandeauDeLAccueil = bandeau.takeIf {
                    annonce == Annonce.Supprime || annonce == Annonce.AucunAgendaOuEcrire || (annonce is Annonce.Enregistre && annonce.cree)
                }
                val ouvertDansLeFormulaire = formulaire.ouvert
                // L'événement ouvert n'a pas pu être lu : l'écran s'est refermé, l'accueil relit et dit pourquoi.
                LaunchedEffect(detail.echec) {
                    if (detail.echec) {
                        modele.recharger()
                        recherche.recharger()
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
                } else if (ouvertDansLeFormulaire != null) {
                    EcranFormulaire(
                        formulaire = ouvertDansLeFormulaire,
                        instant = instant,
                        couleursDesAgendas = choix.couleursDesAgendas,
                        debutDeSemaine = choix.premierJour,
                        onChange = formulaire::changer,
                        onEnregistrer = { pour -> formulaire.enregistrer(portee = pour) },
                        onQuitter = formulaire::fermer,
                        // Seul un échec s'annonce ici : une réussite referme le formulaire.
                        annonce = bandeau.takeIf { annonce == Annonce.PasEnregistre },
                        onAnnonceVue = formulaire::annonceVue,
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
                            notifications = rappels.autorises,
                            onNotifications = { if (rappels.peutDemander) demanderLesNotifications() else ouvrirLesReglagesDesNotifications() },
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
                        onModifier = { (detail.etat as? EtatDetail.Pret)?.let { formulaire.modifier(it.detail) } },
                        onPartager = ::partager,
                        onDupliquer = { (detail.etat as? EtatDetail.Pret)?.let { formulaire.dupliquer(it.detail) } },
                        onSupprimer = { lesquels -> (detail.etat as? EtatDetail.Pret)?.let { formulaire.supprimer(it.detail, lesquels) } },
                        annonce = bandeauDuDetail,
                        onAnnonceVue = formulaire::annonceVue,
                    )
                } else if (recherche.ouvert) {
                    BackHandler { fermerLaRecherche() }
                    accueil.SaveableStateProvider("chercher") {
                        EcranChercher(
                            saisie = recherche.saisie,
                            etat = recherche.etat,
                            aujourdHui = instant.toLocalDate(),
                            onSaisie = recherche::changer,
                            onEvenement = { detail.ouvrir(it.occurrence) },
                            onOuvrirLesReglages = ::ouvrirLesReglagesDuTelephone,
                            onRecharger = { recherche.recharger() },
                            onRetour = fermerLaRecherche,
                            annonce = bandeauDeLAccueil,
                            onAnnonceVue = formulaire::annonceVue,
                        )
                    }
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
                        onAjouter = { jour, heure -> formulaire.nouveau(jour, heure, instant) },
                        annonce = bandeauDeLAccueil,
                        onAnnonceVue = formulaire::annonceVue,
                        jourDemande = jourDemande,
                        onJourDemandeVu = { jourDemande = null },
                        demanderLesNotifications = rappels.carte,
                        onAutoriserLesNotifications = ::demanderLesNotifications,
                        onChercher = recherche::ouvrir,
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
            recherche.recharger()
            choix.lireLesAgendas()
            rappels.actualiser()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        ouvrirDepuisLaNotification(intent)
    }

    /**
     * Une notification de rappel a été touchée : ouvrir son événement. Si un formulaire est en cours,
     * il reste devant avec sa saisie ; l'événement apparaît quand il se ferme.
     */
    private fun ouvrirDepuisLaNotification(intention: Intent?) {
        val evenement = Rappels.evenementAOuvrir(intention) ?: return
        rappels.vu(evenement.idEvenement, evenement.debut)
        detail.ouvrir(evenement)
        ouvertures++
    }

    private fun demanderLesNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) demandeNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        else ouvrirLesReglagesDesNotifications()
    }

    /** La page « Notifications » de Mardi McFly dans les réglages du téléphone : autoriser, couper, choisir le son. */
    private fun ouvrirLesReglagesDesNotifications() {
        try {
            startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
        } catch (e: ActivityNotFoundException) {
            ouvrirLesReglagesDuTelephone()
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

    /**
     * Passe le [texte] d'un événement à l'app que l'utilisateur choisit (messagerie, notes…).
     * C'est cette autre app qui l'envoie : Mardi McFly n'envoie rien lui-même. Rend faux s'il n'y a aucune app.
     */
    private fun partager(texte: String): Boolean = try {
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, texte), null))
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: SecurityException) {
        false
    }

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

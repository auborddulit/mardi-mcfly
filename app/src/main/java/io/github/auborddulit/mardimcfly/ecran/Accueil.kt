package io.github.auborddulit.mardimcfly.ecran

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.auborddulit.kit.BoutonFlottant
import io.github.auborddulit.kit.BoutonRond
import io.github.auborddulit.kit.CarteEtat
import io.github.auborddulit.kit.EnTeteAccueil
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.KitIcones
import io.github.auborddulit.mardimcfly.EtatAccueil
import io.github.auborddulit.mardimcfly.R
import io.github.auborddulit.mardimcfly.calcul.LigneAgenda
import io.github.auborddulit.mardimcfly.calcul.Mois
import io.github.auborddulit.mardimcfly.calcul.Semaine
import io.github.auborddulit.mardimcfly.calcul.premierJourDeLaSemaine
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import io.github.auborddulit.kit.base.R as KitR

/**
 * L'accueil : l'en-tête de la vue en haut, la barre d'onglets en bas ; entre les deux, la vue
 * Agenda, Semaine ou Mois, ou l'un des états sans événement (maquettes 11, 12, 13, 22).
 *
 * La loupe ouvre la recherche ([onChercher]). Un appui sur un événement l'ouvre ([onEvenement]).
 * « + Ajouter », le bouton « Ajouter un événement » d'un jour vide et l'appui long sur la
 * mini-grille ouvrent le formulaire ([onAjouter]) : le jour, et l'heure touchée s'il y en a une.
 *
 * [annonce] : ce que l'app vient de faire (« Événement enregistré. »), dit par un bandeau.
 * [jourDemande] : le jour à sélectionner, celui de l'événement qui vient d'être créé.
 *
 * [semaines] et [onVoirSemaine] servent la vue Semaine, [mois] et [onVoirMois] la vue Mois ;
 * [prochain] et [onJourVide] servent les deux. L'accueil s'ouvre sur [ongletDeDepart] et prévient
 * par [onOngletChoisi] quand la vue change : l'app se rouvre sur la dernière vue utilisée.
 *
 * [demanderLesNotifications] : la carte « Autorise les notifications pour recevoir tes rappels » en
 * haut des trois vues (maquettes 16, 53 et 54). Elle ne bloque rien.
 */
@Composable
fun EcranAccueil(
    etat: EtatAccueil,
    instant: LocalDateTime,
    semaines: Map<LocalDate, Semaine>,
    mois: Map<YearMonth, Mois>,
    prochain: Pair<LocalDate, LigneAgenda?>?,
    onVoirSemaine: (LocalDate) -> Unit,
    onVoirMois: (YearMonth) -> Unit,
    onJourVide: (LocalDate?) -> Unit,
    onOngletChoisi: (Onglet) -> Unit,
    onEvenement: (LigneAgenda) -> Unit,
    onReglages: () -> Unit,
    onOuvrirLesReglages: () -> Unit,
    onRecharger: () -> Unit,
    onVoirPlusTot: () -> Unit,
    onVoirPlusTard: () -> Unit,
    ongletDeDepart: Onglet = Onglet.AGENDA,
    jourDeDepart: LocalDate = instant.toLocalDate(),
    debutDeSemaine: DayOfWeek = DayOfWeek.MONDAY,
    onAjouter: (LocalDate, LocalTime?) -> Unit = { _, _ -> },
    annonce: String? = null,
    onAnnonceVue: () -> Unit = {},
    jourDemande: LocalDate? = null,
    onJourDemandeVu: () -> Unit = {},
    demanderLesNotifications: Boolean = false,
    onAutoriserLesNotifications: () -> Unit = {},
    onChercher: () -> Unit = {},
) {
    val c = Kit.couleurs
    val bandeaux = remember { SnackbarHostState() }
    val portee = rememberCoroutineScope()
    var onglet by rememberSaveable { mutableStateOf(ongletDeDepart) }
    val changerDOnglet: (Onglet) -> Unit = {
        onglet = it
        onOngletChoisi(it)
    }
    // Toucher l'onglet où l'on est déjà ramène à aujourd'hui.
    var remonter by remember { mutableIntStateOf(0) }
    val listeVisible = etat is EtatAccueil.Pret && etat.aVenir

    // Vues Semaine et Mois : le jour choisi, gardé d'un onglet à l'autre. La semaine commence le
    // lundi ou le dimanche, selon le réglage « Premier jour de la semaine » ([debutDeSemaine]).
    val aujourdHui = instant.toLocalDate()
    var jourChoisiEnJours by rememberSaveable { mutableLongStateOf(jourDeDepart.toEpochDay()) }
    val jourChoisi = LocalDate.ofEpochDay(jourChoisiEnJours)
    LaunchedEffect(jourDemande) {
        if (jourDemande != null) {
            jourChoisiEnJours = jourDemande.toEpochDay()
            onJourDemandeVu()
        }
    }
    LaunchedEffect(annonce) {
        if (annonce != null) {
            onAnnonceVue()
            // Le bandeau vit plus longtemps que cet effet, qui s'arrête dès que l'annonce est notée comme vue.
            portee.launch {
                bandeaux.currentSnackbarData?.dismiss()
                bandeaux.showSnackbar(annonce)
            }
        }
    }
    val lignesDuJourChoisi = when (onglet) {
        Onglet.SEMAINE -> semaines[premierJourDeLaSemaine(jourChoisi, debutDeSemaine)]?.jour(jourChoisi)?.lignes
        Onglet.MOIS -> mois[YearMonth.from(jourChoisi)]?.jour(jourChoisi)?.lignes
        Onglet.AGENDA -> null
    }
    val jourChoisiVide = etat is EtatAccueil.Pret && lignesDuJourChoisi?.isEmpty() == true
    LaunchedEffect(jourChoisi, jourChoisiVide) { onJourVide(if (jourChoisiVide) jourChoisi else null) }

    Scaffold(
        containerColor = c.fond,
        contentColor = c.texte,
        topBar = {
            val marges = Modifier.windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
            )
            if (onglet != Onglet.AGENDA) {
                EnTetePeriode(
                    jourChoisi = jourChoisi,
                    debutDeSemaine = debutDeSemaine,
                    avecNumero = onglet == Onglet.SEMAINE,
                    onAujourdHui = { jourChoisiEnJours = aujourdHui.toEpochDay() },
                    onChercher = onChercher,
                    modifier = marges,
                )
            } else {
                EnTeteAccueil(
                    icone = rememberVectorPainter(Icones.jour(instant.dayOfMonth)),
                    debutNom = stringResource(R.string.nom_debut),
                    finNom = stringResource(R.string.nom_fin),
                    onReglages = onReglages,
                    modifier = marges,
                    actions = {
                        BoutonRond(KitIcones.Chercher, stringResource(R.string.chercher), onChercher)
                        Spacer(Modifier.width(10.dp))
                    },
                )
            }
        },
        bottomBar = {
            BarreOnglets(
                choisi = onglet,
                onOnglet = {
                    when {
                        it != onglet -> changerDOnglet(it)
                        it == Onglet.AGENDA -> remonter++
                        else -> jourChoisiEnJours = aujourdHui.toEpochDay()
                    }
                },
            )
        },
        floatingActionButton = {
            // Pas de « + Ajouter » sans accès ni sans agenda : il n'y aurait nulle part où écrire.
            if (etat is EtatAccueil.Pret) {
                // Depuis Agenda, le nouvel événement est pour aujourd'hui ; depuis Semaine ou Mois, pour le jour choisi.
                val ajouter = stringResource(R.string.ajouter)
                BoutonFlottant(
                    ajouter, onClick = { onAjouter(if (onglet == Onglet.AGENDA) aujourdHui else jourChoisi, null) },
                    // Le bouton flottant d'Android cache son texte au lecteur d'écran : on le lui redonne.
                    modifier = Modifier.semantics { contentDescription = ajouter },
                )
            }
        },
        snackbarHost = { SnackbarHost(bandeaux) { Bandeau(it.visuals.message) } },
    ) { marges ->
        val carteNotifications: @Composable () -> Unit = {
            if (demanderLesNotifications) {
                CarteDEtat(
                    R.string.demande_notifications_titre, R.string.demande_notifications_texte,
                    stringResource(R.string.demande_notifications_action), onAutoriserLesNotifications,
                )
                Spacer(Modifier.height(16.dp))
            }
        }
        Box(Modifier.fillMaxSize().padding(marges)) {
            when (etat) {
                EtatAccueil.Chargement -> Unit
                EtatAccueil.AccesRefuse -> CarteDEtat(
                    R.string.acces_refuse_titre, R.string.acces_refuse_texte,
                    stringResource(R.string.acces_refuse_action), onOuvrirLesReglages,
                )
                EtatAccueil.AucunAgenda -> CarteDEtat(
                    R.string.aucun_agenda_titre, R.string.aucun_agenda_texte,
                    stringResource(R.string.aucun_agenda_action), onRecharger,
                )
                EtatAccueil.LectureRatee -> CarteDEtat(
                    R.string.lecture_impossible_titre, R.string.lecture_impossible_texte,
                    stringResource(KitR.string.kit_reessayer), onRecharger,
                )
                is EtatAccueil.Pret -> if (onglet == Onglet.MOIS) {
                    VueMois(
                        jourChoisi = jourChoisi,
                        aujourdHui = aujourdHui,
                        debutDeSemaine = debutDeSemaine,
                        mois = mois,
                        agendas = etat.agendas,
                        prochain = prochain?.takeIf { it.first == jourChoisi }?.second,
                        onJour = { jourChoisiEnJours = it.toEpochDay() },
                        onVoirMois = onVoirMois,
                        onOuvrirSemaine = { changerDOnglet(Onglet.SEMAINE) },
                        enHaut = carteNotifications,
                        onEvenement = onEvenement,
                        onAjouter = { onAjouter(jourChoisi, null) },
                    )
                } else if (onglet == Onglet.SEMAINE) {
                    VueSemaine(
                        jourChoisi = jourChoisi,
                        aujourdHui = aujourdHui,
                        debutDeSemaine = debutDeSemaine,
                        semaines = semaines,
                        agendas = etat.agendas,
                        prochain = prochain?.takeIf { it.first == jourChoisi }?.second,
                        onJour = { jourChoisiEnJours = it.toEpochDay() },
                        onVoirSemaine = onVoirSemaine,
                        onEvenement = onEvenement,
                        onAjouter = { onAjouter(jourChoisi, null) },
                        onAppuiLong = { jour, heure -> onAjouter(jour, heure) },
                        enHaut = carteNotifications,
                    )
                } else if (listeVisible) Column {
                    // La liste s'ouvre sur aujourd'hui, loin de son premier jour : la carte reste au-dessus d'elle.
                    carteNotifications()
                    // À l'ouverture, aujourd'hui est en haut ; les jours passés sont au-dessus.
                    val etatListe = rememberSaveable(saver = LazyListState.Saver) {
                        LazyListState(etat.jours.indexOfFirst { it.jour >= etat.aujourdHui }.coerceAtLeast(0))
                    }
                    VueAgenda(
                        jours = etat.jours,
                        aujourdHui = etat.aujourdHui,
                        maintenant = instant.toLocalTime(),
                        agendas = etat.agendas,
                        etatListe = etatListe,
                        remonter = remonter,
                        onEvenement = onEvenement,
                        onVoirPlusTot = onVoirPlusTot,
                        onVoirPlusTard = onVoirPlusTard,
                    )
                } else Column {
                    carteNotifications()
                    RienDePrevu()
                }
            }
        }
    }
}

/** Une carte d'état du kit, en haut de l'accueil : ce qui se passe, ce que ça change, une action. */
@Composable
internal fun CarteDEtat(titre: Int, texte: Int, action: String, onAction: () -> Unit) {
    CarteEtat(
        stringResource(titre),
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 2.dp),
        sousTitre = stringResource(texte),
        action = action,
        onAction = onAction,
    )
}

/** Agenda vide (maquette 12) : « Rien de prévu. » et une phrase qui dit comment commencer. */
@Composable
private fun RienDePrevu() {
    val c = Kit.couleurs
    Column(
        Modifier.fillMaxSize().padding(horizontal = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(3f))
        Text(
            stringResource(R.string.rien_de_prevu), fontSize = 20.sp, lineHeight = 26.sp,
            fontWeight = FontWeight.Medium, color = c.texte, textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.rien_de_prevu_texte), fontSize = 15.sp, lineHeight = 22.sp,
            color = c.texteSecondaire, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.weight(4f))
    }
}

/**
 * Le bandeau du bas (maquette 21) : il dit ce qui vient de se passer et s'efface seul.
 * Jamais de petit message qui disparaît tout seul façon « toast » : c'est ce bandeau qui sert.
 */
@Composable
internal fun Bandeau(message: String) {
    val c = Kit.couleurs
    Snackbar(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        shape = RoundedCornerShape(12.dp),
        containerColor = c.texte,
        contentColor = c.fond,
    ) {
        Text(message, fontSize = 14.sp, lineHeight = 20.sp)
    }
}

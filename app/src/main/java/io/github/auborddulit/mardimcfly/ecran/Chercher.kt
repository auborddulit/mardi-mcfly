package io.github.auborddulit.mardimcfly.ecran

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.KitIcones
import io.github.auborddulit.mardimcfly.AgendaAffiche
import io.github.auborddulit.mardimcfly.EtatRecherche
import io.github.auborddulit.mardimcfly.R
import io.github.auborddulit.mardimcfly.calcul.Horaire
import io.github.auborddulit.mardimcfly.calcul.JourAgenda
import io.github.auborddulit.mardimcfly.calcul.LigneAgenda
import io.github.auborddulit.mardimcfly.calcul.Trouves
import kotlinx.coroutines.launch
import java.time.LocalDate
import io.github.auborddulit.kit.base.R as KitR

/**
 * Chercher un événement (maquettes 08, 17, 57, 58 et 59) : un champ, le nombre d'événements
 * trouvés, puis « À venir » et « Passés », rangés par jour. Le clavier s'ouvre avec l'écran.
 *
 * [annonce] : ce que l'app vient de faire (« Événement supprimé. »), dit par un bandeau.
 */
@Composable
fun EcranChercher(
    saisie: String,
    etat: EtatRecherche,
    aujourdHui: LocalDate,
    onSaisie: (String) -> Unit,
    onEvenement: (LigneAgenda) -> Unit,
    onOuvrirLesReglages: () -> Unit,
    onRecharger: () -> Unit,
    onRetour: () -> Unit,
    annonce: String? = null,
    onAnnonceVue: () -> Unit = {},
) {
    val c = Kit.couleurs
    val champ = remember { FocusRequester() }
    val clavier = LocalFocusManager.current
    val liste = rememberLazyListState()
    val bandeaux = remember { SnackbarHostState() }
    val portee = rememberCoroutineScope()
    // Au retour d'un événement, le clavier ne se rouvre pas : il cacherait la liste.
    var clavierOuvert by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!clavierOuvert) champ.requestFocus()
        clavierOuvert = true
    }
    LaunchedEffect(annonce) {
        if (annonce != null) {
            onAnnonceVue()
            portee.launch {
                bandeaux.currentSnackbarData?.dismiss()
                bandeaux.showSnackbar(annonce)
            }
        }
    }
    // Faire défiler la liste du doigt range le clavier.
    val auDoigt by liste.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(auDoigt) { if (auDoigt) clavier.clearFocus() }

    Scaffold(
        containerColor = c.fond,
        contentColor = c.texte,
        // La place du clavier est comptée : rien ne se cache dessous.
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Column {
                EnTeteDEcran(stringResource(R.string.chercher), onRetour)
                Box(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
                    ChampDeRecherche(
                        saisie,
                        onSaisie = {
                            onSaisie(it)
                            portee.launch { liste.scrollToItem(0) }
                        },
                        onEffacer = {
                            onSaisie("")
                            champ.requestFocus()
                        },
                        onValider = { clavier.clearFocus() },
                        modifier = Modifier.focusRequester(champ),
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(bandeaux) { Bandeau(it.visuals.message) } },
    ) { marges ->
        Box(Modifier.fillMaxSize().padding(marges)) {
            when (etat) {
                EtatRecherche.EnCours -> Unit
                EtatRecherche.Vide -> AuMilieu(R.string.chercher_vide_titre, R.string.chercher_vide_texte)
                EtatRecherche.AccesRefuse -> Column(Modifier.padding(top = 14.dp)) {
                    CarteDEtat(
                        R.string.acces_refuse_titre, R.string.acces_refuse_texte,
                        stringResource(R.string.acces_refuse_action), onOuvrirLesReglages,
                    )
                }
                EtatRecherche.LectureRatee -> Column(Modifier.padding(top = 14.dp)) {
                    CarteDEtat(
                        R.string.lecture_impossible_titre, R.string.lecture_impossible_texte,
                        stringResource(KitR.string.kit_reessayer), onRecharger,
                    )
                }
                is EtatRecherche.Pret -> if (etat.trouves.nombre == 0) {
                    AuMilieu(R.string.chercher_rien_titre, R.string.chercher_rien_texte)
                } else {
                    val ecriture = rememberEcriture()
                    LazyColumn(Modifier.fillMaxSize(), state = liste, contentPadding = PaddingValues(bottom = 24.dp)) {
                        item(key = "nombre") {
                            Text(
                                pluralStringResource(R.plurals.chercher_trouves, etat.trouves.nombre, etat.trouves.nombre),
                                fontSize = 13.sp, lineHeight = 18.sp, color = c.texteSecondaire,
                                modifier = Modifier.padding(start = 26.dp, end = 24.dp, top = 8.dp)
                                    .semantics { liveRegion = LiveRegionMode.Polite },
                            )
                        }
                        partie("a-venir", R.string.chercher_a_venir, 14, etat.trouves.aVenir, etat.trouves, aujourdHui, etat.agendas, ecriture, onEvenement)
                        partie("passes", R.string.chercher_passes, 20, etat.trouves.passes, etat.trouves, aujourdHui, etat.agendas, ecriture, onEvenement)
                    }
                }
            }
        }
    }
}

/** « À venir » ou « Passés », puis ses jours. Rien si la partie est vide. */
private fun LazyListScope.partie(
    cle: String,
    titre: Int,
    audessus: Int,
    jours: List<JourAgenda>,
    trouves: Trouves,
    aujourdHui: LocalDate,
    agendas: Map<Long, AgendaAffiche>,
    ecriture: Ecriture,
    onEvenement: (LigneAgenda) -> Unit,
) {
    if (jours.isEmpty()) return
    item(key = cle) {
        Text(
            stringResource(titre), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium,
            color = Kit.couleurs.texteSecondaire,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = audessus.dp, bottom = 5.dp).semantics { heading() },
        )
    }
    items(jours, key = { "$cle ${it.jour}" }) { jour ->
        Column {
            // L'année n'est écrite que si ce n'est pas celle en cours.
            val format = if (jour.jour.year == aujourdHui.year) ecriture.jourEtMois else ecriture.jourMoisEtAnnee
            Text(
                ecriture.enTete(jour.jour.format(format)), fontSize = 15.sp, lineHeight = 20.sp,
                fontWeight = FontWeight.Medium, color = Kit.couleurs.texte,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 1.dp).semantics { heading() },
            )
            jour.lignes.forEach { ligne ->
                LigneEvenement(
                    ligne, agendas[ligne.occurrence.idAgenda], passe = false, ecriture, onEvenement,
                    retrait = 10.dp, hauteur = 58.dp, marge = 5.dp,
                    detailImpose = detailTrouve(ligne, ligne.occurrence.idEvenement in trouves.repetes),
                )
            }
        }
    }
}

/** Sous le titre : « Jour 1 sur 3 · Lyon », « 30 min · se répète ». */
@Composable
private fun detailTrouve(ligne: LigneAgenda, repete: Boolean): String? = listOfNotNull(
    if (ligne.total > 1) stringResource(R.string.jour_sur, ligne.rang, ligne.total) else null,
    ligne.occurrence.lieu.ifBlank { null }
        ?: if (ligne.horaire == Horaire.HEURES && ligne.minutes > 0) ecrireDuree(ligne.minutes) else null,
    if (repete) stringResource(R.string.chercher_se_repete) else null,
).joinToString(" · ").ifEmpty { null }

/** Le champ : une loupe, ce qui est écrit, et une croix pour l'effacer. */
@Composable
private fun ChampDeRecherche(
    saisie: String,
    onSaisie: (String) -> Unit,
    onEffacer: () -> Unit,
    onValider: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Kit.couleurs
    val dit = stringResource(R.string.chercher_champ)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).heightIn(min = 56.dp)
            .clip(RoundedCornerShape(16.dp)).background(c.carte),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(KitIcones.Chercher, contentDescription = null, tint = c.texteSecondaire, modifier = Modifier.padding(start = 16.dp).size(22.dp))
        BasicTextField(
            value = saisie, onValueChange = onSaisie, singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.texte),
            cursorBrush = SolidColor(c.accent),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onValider() }),
            modifier = modifier.weight(1f).semantics { contentDescription = dit },
            decorationBox = { champ ->
                Box(Modifier.heightIn(min = 56.dp).padding(start = 12.dp), contentAlignment = Alignment.CenterStart) {
                    if (saisie.isEmpty()) Text(dit, style = MaterialTheme.typography.bodyLarge, color = c.texteSecondaire, maxLines = 1)
                    champ()
                }
            },
        )
        if (saisie.isEmpty()) Spacer(Modifier.width(16.dp))
        else IconButton(onClick = onEffacer, modifier = Modifier.padding(end = 4.dp).size(48.dp)) {
            Icon(Icones.Croix, contentDescription = stringResource(R.string.chercher_effacer), tint = c.texteSecondaire, modifier = Modifier.size(22.dp))
        }
    }
}

/** Rien à montrer encore, ou rien trouvé : un titre et une phrase, au-dessus du clavier. */
@Composable
private fun AuMilieu(titre: Int, texte: Int) {
    val c = Kit.couleurs
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 48.dp, end = 48.dp, top = 95.dp, bottom = 24.dp)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(titre), fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Medium,
            color = c.texte, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(8.dp))
        Text(stringResource(texte), fontSize = 15.sp, lineHeight = 22.sp, color = c.texteSecondaire, textAlign = TextAlign.Center)
    }
}

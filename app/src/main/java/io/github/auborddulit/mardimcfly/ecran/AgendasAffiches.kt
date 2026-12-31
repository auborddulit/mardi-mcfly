package io.github.auborddulit.mardimcfly.ecran

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.auborddulit.kit.Accent
import io.github.auborddulit.kit.Aide
import io.github.auborddulit.kit.Carte
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.TitreSection
import io.github.auborddulit.mardimcfly.AgendaRegle
import io.github.auborddulit.mardimcfly.EtatAgendas
import io.github.auborddulit.mardimcfly.R
import kotlinx.coroutines.launch
import io.github.auborddulit.kit.base.R as KitR

/**
 * « Agendas affichés » (maquettes 09 et 18) : les agendas rangés par compte. Chaque ligne a la
 * couleur de l'agenda, son nom, le nom de sa couleur (et « lecture seule » s'il l'est), et un
 * interrupteur pour l'afficher ou le cacher. En mode « De l'app », toucher un agenda déplie les
 * six accents sur place. En mode « Des agendas », la couleur est celle de l'agenda et ne se
 * change pas ici.
 *
 * L'interrupteur écrit la case « affiché » du téléphone, commune à toutes les apps de calendrier.
 * [echecDEcriture] : le dernier changement n'a pas pu être écrit, un bandeau le dit.
 */
@Composable
fun EcranAgendasAffiches(
    agendas: EtatAgendas,
    couleursDesAgendas: Boolean,
    echecDEcriture: Boolean,
    onEchecVu: () -> Unit,
    onAfficher: (Long, Boolean) -> Unit,
    onAccent: (Long, Accent) -> Unit,
    onOuvrirLesReglages: () -> Unit,
    onRecharger: () -> Unit,
    onRetour: () -> Unit,
    deplieAuDepart: Long? = null,
) {
    val c = Kit.couleurs
    val bandeaux = remember { SnackbarHostState() }
    val pasEnregistre = stringResource(R.string.changement_pas_enregistre)
    val portee = rememberCoroutineScope()
    LaunchedEffect(echecDEcriture) {
        if (echecDEcriture) {
            onEchecVu()
            // Le bandeau vit plus longtemps que cet effet, qui s'arrête dès que l'échec est noté comme vu.
            portee.launch {
                bandeaux.currentSnackbarData?.dismiss()
                bandeaux.showSnackbar(pasEnregistre)
            }
        }
    }
    // L'agenda dont les six accents sont dépliés : un seul à la fois.
    var deplie by rememberSaveable { mutableStateOf(deplieAuDepart) }

    Scaffold(
        containerColor = c.fond,
        contentColor = c.texte,
        topBar = { EnTeteDEcran(stringResource(R.string.agendas_affiches), onRetour) },
        snackbarHost = { SnackbarHost(bandeaux) { Bandeau(it.visuals.message) } },
    ) { marges ->
        Column(
            Modifier.fillMaxSize().padding(marges)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .verticalScroll(rememberScrollState()),
        ) {
            when (agendas) {
                EtatAgendas.PasLus -> Unit
                EtatAgendas.AccesRefuse -> CarteDEtat(
                    R.string.acces_refuse_titre, R.string.acces_refuse_texte,
                    stringResource(R.string.acces_refuse_action), onOuvrirLesReglages,
                )
                EtatAgendas.LectureRatee -> CarteDEtat(
                    R.string.lecture_impossible_titre, R.string.lecture_impossible_texte,
                    stringResource(KitR.string.kit_reessayer), onRecharger,
                )
                is EtatAgendas.Lus -> if (agendas.total == 0) {
                    CarteDEtat(
                        R.string.aucun_agenda_titre, R.string.aucun_agenda_texte,
                        stringResource(R.string.aucun_agenda_action), onRecharger,
                    )
                } else {
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        agendas.comptes.forEachIndexed { rang, compte ->
                            TitreSection(
                                compte.compte.ifEmpty { stringResource(R.string.sur_le_telephone) },
                                if (rang == 0) Modifier.padding(top = 0.dp) else Modifier,
                            )
                            Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
                                compte.agendas.forEachIndexed { i, agenda ->
                                    if (i > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp), thickness = 1.dp, color = c.separateur)
                                    LigneDAgenda(
                                        agenda, couleursDesAgendas,
                                        deplie = deplie == agenda.id,
                                        onDeplier = { deplie = if (deplie == agenda.id) null else agenda.id },
                                        onAfficher = { onAfficher(agenda.id, it) },
                                        onAccent = { onAccent(agenda.id, it) },
                                    )
                                }
                            }
                        }
                        Aide(
                            stringResource(if (couleursDesAgendas) R.string.agendas_aide_agendas else R.string.agendas_aide_app),
                            Modifier.padding(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 24.dp),
                        )
                    }
                }
            }
        }
    }
}

/** Un agenda : sa couleur, son nom, le nom de sa couleur, et l'interrupteur qui l'affiche ou le cache. */
@Composable
private fun LigneDAgenda(
    agenda: AgendaRegle,
    couleursDesAgendas: Boolean,
    deplie: Boolean,
    onDeplier: () -> Unit,
    onAfficher: (Boolean) -> Unit,
    onAccent: (Accent) -> Unit,
) {
    val c = Kit.couleurs
    val couleur = if (couleursDesAgendas) couleurDOrigine(agenda.couleur) else Kit.teintes(agenda.accent).accent
    val nomDeLAccent = stringResource(agenda.accent.nom)
    // Sous le nom : « Gentiane », « Grenat · lecture seule » ; en mode « Des agendas », seulement « Lecture seule ».
    val sous: String? = when {
        couleursDesAgendas -> if (agenda.lectureSeule) stringResource(R.string.lecture_seule_seule) else null
        agenda.lectureSeule -> stringResource(R.string.accent_et_lecture_seule, nomDeLAccent)
        else -> nomDeLAccent
    }
    val ditAfficher = stringResource(R.string.dit_afficher, agenda.nom)
    val etatDeplie = stringResource(if (deplie) R.string.dit_replier else R.string.dit_deplier)

    Column {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
            // À gauche : la couleur et le nom. En mode « De l'app », les toucher déplie les six accents.
            val nomEtCouleur: @Composable (Modifier) -> Unit = { modifier ->
                Row(modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(16.dp).clip(CircleShape).background(couleur))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(agenda.nom, style = MaterialTheme.typography.bodyLarge, color = c.texte)
                        if (sous != null) Text(sous, style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire)
                    }
                }
            }
            if (couleursDesAgendas) {
                // Pas de couleur à changer : toute la ligne est l'interrupteur.
                Row(
                    Modifier.weight(1f).fillMaxHeight()
                        .toggleable(value = agenda.affiche, role = Role.Switch, onValueChange = onAfficher),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    nomEtCouleur(Modifier.weight(1f))
                    Interrupteur(agenda.affiche, Modifier.padding(start = 12.dp, end = 16.dp))
                }
            } else {
                nomEtCouleur(
                    Modifier.weight(1f).fillMaxHeight()
                        .clickable(role = Role.Button, onClickLabel = stringResource(R.string.dit_changer_la_couleur), onClick = onDeplier)
                        .semantics { stateDescription = etatDeplie },
                )
                Box(
                    Modifier.fillMaxHeight()
                        .toggleable(value = agenda.affiche, role = Role.Switch, onValueChange = onAfficher)
                        .semantics { contentDescription = ditAfficher }
                        .padding(start = 12.dp, end = 16.dp),
                    contentAlignment = Alignment.Center,
                ) { Interrupteur(agenda.affiche) }
            }
        }
        if (!couleursDesAgendas) {
            AnimatedVisibility(deplie) { SixAccents(agenda, onAccent) }
        }
    }
}

/** L'interrupteur du kit, tel que le dessine `LigneInterrupteur`. Il ne se touche pas seul : c'est sa ligne qui se touche. */
@Composable
internal fun Interrupteur(coche: Boolean, modifier: Modifier = Modifier) {
    val c = Kit.couleurs
    Switch(
        checked = coche, onCheckedChange = null, modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedTrackColor = c.accent, checkedThumbColor = c.surAccent,
            uncheckedTrackColor = c.fond, uncheckedThumbColor = c.texteAttenue, uncheckedBorderColor = c.texteAttenue,
        ),
    )
}

/** Les six accents du kit, dépliés sous un agenda : une pastille tous les 46 dp, alignée sur le nom, comme dans les réglages. */
@Composable
private fun SixAccents(agenda: AgendaRegle, onAccent: (Accent) -> Unit) {
    val c = Kit.couleurs
    val titre = stringResource(R.string.dit_couleur_de, agenda.nom)
    Row(
        Modifier.fillMaxWidth().padding(start = 41.dp, bottom = 6.dp).selectableGroup()
            .semantics { contentDescription = titre; heading() },
    ) {
        Accent.entries.filter { it != Accent.SYSTEME }.forEach { a ->
            val oui = a == agenda.accent
            val nom = stringResource(a.nom)
            Box(
                Modifier.size(width = 46.dp, height = 48.dp).clip(CircleShape)
                    .selectable(selected = oui, role = Role.RadioButton, onClick = { onAccent(a) })
                    .semantics { contentDescription = nom },
                contentAlignment = Alignment.Center,
            ) {
                if (oui) Box(Modifier.size(42.dp).border(2.dp, c.texte, CircleShape))
                Box(Modifier.size(32.dp).clip(CircleShape).background(Kit.teintes(a).accent))
            }
        }
    }
}

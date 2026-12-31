package io.github.auborddulit.mardimcfly.ecran

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.auborddulit.kit.BoiteConfirmation
import io.github.auborddulit.kit.Carte
import io.github.auborddulit.kit.CarteEtat
import io.github.auborddulit.kit.EnTeteSecondaire
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.KitIcones
import io.github.auborddulit.kit.Pastille
import io.github.auborddulit.kit.base.R as KitR
import io.github.auborddulit.mardimcfly.DetailEvenement
import io.github.auborddulit.mardimcfly.EtatDetail
import io.github.auborddulit.mardimcfly.R
import io.github.auborddulit.mardimcfly.calcul.Portee
import io.github.auborddulit.mardimcfly.calcul.decouperLeLieu
import io.github.auborddulit.mardimcfly.calcul.dureeEcrite
import io.github.auborddulit.mardimcfly.calcul.echeance
import io.github.auborddulit.mardimcfly.calcul.liens
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.launch

/**
 * L'écran « Événement » (maquettes 06, 26, 27, 28 et 29), en lecture seule : le titre avec la
 * barre de couleur de son agenda, la date et les heures, une pastille (« Aujourd'hui · dans
 * 20 min ») et la durée, puis une carte avec le lieu, l'agenda, la répétition, les rappels, les
 * invités et la note. Une ligne sans contenu n'est pas affichée.
 *
 * Le crayon ouvre le formulaire ([onModifier]) ; le menu ⋮ partage un texte ([onPartager]),
 * duplique ([onDupliquer]) ou supprime, après la question « Supprimer cet événement ? »
 * ([onSupprimer], maquette 44). Un agenda en lecture seule n'a ni crayon ni « Supprimer » ; un
 * événement organisé par quelqu'un d'autre n'a pas de crayon. Pour un événement répété, la
 * question propose « Seulement celui-ci », « Celui-ci et les suivants » ou « Tous » (maquette 49)
 * et rend le choix à [onSupprimer].
 *
 * [annonce] : ce que l'app vient de faire (« Événement enregistré. »), dit par un bandeau.
 *
 * [onOuvrirLeLieu] et [onOuvrirLeLien] passent la main à une autre app (cartes, navigateur) et
 * rendent faux s'il n'y en a aucune : l'app elle-même ne va jamais sur Internet.
 */
@Composable
fun EcranDetail(
    etat: EtatDetail,
    instant: LocalDateTime,
    onRetour: () -> Unit,
    onOuvrirLeLieu: (String) -> Boolean,
    onOuvrirLeLien: (String) -> Boolean,
    onModifier: () -> Unit = {},
    onPartager: (String) -> Boolean = { false },
    onDupliquer: () -> Unit = {},
    onSupprimer: (Portee?) -> Unit = {},
    annonce: String? = null,
    onAnnonceVue: () -> Unit = {},
    zone: ZoneId = ZoneId.systemDefault(),
) {
    val c = Kit.couleurs
    val textes = LocalResources.current
    val ecriture = rememberEcriture()
    var questionDeSuppression by rememberSaveable { mutableStateOf(false) }
    val bandeaux = remember { SnackbarHostState() }
    val portee = rememberCoroutineScope()
    val dire: (String) -> Unit = { message ->
        portee.launch {
            bandeaux.currentSnackbarData?.dismiss()
            bandeaux.showSnackbar(message)
        }
    }
    val aucuneAppDeCartes = stringResource(R.string.aucune_app_de_cartes)
    val aucuneAppPourCeLien = stringResource(R.string.aucune_app_pour_ce_lien)
    val aucuneAppPourPartager = stringResource(R.string.aucune_app_pour_partager)
    val detail = (etat as? EtatDetail.Pret)?.detail
    LaunchedEffect(annonce) {
        if (annonce != null) {
            onAnnonceVue()
            dire(annonce)
        }
    }

    Scaffold(
        containerColor = c.fond,
        contentColor = c.texte,
        topBar = {
            EnTeteSecondaire(
                stringResource(R.string.evenement), onRetour,
                // La maquette 06 laisse 8 au-dessus de l'en-tête du kit.
                modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .padding(top = 8.dp),
            ) {
                if (detail != null) {
                    // Un agenda en lecture seule reste en lecture seule : pas de crayon, pas de « Supprimer ».
                    // Pas de crayon non plus sur un événement organisé par quelqu'un d'autre.
                    if (detail.modifiable) {
                        IconButton(onClick = onModifier) {
                            Icon(KitIcones.Crayon, contentDescription = stringResource(R.string.modifier), tint = c.texte)
                        }
                    }
                    MenuDeLEvenement(
                        detail.lectureSeule,
                        onPartager = {
                            if (!onPartager(ecrirePartage(detail, zone, instant.toLocalDate(), ecriture, textes))) dire(aucuneAppPourPartager)
                        },
                        onDupliquer = onDupliquer,
                        onSupprimer = { questionDeSuppression = true },
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(bandeaux) { Bandeau(it.visuals.message) } },
    ) { marges ->
        Column(
            Modifier.fillMaxSize().padding(marges)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .verticalScroll(rememberScrollState()).padding(top = 4.dp, bottom = 24.dp),
        ) {
            when (etat) {
                EtatDetail.Ferme, EtatDetail.Chargement -> Unit
                EtatDetail.Introuvable -> CarteEtat(
                    stringResource(R.string.evenement_introuvable_titre),
                    modifier = Modifier.padding(horizontal = 16.dp),
                    sousTitre = stringResource(R.string.evenement_introuvable_texte),
                    action = stringResource(KitR.string.kit_retour),
                    onAction = onRetour,
                )
                is EtatDetail.Pret -> {
                    TitreEtDate(etat.detail, instant, zone)
                    Spacer(Modifier.height(16.dp))
                    CarteDuDetail(
                        etat.detail,
                        onLieu = { if (!onOuvrirLeLieu(it)) dire(aucuneAppDeCartes) },
                        onLien = { if (!onOuvrirLeLien(it)) dire(aucuneAppPourCeLien) },
                    )
                }
            }
        }
    }

    // Rien n'est supprimé sans une question : ce qui sera effacé, puis « Supprimer » en rouge (maquette 44).
    if (questionDeSuppression && detail != null) {
        val portees = detail.porteesDeSuppression
        if (portees.isEmpty()) {
            BoiteConfirmation(
                titre = stringResource(R.string.supprimer_titre), texte = ecrireCeQuiSeraSupprime(detail, textes),
                confirmer = stringResource(R.string.supprimer),
                onConfirmer = { questionDeSuppression = false; onSupprimer(null) },
                onAnnuler = { questionDeSuppression = false }, efface = true,
            )
        } else {
            // Un événement répété : lesquels, puis la conséquence du choix coché (maquette 49).
            BoiteDePortee(
                titre = stringResource(R.string.supprimer_titre),
                avant = ecrireQuIlSeRepete(detail, instant.toLocalDate(), ecriture, textes), portees = portees,
                consequence = { ecrireCeQuiSeraSupprimeDeLaSerie(detail, it, zone, ecriture, textes) },
                confirmer = stringResource(R.string.supprimer), rouge = true, onAnnuler = { questionDeSuppression = false },
            ) { questionDeSuppression = false; onSupprimer(it) }
        }
    }
}

/** Le menu ⋮ : « Partager », « Dupliquer », puis « Supprimer » en dernier et en rouge (maquette 28). */
@Composable
private fun MenuDeLEvenement(lectureSeule: Boolean, onPartager: () -> Unit, onDupliquer: () -> Unit, onSupprimer: () -> Unit) {
    val c = Kit.couleurs
    var ouvert by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { ouvert = true }) {
            Icon(KitIcones.PlusDOptions, contentDescription = stringResource(R.string.plus_d_options), tint = c.texte)
        }
        DropdownMenu(
            expanded = ouvert, onDismissRequest = { ouvert = false },
            modifier = Modifier.widthIn(min = 196.dp),
            shape = RoundedCornerShape(14.dp), containerColor = if (c.sombre) c.carte else c.fond,
        ) {
            @Composable
            fun Choix(texte: Int, onChoix: () -> Unit, couleur: Color = c.texte) = DropdownMenuItem(
                text = { Text(stringResource(texte), fontSize = 16.sp, fontWeight = FontWeight.Normal, color = couleur) },
                onClick = { ouvert = false; onChoix() },
                contentPadding = PaddingValues(horizontal = 20.dp),
            )
            Choix(R.string.partager, onPartager)
            Choix(R.string.dupliquer, onDupliquer)
            if (!lectureSeule) Choix(R.string.supprimer, onSupprimer, c.erreur)
        }
    }
}

/** Le titre avec la barre de couleur de l'agenda, la date et les heures, la pastille et la durée. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TitreEtDate(detail: DetailEvenement, instant: LocalDateTime, zone: ZoneId) {
    val c = Kit.couleurs
    val textes = LocalResources.current
    val ecriture = rememberEcriture()
    val o = detail.occurrence
    val ou = echeance(o, zone, instant)
    val duree = dureeEcrite(o, zone)
    val couleur = couleurDe(detail.agenda)
    // La barre de couleur : 6 de large, sur toute la hauteur, puis 14 avant le texte.
    Row(
        Modifier.fillMaxWidth().padding(start = 24.dp, end = 16.dp)
            .drawBehind { drawRoundRect(couleur, size = Size(6.dp.toPx(), size.height), cornerRadius = CornerRadius(3.dp.toPx())) }
            .padding(start = 20.dp),
    ) {
        Column(Modifier.weight(1f)) {
            // Un titre n'est jamais écrit dans la couleur de l'événement.
            Text(
                o.titre.ifBlank { stringResource(R.string.sans_titre) }, fontSize = 26.sp, lineHeight = 34.sp, letterSpacing = (-0.2).sp,
                color = if (o.titre.isBlank()) c.texteSecondaire else c.texte,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(3.dp))
            ecrireQuand(o, zone, instant.toLocalDate(), ecriture, textes).forEach { ligne ->
                Text(ligne, fontSize = 16.sp, lineHeight = 23.sp, color = c.texte)
            }
            Spacer(Modifier.height(5.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (ou.passee) PastilleGrise(ecrireEcheance(ou, textes)) else Pastille(ecrireEcheance(ou, textes))
                if (duree != null) {
                    Text(
                        ecrireDureeDuDetail(duree, textes), fontSize = 14.sp, lineHeight = 18.sp, color = c.texteSecondaire,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                }
            }
        }
    }
}

/** La pastille d'un événement fini : la forme de celle du kit, en gris. */
@Composable
private fun PastilleGrise(texte: String) {
    val c = Kit.couleurs
    Text(
        texte, style = MaterialTheme.typography.labelMedium, color = c.texteSecondaire,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(c.separateur).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/** La carte : le lieu, l'agenda, la répétition, les rappels, les invités, la note. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CarteDuDetail(detail: DetailEvenement, onLieu: (String) -> Unit, onLien: (String) -> Unit) {
    val c = Kit.couleurs
    val textes = LocalResources.current
    val ecriture = rememberEcriture()
    val lien = SpanStyle(color = c.accent, textDecoration = TextDecoration.Underline)
    val lignes = ArrayList<@Composable () -> Unit>()

    val lieu = detail.occurrence.lieu
    if (lieu.isNotBlank()) {
        val decoupe = decouperLeLieu(lieu)
        lignes += {
            LigneDuDetail(Icones.Lieu, R.string.dit_lieu) {
                if (decoupe.endroit.isNotEmpty()) {
                    // Toucher le lieu l'ouvre dans l'app de cartes du téléphone, s'il y en a une.
                    Principal(
                        decoupe.endroit,
                        Modifier.clickable(
                            role = Role.Button, onClickLabel = stringResource(R.string.dit_ouvrir_dans_les_cartes),
                            onClick = { onLieu(decoupe.endroit) },
                        ),
                    )
                }
                decoupe.liens.forEach { trouve ->
                    Text(
                        trouve.dans(lieu), fontSize = 15.sp, lineHeight = 22.sp, color = c.accent, textDecoration = TextDecoration.Underline,
                        modifier = Modifier.clickable(
                            role = Role.Button, onClickLabel = stringResource(R.string.dit_ouvrir_le_lien),
                            onClick = { onLien(trouve.adresse) },
                        ),
                    )
                }
            }
        }
    }

    lignes += {
        LigneDuDetail(Icones.Calendrier, R.string.dit_agenda) {
            // Le nom de l'agenda est toujours écrit : la couleur n'est jamais seule.
            // En mode « Des agendas », le nom de l'agenda s'écrit en gris.
            if (detail.agenda.couleur == null) {
                Pastille(detail.agenda.nom, Modifier.padding(top = 1.dp), accent = detail.agenda.accent)
            } else {
                Box(Modifier.padding(top = 1.dp)) { PastilleGrise(detail.agenda.nom) }
            }
            val sous = listOfNotNull(
                detail.compte.takeIf { it.isNotBlank() && it != detail.agenda.nom },
                if (detail.lectureSeule) stringResource(R.string.lecture_seule) else null,
            ).joinToString(" · ")
            if (sous.isNotEmpty()) Secondaire(sous, Modifier.padding(top = 4.dp))
        }
    }

    detail.repetition?.let { repetition ->
        lignes += { LigneDuDetail(Icones.Repetition, R.string.dit_repetition) { Principal(ecrireRepetition(repetition, ecriture, textes)) } }
    }

    if (detail.rappels.isNotEmpty()) {
        lignes += {
            LigneDuDetail(Icones.Cloche, R.string.dit_rappels) {
                FlowRow(
                    Modifier.padding(vertical = 1.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    detail.rappels.forEach { Pastille(ecrireRappelDe(it, detail.occurrence.journee, ecriture, textes)) }
                }
            }
        }
    }

    if (detail.invites.isNotEmpty()) {
        lignes += {
            LigneDuDetail(Icones.Invites, R.string.dit_invites) {
                Principal(pluralStringResource(R.plurals.invites, detail.invites.size, detail.invites.size))
                Secondaire(detail.invites.joinToString(", "), Modifier.padding(top = 2.dp))
            }
        }
    }

    if (detail.note.isNotBlank()) {
        val note = detail.note
        val texte = remember(note, lien) {
            buildAnnotatedString {
                var position = 0
                for (trouve in liens(note)) {
                    append(note, position, trouve.debut)
                    withLink(LinkAnnotation.Clickable(trouve.adresse, TextLinkStyles(lien)) { onLien(trouve.adresse) }) {
                        append(note, trouve.debut, trouve.fin)
                    }
                    position = trouve.fin
                }
                append(note, position, note.length)
            }
        }
        lignes += {
            LigneDuDetail(Icones.Note, R.string.dit_note) {
                Text(texte, fontSize = 16.sp, lineHeight = 22.sp, color = c.texte, modifier = Modifier.padding(top = 1.dp))
            }
        }
    }

    Carte(Modifier.padding(horizontal = 16.dp), interieur = PaddingValues(0.dp), espacement = 0.dp) {
        lignes.forEachIndexed { rang, ligne ->
            // Le trait entre deux lignes commence sous le texte, pas sous l'icône.
            if (rang > 0) HorizontalDivider(Modifier.padding(start = 54.dp, end = 16.dp), thickness = 1.dp, color = c.separateur)
            ligne()
        }
    }
}

/** Une ligne de la carte : une icône grise, nommée pour le lecteur d'écran, puis son contenu. */
@Composable
private fun LigneDuDetail(icone: ImageVector, nom: Int, contenu: @Composable ColumnScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 16.dp, top = 12.dp, bottom = 11.dp)) {
        Icon(icone, contentDescription = stringResource(nom), tint = Kit.couleurs.texteSecondaire, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f), content = contenu)
    }
}

@Composable
private fun Principal(texte: String, modifier: Modifier = Modifier) {
    Text(texte, fontSize = 16.sp, lineHeight = 22.sp, color = Kit.couleurs.texte, modifier = modifier.padding(top = 1.dp))
}

@Composable
private fun Secondaire(texte: String, modifier: Modifier = Modifier) {
    Text(texte, fontSize = 14.sp, lineHeight = 20.sp, color = Kit.couleurs.texteSecondaire, fontWeight = FontWeight.Normal, modifier = modifier)
}

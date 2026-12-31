package io.github.auborddulit.mardimcfly.ecran

import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.auborddulit.kit.BoiteConfirmation
import io.github.auborddulit.kit.BoutonPrincipal
import io.github.auborddulit.kit.BoutonTexte
import io.github.auborddulit.kit.ChampDeSaisie
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.KitIcones
import io.github.auborddulit.kit.Selecteur
import io.github.auborddulit.kit.base.R as KitR
import io.github.auborddulit.mardimcfly.AgendaRegle
import io.github.auborddulit.mardimcfly.CompteRegle
import io.github.auborddulit.mardimcfly.FormulaireOuvert
import io.github.auborddulit.mardimcfly.R
import io.github.auborddulit.mardimcfly.calcul.Personnalisation
import io.github.auborddulit.mardimcfly.calcul.Portee
import io.github.auborddulit.mardimcfly.calcul.Saisie
import io.github.auborddulit.mardimcfly.calcul.UniteDeRappel
import io.github.auborddulit.mardimcfly.calcul.avecDateDeDebut
import io.github.auborddulit.mardimcfly.calcul.avecDateDeFin
import io.github.auborddulit.mardimcfly.calcul.avecHeureDeDebut
import io.github.auborddulit.mardimcfly.calcul.avecHeureDeFin
import io.github.auborddulit.mardimcfly.calcul.avecRappels
import io.github.auborddulit.mardimcfly.calcul.casesDuMois
import io.github.auborddulit.mardimcfly.calcul.personnalisationDe
import io.github.auborddulit.mardimcfly.calcul.rappelSaisi
import io.github.auborddulit.mardimcfly.calcul.rappelsAProposer
import io.github.auborddulit.mardimcfly.calcul.unitesDeRappel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import kotlinx.coroutines.launch

/** Les boîtes que le formulaire ouvre par-dessus lui (maquettes 38 à 43). */
enum class BoiteDuFormulaire { DATE_DE_DEBUT, DATE_DE_FIN, HEURE_DE_DEBUT, HEURE_DE_FIN, AGENDA, RAPPELS, AUTRE_RAPPEL, QUITTER, REPETITION, ENREGISTRER_POUR }

/**
 * Le formulaire d'un événement (maquettes 07 et 35 à 43) : « Nouvel événement », ou « Modifier
 * l'événement » déjà rempli. Titre, « Toute la journée », début et fin, lieu, une carte avec
 * Agenda, Rappel et Répétition, la note, puis le bouton principal « Enregistrer ».
 *
 * Rien n'est écrit ici : [onChange] rend ce qui est saisi, [onEnregistrer] demande l'écriture.
 * Un retour en arrière après une saisie pose la question « Quitter sans enregistrer ? » avant
 * d'appeler [onQuitter]. La ligne « Répétition » ouvre la boîte de la maquette 45, puis l'écran
 * « Personnaliser » (maquettes 46 et 47) ; une répétition que l'app ne sait pas changer est
 * affichée sans flèche, et un appui dit pourquoi (maquette 50). Pour un événement répété,
 * « Enregistrer » demande d'abord pour lesquels (maquette 48) et le rend à [onEnregistrer].
 */
@Composable
fun EcranFormulaire(
    formulaire: FormulaireOuvert,
    instant: LocalDateTime,
    couleursDesAgendas: Boolean,
    debutDeSemaine: DayOfWeek,
    onChange: (Saisie) -> Unit,
    onEnregistrer: (Portee?) -> Unit,
    onQuitter: () -> Unit,
    annonce: String? = null,
    onAnnonceVue: () -> Unit = {},
    boiteAuDepart: BoiteDuFormulaire? = null,
    zone: ZoneId = ZoneId.systemDefault(),
) {
    val c = Kit.couleurs
    val textes = LocalResources.current
    val ecriture = rememberEcriture()
    val saisie = formulaire.saisie
    val aujourdHui = instant.toLocalDate()
    var boite by rememberSaveable { mutableStateOf(boiteAuDepart) }
    // Les rappels cochés dans la boîte « Rappels », gardés pendant qu'« Autre rappel » est ouverte.
    var rappelsCoches by rememberSaveable { mutableStateOf(saisie.rappelsChoisis) }

    val bandeaux = remember { SnackbarHostState() }
    val portee = rememberCoroutineScope()
    val dire: (String) -> Unit = { message ->
        portee.launch {
            bandeaux.currentSnackbarData?.dismiss()
            bandeaux.showSnackbar(message)
        }
    }
    LaunchedEffect(annonce) {
        if (annonce != null) {
            onAnnonceVue()
            dire(annonce)
        }
    }
    val agendaNeChangePas = stringResource(R.string.agenda_ne_change_pas)
    val repetitionFixe = stringResource(if (formulaire.passageAPart) R.string.repetition_d_un_passage else R.string.repetition_creee_ailleurs)
    val defilement = rememberScrollState()

    // L'écran « Personnaliser » prend la place du formulaire, qui garde tout ce qui est saisi.
    var personnalisation: Personnalisation? by rememberSaveable { mutableStateOf(null) }
    personnalisation?.let { depart ->
        EcranPersonnaliser(depart, saisie.debut.toLocalDate(), aujourdHui, debutDeSemaine, onRetour = { personnalisation = null }) {
            onChange(saisie.copy(repetition = it))
            personnalisation = null
        }
        return
    }

    val retour = { if (formulaire.change) boite = BoiteDuFormulaire.QUITTER else onQuitter() }
    BackHandler(enabled = !formulaire.enCours) { retour() }
    // Un événement répété qui a changé : la question « Enregistrer pour… » d'abord (maquette 48).
    val repetitionTropCourte = stringResource(R.string.repetition_finie_avant_debut)
    val enregistrer = {
        when {
            // Le début a été déplacé après la fin de la répétition : l'app le dit au lieu d'écrire une série vide.
            saisie.repetitionFinieAvantDebut -> dire(repetitionTropCourte)
            formulaire.origine != null && saisie != formulaire.depart -> boite = BoiteDuFormulaire.ENREGISTRER_POUR
            else -> onEnregistrer(null)
        }
    }

    Scaffold(
        containerColor = c.fond,
        contentColor = c.texte,
        topBar = {
            EnTeteDEcran(stringResource(if (formulaire.modification) R.string.modifier_l_evenement else R.string.nouvel_evenement)) { retour() }
        },
        bottomBar = {
            Box(
                Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                    .imePadding().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
            ) {
                BoutonPrincipal(stringResource(R.string.enregistrer), enregistrer, actif = !saisie.finAvantDebut && !formulaire.enCours)
            }
        },
        snackbarHost = { SnackbarHost(bandeaux) { Bandeau(it.visuals.message) } },
    ) { marges ->
        Column(
            Modifier.fillMaxSize().padding(marges)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .verticalScroll(defilement).padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ChampDeSaisie(
                saisie.titre, { onChange(saisie.copy(titre = it)) },
                titre = stringResource(R.string.champ_titre), exemple = stringResource(R.string.exemple_titre),
                clavier = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            )

            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
                    .toggleable(saisie.journee, role = Role.Switch) { onChange(saisie.copy(journee = it)) }.padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.toute_la_journee), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Interrupteur(saisie.journee)
            }

            val erreur = if (saisie.finAvantDebut) stringResource(R.string.fin_avant_debut) else null
            DateEtHeure(
                stringResource(R.string.champ_debut), ecrireDateDuChamp(saisie.debut.toLocalDate(), aujourdHui, ecriture.langue),
                saisie.debut.toLocalTime().takeIf { !saisie.journee }?.format(ecriture.heure), null,
                onDate = { boite = BoiteDuFormulaire.DATE_DE_DEBUT }, onHeure = { boite = BoiteDuFormulaire.HEURE_DE_DEBUT },
            )
            DateEtHeure(
                stringResource(R.string.champ_fin), ecrireDateDuChamp(saisie.fin.toLocalDate(), aujourdHui, ecriture.langue),
                saisie.fin.toLocalTime().takeIf { !saisie.journee }?.format(ecriture.heure), erreur,
                onDate = { boite = BoiteDuFormulaire.DATE_DE_FIN }, onHeure = { boite = BoiteDuFormulaire.HEURE_DE_FIN },
            )

            ChampDeSaisie(
                saisie.lieu, { onChange(saisie.copy(lieu = it)) },
                titre = stringResource(R.string.champ_lieu), exemple = stringResource(R.string.exemple_lieu),
                clavier = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            )

            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.carte)) {
                val agenda = formulaire.agendaFixe?.nom
                    ?: formulaire.agendas.firstNotNullOfOrNull { compte -> compte.agendas.firstOrNull { it.id == saisie.idAgenda } }?.nom.orEmpty()
                LigneDuFormulaire(
                    Icones.Calendrier, stringResource(R.string.ligne_agenda), agenda,
                    // Un événement ne change pas d'agenda : pas de flèche, et un appui dit pourquoi (maquette 35).
                    chevron = !formulaire.modification,
                    onClick = { if (formulaire.modification) dire(agendaNeChangePas) else boite = BoiteDuFormulaire.AGENDA },
                )
                SeparateurDeLigne()
                LigneDuFormulaire(
                    Icones.Cloche, stringResource(R.string.ligne_rappel), ecrireLesRappels(saisie.rappelsChoisis, saisie.journee, ecriture, textes),
                    onClick = {
                        rappelsCoches = saisie.rappelsChoisis
                        boite = BoiteDuFormulaire.RAPPELS
                    },
                )
                SeparateurDeLigne()
                val fixe = formulaire.repetitionFixe
                LigneDuFormulaire(
                    Icones.Repetition, stringResource(R.string.ligne_repetition),
                    ecrireLaRepetitionChoisie(saisie.repetition, fixe, aujourdHui, ecriture, textes),
                    // Une répétition que l'app ne sait pas changer : pas de flèche, et un appui dit pourquoi (maquette 50).
                    chevron = fixe == null,
                    onClick = { if (fixe != null) dire(repetitionFixe) else boite = BoiteDuFormulaire.REPETITION },
                )
            }

            ChampDeNote(saisie.note, { onChange(saisie.copy(note = it)) })
        }
    }

    val fermer = { boite = null }
    when (boite) {
        BoiteDuFormulaire.DATE_DE_DEBUT -> BoiteDate(
            stringResource(R.string.champ_debut), saisie.debut.toLocalDate(), aujourdHui, debutDeSemaine, ecriture, fermer,
        ) { onChange(saisie.avecDateDeDebut(it)); fermer() }
        BoiteDuFormulaire.DATE_DE_FIN -> BoiteDate(
            stringResource(R.string.champ_fin), saisie.fin.toLocalDate(), aujourdHui, debutDeSemaine, ecriture, fermer,
        ) { onChange(saisie.avecDateDeFin(it)); fermer() }
        BoiteDuFormulaire.HEURE_DE_DEBUT -> BoiteHeure(stringResource(R.string.heure_de_debut), saisie.debut.toLocalTime(), fermer) {
            onChange(saisie.avecHeureDeDebut(it)); fermer()
        }
        BoiteDuFormulaire.HEURE_DE_FIN -> BoiteHeure(stringResource(R.string.heure_de_fin), saisie.fin.toLocalTime(), fermer) {
            onChange(saisie.avecHeureDeFin(it)); fermer()
        }
        BoiteDuFormulaire.AGENDA -> BoiteAgenda(formulaire.agendas, saisie.idAgenda, couleursDesAgendas, fermer) {
            onChange(saisie.copy(idAgenda = it)); fermer()
        }
        BoiteDuFormulaire.RAPPELS -> BoiteRappels(
            saisie.journee, rappelsCoches, ecriture,
            onCoche = { rappelsCoches = it }, onAutre = { boite = BoiteDuFormulaire.AUTRE_RAPPEL }, onAnnuler = fermer,
        ) { onChange(saisie.avecRappels(rappelsCoches)); fermer() }
        BoiteDuFormulaire.AUTRE_RAPPEL -> BoiteAutreRappel(saisie.journee, ecriture, onAnnuler = { boite = BoiteDuFormulaire.RAPPELS }) {
            rappelsCoches = (rappelsCoches + it).distinct().sorted()
            boite = BoiteDuFormulaire.RAPPELS
        }
        BoiteDuFormulaire.QUITTER -> BoiteConfirmation(
            titre = stringResource(R.string.quitter_titre), texte = stringResource(R.string.quitter_texte),
            confirmer = stringResource(R.string.quitter), onConfirmer = { fermer(); onQuitter() }, onAnnuler = fermer, efface = true,
        )
        BoiteDuFormulaire.REPETITION -> BoiteRepetition(
            saisie.repetition, saisie.debut.toLocalDate(), ecriture, fermer,
            onChoisir = { onChange(saisie.copy(repetition = it)); fermer() },
            onPersonnaliser = {
                fermer()
                personnalisation = personnalisationDe(saisie.repetition, saisie.debut.toLocalDate())
            },
        )
        BoiteDuFormulaire.ENREGISTRER_POUR -> {
            val portees = formulaire.portees(zone)
            if (portees.isEmpty()) {
                fermer()
            } else {
                BoiteDePortee(
                    titre = stringResource(R.string.enregistrer_pour), avant = null, portees = portees,
                    consequence = { ecrireCeQuiChange(it, formulaire.depart.debut.toLocalDate(), ecriture, textes) },
                    confirmer = stringResource(R.string.enregistrer), rouge = false, onAnnuler = fermer,
                ) { fermer(); onEnregistrer(it) }
            }
        }
        null -> Unit
    }
}

// ----- Les champs du formulaire

/** Une date à choisir et, sauf pour une « Journée », son heure à droite. Une [erreur] s'écrit en rouge dessous, les deux champs prenant un contour rouge. */
@Composable
private fun DateEtHeure(titre: String, date: String, heure: String?, erreur: String?, onDate: () -> Unit, onHeure: () -> Unit) {
    val c = Kit.couleurs
    Column(Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ChampAChoisir(titre, date, erreur, onDate, Modifier.weight(1f))
            if (heure != null) ChampAChoisir(stringResource(R.string.champ_heure), heure, erreur, onHeure, Modifier.width(112.dp), centre = true)
        }
        if (erreur != null) {
            Text(
                erreur, style = MaterialTheme.typography.labelMedium, color = c.erreur,
                modifier = Modifier.padding(start = 10.dp, top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

/** Un champ qui ne se saisit pas au clavier : il ouvre une boîte. Même forme que le champ de saisie du kit. */
@Composable
internal fun ChampAChoisir(titre: String, valeur: String, erreur: String?, onClick: () -> Unit, modifier: Modifier = Modifier, centre: Boolean = false) {
    val c = Kit.couleurs
    val forme = RoundedCornerShape(16.dp)
    val dit = stringResource(R.string.dit_champ_et_valeur, titre, valeur)
    Column(modifier) {
        Text(
            titre, style = MaterialTheme.typography.labelMedium, color = c.texteSecondaire,
            modifier = Modifier.padding(start = 10.dp, bottom = 8.dp).clearAndSetSemantics { },
        )
        Box(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(forme).background(c.carte)
                .then(if (erreur != null) Modifier.border(1.5.dp, c.erreur, forme) else Modifier)
                .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp)
                .clearAndSetSemantics {
                    contentDescription = dit
                    if (erreur != null) error(erreur)
                },
            contentAlignment = if (centre) Alignment.Center else Alignment.CenterStart,
        ) {
            Text(valeur, style = MaterialTheme.typography.bodyLarge, maxLines = lignesAuPlus(), overflow = TextOverflow.Ellipsis, modifier = Modifier.clearAndSetSemantics { })
        }
    }
}

/** La note : le champ de saisie du kit, sur plusieurs lignes. */
@Composable
private fun ChampDeNote(valeur: String, onChange: (String) -> Unit) {
    val c = Kit.couleurs
    val titre = stringResource(R.string.champ_note)
    Column(Modifier.fillMaxWidth()) {
        Text(
            titre, style = MaterialTheme.typography.labelMedium, color = c.texteSecondaire,
            modifier = Modifier.padding(start = 10.dp, bottom = 8.dp).clearAndSetSemantics { },
        )
        BasicTextField(
            value = valeur, onValueChange = onChange,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.texte),
            cursorBrush = SolidColor(c.accent),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = titre },
            decorationBox = { champ ->
                Box(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(16.dp)).background(c.carte)
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (valeur.isEmpty()) Text(stringResource(R.string.exemple_note), style = MaterialTheme.typography.bodyLarge, color = c.texteAttenue)
                    champ()
                }
            },
        )
    }
}

/** Une ligne de la carte : une icône, un nom, la valeur choisie à droite et, si la ligne ouvre un choix, une flèche. */
@Composable
private fun LigneDuFormulaire(icone: ImageVector, nom: String, valeur: String, onClick: () -> Unit, chevron: Boolean = true) {
    val c = Kit.couleurs
    val dit = stringResource(R.string.dit_champ_et_valeur, nom, valeur)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 54.dp).clickable(role = Role.Button, onClick = onClick)
            .padding(start = 16.dp, end = if (chevron) 14.dp else 18.dp).clearAndSetSemantics { contentDescription = dit },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icone, contentDescription = null, tint = c.texteSecondaire, modifier = Modifier.size(24.dp))
        Text(nom, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 12.dp, end = 12.dp))
        Text(
            valeur, fontSize = 15.sp, color = c.texteSecondaire, maxLines = lignesAuPlus(), overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End, modifier = Modifier.weight(1f),
        )
        if (chevron) Icon(KitIcones.Chevron, contentDescription = null, tint = c.texteAttenue, modifier = Modifier.padding(start = 6.dp).size(22.dp))
    }
}

@Composable
private fun SeparateurDeLigne() {
    Box(Modifier.fillMaxWidth().padding(start = 52.dp, end = 16.dp).height(1.dp).background(Kit.couleurs.separateur))
}

// ----- Les boîtes

/** Le cadre commun des boîtes : fond de carte, coins de 28 dp, le contenu puis les boutons à droite. */
@Composable
internal fun Boite(
    onFermer: () -> Unit, boutons: @Composable RowScope.() -> Unit, marge: Dp = 24.dp, contenu: @Composable ColumnScope.() -> Unit,
) {
    val c = Kit.couleurs
    // La largeur est fixée ici, pas par le téléphone : 20 dp de marge de chaque côté, comme sur les maquettes.
    Dialog(onDismissRequest = onFermer, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(28.dp), color = c.carte, contentColor = c.texte,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp).widthIn(max = 420.dp).fillMaxWidth(),
        ) {
            Column(Modifier.padding(top = 24.dp, bottom = 10.dp)) {
                Column(
                    Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = marge),
                    content = contenu,
                )
                Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 10.dp), horizontalArrangement = Arrangement.End, content = boutons)
            }
        }
    }
}

@Composable
internal fun TitreDeBoite(texte: String) {
    Text(texte, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 12.dp).semantics { heading() })
}

@Composable
private fun PetitTitre(texte: String, modifier: Modifier = Modifier) {
    Text(texte, style = MaterialTheme.typography.labelMedium, color = Kit.couleurs.texteSecondaire, modifier = modifier)
}

/**
 * Choisir une date (maquette 38) : le mois en sept colonnes, qui commence le [debutDeSemaine] des
 * réglages. Aujourd'hui est cerclé, le jour choisi est plein. Rien n'est changé avant « Choisir ».
 */
@Composable
internal fun BoiteDate(
    titre: String, date: LocalDate, aujourdHui: LocalDate, debutDeSemaine: DayOfWeek, ecriture: Ecriture,
    onAnnuler: () -> Unit, onChoisir: (LocalDate) -> Unit,
) {
    val c = Kit.couleurs
    var choisi by rememberSaveable { mutableStateOf(date) }
    var moisEnJours by rememberSaveable { mutableStateOf(YearMonth.from(date).atDay(1).toEpochDay()) }
    val mois = YearMonth.from(LocalDate.ofEpochDay(moisEnJours))
    Boite(
        onAnnuler,
        boutons = {
            BoutonTexte(stringResource(KitR.string.kit_renoncer), onAnnuler)
            BoutonTexte(stringResource(R.string.choisir), { onChoisir(choisi) })
        },
        // Des marges plus fines que les autres boîtes : chaque jour garde ainsi 48 dp à toucher.
        marge = 16.dp,
    ) {
        PetitTitre(titre, Modifier.padding(horizontal = 8.dp))
        Text(
            ecrireDateDuChamp(choisi, aujourdHui, ecriture.langue), fontSize = 30.sp, lineHeight = 40.sp,
            modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 12.dp).semantics { liveRegion = LiveRegionMode.Polite },
        )
        Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp).height(1.dp).background(c.separateur))
        Row(Modifier.fillMaxWidth().padding(start = 8.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                ecriture.enTete(mois.atDay(1).format(ecriture.moisEtAnnee)), fontSize = 15.sp, fontWeight = FontWeight.Medium,
                color = c.texteSecondaire, modifier = Modifier.weight(1f).semantics { heading() },
            )
            IconButton(onClick = { moisEnJours = mois.minusMonths(1).atDay(1).toEpochDay() }) {
                Icon(KitIcones.Chevron, contentDescription = stringResource(R.string.mois_precedent), tint = c.texteSecondaire, modifier = Modifier.rotate(180f))
            }
            IconButton(onClick = { moisEnJours = mois.plusMonths(1).atDay(1).toEpochDay() }) {
                Icon(KitIcones.Chevron, contentDescription = stringResource(R.string.mois_suivant), tint = c.texteSecondaire)
            }
        }
        Row(Modifier.fillMaxWidth()) {
            repeat(7) { i ->
                Text(
                    debutDeSemaine.plus(i.toLong()).getDisplayName(TextStyle.NARROW, ecriture.langue).uppercase(ecriture.langue),
                    fontSize = 13.sp, color = c.texteSecondaire, textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).padding(vertical = 10.dp).clearAndSetSemantics { },
                )
            }
        }
        casesDuMois(mois, debutDeSemaine).chunked(7).forEach { semaine ->
            Row(Modifier.fillMaxWidth().selectableGroup()) {
                semaine.forEach { jour ->
                    if (jour == null) {
                        Spacer(Modifier.weight(1f).height(48.dp))
                    } else {
                        val oui = jour == choisi
                        val dit = jour.format(ecriture.jourEtMois)
                        Box(
                            Modifier.weight(1f).height(48.dp).clip(CircleShape)
                                .selectable(selected = oui, role = Role.RadioButton) { choisi = jour }
                                .clearAndSetSemantics { contentDescription = dit },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier.size(38.dp).clip(CircleShape)
                                    .then(
                                        when {
                                            oui -> Modifier.background(c.accent)
                                            jour == aujourdHui -> Modifier.border(1.5.dp, c.accent, CircleShape)
                                            else -> Modifier
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    jour.dayOfMonth.toString(), fontSize = 15.sp,
                                    fontWeight = if (oui) FontWeight.Medium else FontWeight.Normal,
                                    color = when {
                                        oui -> c.surAccent
                                        jour == aujourdHui -> c.accent
                                        else -> c.texte
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Choisir une heure (maquette 39) : le cadran d'Android, aux couleurs de l'app, sur 24 ou 12 heures comme le téléphone. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BoiteHeure(titre: String, heure: LocalTime, onAnnuler: () -> Unit, onChoisir: (LocalTime) -> Unit) {
    val c = Kit.couleurs
    val etat = rememberTimePickerState(heure.hour, heure.minute, DateFormat.is24HourFormat(LocalContext.current))
    Boite(
        onAnnuler,
        boutons = {
            BoutonTexte(stringResource(KitR.string.kit_renoncer), onAnnuler)
            BoutonTexte(stringResource(R.string.choisir), { onChoisir(LocalTime.of(etat.hour, etat.minute)) })
        },
    ) {
        PetitTitre(titre, Modifier.padding(bottom = 16.dp))
        val gris = if (c.sombre) Color(0xFF2A3134) else Color(0xFFE4E7E6)
        // Le cadran ne grandit pas avec le texte : au-delà de 115 %, ses chiffres se chevaucheraient.
        val densite = LocalDensity.current
        val pourLeCadran = Density(densite.density, densite.fontScale.coerceAtMost(1.15f))
        CompositionLocalProvider(LocalDensity provides pourLeCadran) {
          TimePicker(
            etat,
            modifier = Modifier.align(Alignment.CenterHorizontally),
            colors = TimePickerDefaults.colors(
                clockDialColor = gris, selectorColor = c.accent, containerColor = c.carte,
                clockDialSelectedContentColor = c.surAccent, clockDialContentColor = c.texte,
                periodSelectorBorderColor = c.separateur,
                periodSelectorSelectedContainerColor = c.accentDoux, periodSelectorSelectedContentColor = c.texteAccentDoux,
                periodSelectorContainerColor = c.carte, periodSelectorContentColor = c.texteSecondaire,
                timeSelectorSelectedContainerColor = c.accentDoux, timeSelectorSelectedContentColor = c.texteAccentDoux,
                timeSelectorContainerColor = gris, timeSelectorContentColor = c.texte,
            ),
          )
        }
    }
}

/** Choisir l'agenda (maquette 40) : ceux qui sont affichés et où l'on peut écrire, rangés par compte. Un appui choisit et referme. */
@Composable
private fun BoiteAgenda(comptes: List<CompteRegle>, choisi: Long, couleursDesAgendas: Boolean, onAnnuler: () -> Unit, onChoisir: (Long) -> Unit) {
    val c = Kit.couleurs
    Boite(onAnnuler, boutons = { BoutonTexte(stringResource(KitR.string.kit_renoncer), onAnnuler) }) {
        TitreDeBoite(stringResource(R.string.ligne_agenda))
        comptes.forEachIndexed { i, compte ->
            PetitTitre(
                compte.compte.ifEmpty { stringResource(R.string.sur_le_telephone) },
                Modifier.padding(top = if (i == 0) 0.dp else 12.dp, bottom = 2.dp).semantics { heading() },
            )
            Column(Modifier.selectableGroup()) {
                compte.agendas.forEach { agenda -> LigneDAgendaAChoisir(agenda, agenda.id == choisi, couleursDesAgendas) { onChoisir(agenda.id) } }
            }
        }
        Text(
            stringResource(R.string.agendas_pas_proposes), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Normal,
            color = c.texteSecondaire, modifier = Modifier.padding(top = 10.dp),
        )
    }
}

@Composable
private fun LigneDAgendaAChoisir(agenda: AgendaRegle, oui: Boolean, couleursDesAgendas: Boolean, onClick: () -> Unit) {
    val c = Kit.couleurs
    val couleur = if (couleursDesAgendas) couleurDOrigine(agenda.couleur) else Kit.teintes(agenda.accent).accent
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(12.dp))
            .selectable(selected = oui, role = Role.RadioButton, onClick = onClick).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(14.dp).clip(CircleShape).background(couleur))
        Text(agenda.nom, style = MaterialTheme.typography.bodyLarge, maxLines = lignesAuPlus(), overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 15.dp))
        if (oui) Icon(KitIcones.Fait, contentDescription = null, tint = c.accent, modifier = Modifier.size(24.dp))
    }
}

/**
 * Choisir les rappels (maquette 41) : la liste proposée, plus les délais déjà choisis qui n'y sont
 * pas, chacun avec sa case. Tout décocher veut dire aucun rappel. « Autre… » ouvre la saisie d'un délai.
 */
@Composable
private fun BoiteRappels(
    journee: Boolean, coches: List<Int>, ecriture: Ecriture,
    onCoche: (List<Int>) -> Unit, onAutre: () -> Unit, onAnnuler: () -> Unit, onChoisir: () -> Unit,
) {
    val c = Kit.couleurs
    val textes = LocalResources.current
    // Un délai ajouté par « Autre… » reste dans la liste même décoché, tant que la boîte est ouverte.
    var vus by rememberSaveable { mutableStateOf(coches) }
    val lignes = rappelsAProposer(journee, (vus + coches).distinct())
    Boite(
        onAnnuler,
        boutons = {
            BoutonTexte(stringResource(KitR.string.kit_renoncer), onAnnuler)
            BoutonTexte(stringResource(R.string.choisir), onChoisir)
        },
    ) {
        TitreDeBoite(stringResource(R.string.rappels))
        lignes.forEach { minutes ->
            val oui = minutes in coches
            Row(
                Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(12.dp))
                    .toggleable(oui, role = Role.Checkbox) {
                        vus = (vus + coches).distinct()
                        onCoche(if (it) (coches + minutes).sorted() else coches - minutes)
                    }.padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = oui, onCheckedChange = null,
                    colors = CheckboxDefaults.colors(checkedColor = c.accent, uncheckedColor = c.texteSecondaire, checkmarkColor = c.surAccent),
                )
                Text(ecrireRappelDe(minutes, journee, ecriture, textes), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 16.dp))
            }
        }
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onAutre).padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(KitIcones.Ajouter, contentDescription = null, tint = c.texte, modifier = Modifier.size(24.dp))
            Text(stringResource(R.string.autre), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 14.dp))
        }
    }
}

/**
 * Saisir un autre délai (maquette 42) : un nombre, puis son unité. La phrase dit quand le rappel
 * sonnera. « Ajouter » ne fait rien tant que la saisie n'est pas un nombre.
 */
@Composable
private fun BoiteAutreRappel(journee: Boolean, ecriture: Ecriture, onAnnuler: () -> Unit, onAjouter: (Int) -> Unit) {
    val c = Kit.couleurs
    val textes = LocalResources.current
    val unites = unitesDeRappel(journee)
    var nombre by rememberSaveable { mutableStateOf("2") }
    var unite by rememberSaveable { mutableStateOf(if (journee) UniteDeRappel.JOURS else UniteDeRappel.HEURES) }
    val minutes = rappelSaisi(nombre, unite, journee)
    Boite(
        onAnnuler,
        boutons = {
            BoutonTexte(stringResource(KitR.string.kit_renoncer), onAnnuler)
            BoutonTexte(stringResource(R.string.ajouter), { minutes?.let(onAjouter) }, couleur = if (minutes == null) c.texteAttenue else c.accent)
        },
    ) {
        TitreDeBoite(stringResource(R.string.autre_rappel))
        // Avec un texte agrandi, l'unité passe sous le nombre : ses cases ont toute la largeur.
        val agrandi = texteAgrandi()
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
            itemVerticalAlignment = Alignment.CenterVertically, maxItemsInEachRow = if (agrandi) 1 else 2,
        ) {
            val dit = stringResource(R.string.dit_delai)
            val forme = RoundedCornerShape(16.dp)
            BasicTextField(
                value = nombre, onValueChange = { saisi -> nombre = saisi.filter { it.isDigit() }.take(3) }, singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.texte, fontSize = 20.sp, textAlign = TextAlign.Center),
                cursorBrush = SolidColor(c.accent),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                modifier = Modifier.width(84.dp).semantics { contentDescription = dit },
                decorationBox = { champ ->
                    Box(
                        Modifier.fillMaxWidth().height(56.dp).clip(forme).background(c.fond)
                            .border(1.5.dp, if (minutes == null) c.erreur else c.accent, forme),
                        contentAlignment = Alignment.Center,
                    ) { champ() }
                },
            )
            Box(Modifier.weight(1f)) {
                Selecteur(
                    unites.map {
                        it to stringResource(
                            when (it) {
                                UniteDeRappel.MINUTES -> R.string.unite_minutes
                                UniteDeRappel.HEURES -> R.string.unite_heures
                                UniteDeRappel.JOURS -> R.string.unite_jours
                                UniteDeRappel.SEMAINES -> R.string.unite_semaines
                            },
                        )
                    },
                    unite, { unite = it },
                )
            }
        }
        if (minutes != null) {
            Text(
                ecrireCeQueFeraLeRappel(minutes, journee, ecriture, textes), style = MaterialTheme.typography.bodyMedium, color = c.texteSecondaire,
                modifier = Modifier.padding(top = 14.dp).semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

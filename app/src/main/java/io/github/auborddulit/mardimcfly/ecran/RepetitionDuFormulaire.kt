package io.github.auborddulit.mardimcfly.ecran

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.auborddulit.kit.BoutonPrincipal
import io.github.auborddulit.kit.BoutonTexte
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.KitIcones
import io.github.auborddulit.kit.base.R as KitR
import io.github.auborddulit.mardimcfly.R
import io.github.auborddulit.mardimcfly.calcul.FinDeRepetition
import io.github.auborddulit.mardimcfly.calcul.Frequence
import io.github.auborddulit.mardimcfly.calcul.Personnalisation
import io.github.auborddulit.mardimcfly.calcul.Portee
import io.github.auborddulit.mardimcfly.calcul.Repetition
import io.github.auborddulit.mardimcfly.calcul.finProposee
import io.github.auborddulit.mardimcfly.calcul.rangPropose
import io.github.auborddulit.mardimcfly.calcul.repetition
import io.github.auborddulit.mardimcfly.calcul.repetitionsProposees
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import kotlinx.coroutines.launch

// Les répétitions dans le formulaire (maquettes 45 à 49) : la boîte « Répétition », l'écran
// « Personnaliser », et la question à trois choix posée avant d'écrire dans une série.

/**
 * Choisir la répétition (maquette 45) : « Jamais », quatre répétitions toutes faites qui suivent
 * le jour du [debut], et « Personnaliser… ». Un appui choisit et referme.
 */
@Composable
internal fun BoiteRepetition(
    choisie: Repetition.Simple?, debut: LocalDate, ecriture: Ecriture,
    onAnnuler: () -> Unit, onChoisir: (Repetition.Simple?) -> Unit, onPersonnaliser: () -> Unit,
) {
    val c = Kit.couleurs
    val textes = LocalResources.current
    val proposees = repetitionsProposees(debut)
    Boite(onAnnuler, boutons = { BoutonTexte(stringResource(KitR.string.kit_renoncer), onAnnuler) }) {
        TitreDeBoite(stringResource(R.string.ligne_repetition))
        Column(Modifier.selectableGroup()) {
            LigneDeRepetition(stringResource(R.string.jamais), null, choisie == null) { onChoisir(null) }
            proposees.forEach { r ->
                LigneDeRepetition(
                    ecrireRepetition(r.copy(jours = emptyList(), joursDuMois = emptyList()), ecriture, textes),
                    ecrireLeJourDeLaRepetition(r, debut, ecriture, textes), choisie == r,
                ) { onChoisir(r) }
            }
        }
        // Une répétition faite dans « Personnaliser » : la coche est sur cette ligne.
        val surMesure = choisie != null && choisie !in proposees
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Button, onClick = onPersonnaliser).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.personnaliser_suite), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            if (surMesure) Icon(KitIcones.Fait, contentDescription = null, tint = c.accent, modifier = Modifier.size(24.dp))
            Icon(KitIcones.Chevron, contentDescription = null, tint = c.texteAttenue, modifier = Modifier.padding(start = 6.dp).size(22.dp))
        }
    }
}

@Composable
private fun LigneDeRepetition(texte: String, petit: String?, oui: Boolean, onClick: () -> Unit) {
    val c = Kit.couleurs
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(12.dp))
            .selectable(selected = oui, role = Role.RadioButton, onClick = onClick).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(texte, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        if (petit != null) Text(petit, fontSize = 14.sp, color = c.texteSecondaire, maxLines = 1)
        if (oui) Icon(KitIcones.Fait, contentDescription = null, tint = c.accent, modifier = Modifier.padding(start = 8.dp).size(24.dp))
    }
}

/**
 * La question posée avant d'écrire dans une série (maquettes 48 et 49) : un rond par choix
 * proposé, le premier coché d'office, et dessous la conséquence du choix coché. [avant] est la
 * phrase d'introduction, s'il y en a une ; [rouge] met le bouton de droite en rouge.
 */
@Composable
internal fun BoiteDePortee(
    titre: String, avant: String?, portees: List<Portee>, consequence: (Portee) -> String, confirmer: String, rouge: Boolean,
    onAnnuler: () -> Unit, onConfirmer: (Portee) -> Unit,
) {
    val c = Kit.couleurs
    var choisie by rememberSaveable { mutableStateOf(portees.first()) }
    Boite(
        onAnnuler,
        boutons = {
            BoutonTexte(stringResource(KitR.string.kit_renoncer), onAnnuler)
            BoutonTexte(confirmer, { onConfirmer(choisie) }, couleur = if (rouge) c.erreur else c.accent)
        },
    ) {
        TitreDeBoite(titre)
        if (avant != null) {
            Text(avant, fontSize = 14.sp, lineHeight = 20.sp, color = c.texteSecondaire, modifier = Modifier.padding(bottom = 8.dp))
        }
        Column(Modifier.selectableGroup()) {
            portees.forEach { portee ->
                val oui = portee == choisie
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(12.dp))
                        .selectable(selected = oui, role = Role.RadioButton) { choisie = portee }.padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(20.dp).border(2.dp, if (oui) c.accent else c.texteSecondaire, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (oui) Box(Modifier.size(10.dp).clip(CircleShape).background(c.accent))
                    }
                    Text(
                        stringResource(
                            when (portee) {
                                Portee.SEUL -> R.string.seulement_celui_ci
                                Portee.SUIVANTS -> R.string.celui_ci_et_les_suivants
                                Portee.TOUS -> R.string.tous_les_evenements
                            },
                        ),
                        style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 16.dp),
                    )
                }
            }
        }
        Text(
            consequence(choisie), fontSize = 14.sp, lineHeight = 20.sp, color = c.texteSecondaire,
            modifier = Modifier.padding(top = 10.dp).semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

/**
 * L'écran « Personnaliser » (maquettes 46 et 47) : en jours, semaines, mois ou années ; tous les
 * combien ; quels jours de la semaine, ou quel jour du mois ; et la fin. La phrase du bas redit
 * la répétition en toutes lettres. Rien n'est changé avant « Choisir », qui reste gris tant que
 * la saisie ne tient pas. Le jour du [debut] reste toujours coché.
 */
@Composable
internal fun EcranPersonnaliser(
    depart: Personnalisation, debut: LocalDate, aujourdHui: LocalDate, debutDeSemaine: DayOfWeek,
    onRetour: () -> Unit, onChoisir: (Repetition.Simple) -> Unit,
) {
    val c = Kit.couleurs
    val textes = LocalResources.current
    val ecriture = rememberEcriture()
    var p by rememberSaveable { mutableStateOf(depart) }
    var intervalle by rememberSaveable { mutableStateOf(depart.intervalle?.toString().orEmpty()) }
    var fois by rememberSaveable { mutableStateOf((depart.fin as? FinDeRepetition.Apres)?.fois?.toString() ?: "10") }
    var boiteDeDate by rememberSaveable { mutableStateOf(false) }
    val choisie = p.repetition(debut)

    val bandeaux = remember { SnackbarHostState() }
    val portee = rememberCoroutineScope()
    val dire: (String) -> Unit = { message ->
        portee.launch {
            bandeaux.currentSnackbarData?.dismiss()
            bandeaux.showSnackbar(message)
        }
    }
    BackHandler { onRetour() }

    Scaffold(
        containerColor = c.fond,
        contentColor = c.texte,
        topBar = { EnTeteDEcran(stringResource(R.string.personnaliser)) { onRetour() } },
        bottomBar = {
            Box(
                Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                    .imePadding().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
            ) {
                BoutonPrincipal(stringResource(R.string.choisir), { choisie?.let(onChoisir) }, actif = choisie != null)
            }
        },
        snackbarHost = { SnackbarHost(bandeaux) { Bandeau(it.visuals.message) } },
    ) { marges ->
        Column(
            Modifier.fillMaxSize().padding(marges)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
        ) {
            Etiquette(stringResource(R.string.se_repete_en))
            GrandSelecteur(
                listOf(
                    Frequence.JOUR to stringResource(R.string.repet_en_jours), Frequence.SEMAINE to stringResource(R.string.repet_en_semaines),
                    Frequence.MOIS to stringResource(R.string.repet_en_mois), Frequence.ANNEE to stringResource(R.string.repet_en_annees),
                ),
                p.frequence,
            ) { p = p.copy(frequence = it) }
            Spacer(Modifier.height(20.dp))

            Etiquette(stringResource(if (p.frequence == Frequence.SEMAINE) R.string.toutes_les else R.string.tous_les))
            NombreEtMot(
                intervalle, 2, stringResource(R.string.dit_intervalle), faux = (p.intervalle ?: 0) !in 1..99,
                mot = pluralStringResource(
                    when (p.frequence) {
                        Frequence.JOUR -> R.plurals.mot_jour
                        Frequence.SEMAINE -> R.plurals.mot_semaine
                        Frequence.MOIS -> R.plurals.mot_mois
                        Frequence.ANNEE -> R.plurals.mot_an
                    },
                    p.intervalle ?: 1,
                ),
            ) {
                intervalle = it
                p = p.copy(intervalle = it.toIntOrNull())
            }
            Spacer(Modifier.height(20.dp))

            when (p.frequence) {
                Frequence.SEMAINE -> {
                    Etiquette(stringResource(R.string.les_jours))
                    Row(Modifier.fillMaxWidth()) {
                        repeat(7) { i ->
                            val jour = debutDeSemaine.plus(i.toLong())
                            val nom = jour.getDisplayName(TextStyle.FULL, ecriture.langue)
                            // Le jour de l'événement fait toujours partie de la répétition.
                            val oui = jour in p.jours || jour == debut.dayOfWeek
                            val reste = stringResource(R.string.jour_du_debut_reste, nom)
                            Box(
                                Modifier.weight(1f).height(48.dp)
                                    .toggleable(oui, role = Role.Checkbox) { coche ->
                                        if (jour == debut.dayOfWeek) dire(reste) else p = p.copy(jours = if (coche) p.jours + jour else p.jours - jour)
                                    }
                                    .clearAndSetSemantics { contentDescription = nom },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(Modifier.size(48.dp).clip(CircleShape).background(if (oui) c.accent else c.carte), contentAlignment = Alignment.Center) {
                                    Text(
                                        jour.getDisplayName(TextStyle.NARROW, ecriture.langue).uppercase(ecriture.langue), fontSize = 15.sp,
                                        fontWeight = if (oui) FontWeight.Medium else FontWeight.Normal, color = if (oui) c.surAccent else c.texte,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
                Frequence.MOIS -> {
                    Etiquette(stringResource(R.string.quel_jour))
                    val leJour = Repetition.Simple(Frequence.MOIS, joursDuMois = listOf(debut.dayOfMonth))
                    val leRang = Repetition.Simple(Frequence.MOIS, jours = listOf(p.rangPropose(debut)))
                    GrandSelecteur(
                        listOf(
                            false to ecriture.enTete(ecrireQuandSeRepete(leJour, ecriture, textes).orEmpty()),
                            true to ecriture.enTete(ecrireQuandSeRepete(leRang, ecriture, textes).orEmpty()),
                        ),
                        p.parRang,
                    ) { p = p.copy(parRang = it) }
                    Spacer(Modifier.height(20.dp))
                }
                else -> Unit
            }

            Etiquette(stringResource(R.string.fin_de_repetition))
            val fin = p.fin
            GrandSelecteur(
                listOf(0 to stringResource(R.string.jamais), 1 to stringResource(R.string.fin_a_une_date), 2 to stringResource(R.string.fin_apres)),
                when (fin) {
                    FinDeRepetition.Jamais -> 0
                    is FinDeRepetition.Le -> 1
                    is FinDeRepetition.Apres -> 2
                },
            ) { choix ->
                p = p.copy(
                    fin = when (choix) {
                        1 -> fin as? FinDeRepetition.Le ?: FinDeRepetition.Le(finProposee(p.frequence, debut))
                        2 -> FinDeRepetition.Apres(fois.toIntOrNull())
                        else -> FinDeRepetition.Jamais
                    },
                )
            }
            when (fin) {
                is FinDeRepetition.Le -> {
                    Spacer(Modifier.height(12.dp))
                    val erreur = if (fin.jour < debut) stringResource(R.string.fin_avant_le_debut) else null
                    ChampAChoisir(stringResource(R.string.jusqu_au), ecrireDateDuChamp(fin.jour, aujourdHui, ecriture.langue), erreur, { boiteDeDate = true })
                    if (erreur != null) {
                        Text(
                            erreur, style = MaterialTheme.typography.labelMedium, color = c.erreur,
                            modifier = Modifier.padding(start = 10.dp, top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
                        )
                    }
                }
                is FinDeRepetition.Apres -> {
                    Spacer(Modifier.height(12.dp))
                    NombreEtMot(
                        fois, 3, stringResource(R.string.dit_nombre_de_fois), faux = (fin.fois ?: 0) !in 1..999,
                        mot = pluralStringResource(R.plurals.mot_fois, fin.fois ?: 1),
                    ) {
                        fois = it
                        p = p.copy(fin = FinDeRepetition.Apres(it.toIntOrNull()))
                    }
                }
                FinDeRepetition.Jamais -> Unit
            }

            // La répétition redite en toutes lettres, tant qu'elle tient.
            if (choisie != null) {
                Row(
                    Modifier.padding(top = 28.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.accentDoux)
                        .padding(horizontal = 18.dp, vertical = 16.dp).semantics { liveRegion = LiveRegionMode.Polite },
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icones.Repetition, contentDescription = null, tint = c.texteAccentDoux, modifier = Modifier.size(24.dp))
                    Text(ecrireRepetition(choisie, ecriture, textes, aujourdHui), fontSize = 16.sp, lineHeight = 22.sp, color = c.texteAccentDoux)
                }
            }
        }
    }

    val fin = p.fin
    if (boiteDeDate && fin is FinDeRepetition.Le) {
        BoiteDate(stringResource(R.string.jusqu_au), fin.jour, aujourdHui, debutDeSemaine, ecriture, { boiteDeDate = false }) {
            p = p.copy(fin = FinDeRepetition.Le(it))
            boiteDeDate = false
        }
    }
}

/** Le petit titre au-dessus d'un choix, comme celui des champs du formulaire. */
@Composable
private fun Etiquette(texte: String) {
    Text(
        texte, style = MaterialTheme.typography.labelMedium, color = Kit.couleurs.texteSecondaire,
        modifier = Modifier.padding(start = 10.dp, bottom = 8.dp),
    )
}

/**
 * Un choix parmi quelques mots, sur toute la largeur (maquettes 46 et 47) : un cadre de 48 dp
 * couleur de carte, la case choisie en couleur d'accent. Chaque case se touche sur les 48 dp.
 */
@Composable
private fun <T> GrandSelecteur(options: List<Pair<T, String>>, choisi: T, onChoix: (T) -> Unit) {
    val c = Kit.couleurs
    val mesure = rememberTextMeasurer()
    val densite = LocalDensity.current
    val style = LocalTextStyle.current.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium)
    BoxWithConstraints(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.carte).padding(horizontal = 1.dp)) {
        // Si un mot ne tient pas dans sa case (texte agrandi), les cases passent sur plusieurs lignes.
        val plusLong = options.maxOf { mesure.largeur(it.second, style, densite) } + 12.dp
        val parLigne = listOf(options.size, 2, 1).first { it <= options.size && (it == 1 || plusLong <= maxWidth / it) && (it == options.size || options.size % it == 0) }
        val hauteur = 24.dp + suivreLeTexte(24.dp, 14.sp)
        Column(Modifier.fillMaxWidth().selectableGroup()) {
            options.chunked(parLigne).forEach { rangee ->
                Row(Modifier.fillMaxWidth().height(if (parLigne == options.size) 48.dp else hauteur)) {
                    rangee.forEach { (valeur, libelle) ->
                        val oui = valeur == choisi
                        Box(
                            Modifier.weight(1f).fillMaxHeight().selectable(selected = oui, role = Role.RadioButton) { onChoix(valeur) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier.fillMaxSize().padding(horizontal = 2.dp, vertical = 3.dp).clip(RoundedCornerShape(9.dp))
                                    .background(if (oui) c.accent else Color.Transparent),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    libelle, color = if (oui) c.surAccent else c.texteSecondaire, fontSize = 14.sp,
                                    fontWeight = if (oui) FontWeight.Medium else FontWeight.Normal,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Un nombre à saisir et, à sa droite, le mot qui va avec : « 2 semaines », « 10 fois ». Un contour rouge quand le nombre ne tient pas. */
@Composable
private fun NombreEtMot(nombre: String, chiffres: Int, dit: String, faux: Boolean, mot: String, onChange: (String) -> Unit) {
    val c = Kit.couleurs
    val forme = RoundedCornerShape(16.dp)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BasicTextField(
            value = nombre, onValueChange = { saisi -> onChange(saisi.filter { it.isDigit() }.take(chiffres)) }, singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.texte, fontSize = 20.sp, textAlign = TextAlign.Center),
            cursorBrush = SolidColor(c.accent),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            modifier = Modifier.width(84.dp).semantics {
                contentDescription = dit
                if (faux) error(dit)
            },
            decorationBox = { champ ->
                Box(
                    Modifier.fillMaxWidth().height(56.dp).clip(forme).background(c.carte)
                        .then(if (faux) Modifier.border(1.5.dp, c.erreur, forme) else Modifier),
                    contentAlignment = Alignment.Center,
                ) { champ() }
            },
        )
        Text(mot, fontSize = 17.sp)
    }
}

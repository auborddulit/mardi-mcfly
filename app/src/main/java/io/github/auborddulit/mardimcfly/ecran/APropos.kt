package io.github.auborddulit.mardimcfly.ecran

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.auborddulit.kit.Carte
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.KitIcones
import io.github.auborddulit.kit.LigneReglage
import io.github.auborddulit.kit.Outfit
import io.github.auborddulit.kit.Separateur
import io.github.auborddulit.kit.TitreSection
import io.github.auborddulit.mardimcfly.R
import io.github.auborddulit.mardimcfly.calcul.VersionDuJournal
import kotlinx.coroutines.launch
import io.github.auborddulit.kit.base.R as KitR

/** L'adresse du dépôt, et celle du texte de la licence. C'est le navigateur du téléphone qui les ouvre, jamais l'app. */
const val ADRESSE_DU_CODE = "https://github.com/auborddulit/mardi-mcfly"
const val ADRESSE_DE_LA_LICENCE = "https://github.com/auborddulit/mardi-mcfly/blob/main/LICENSE"

/** Les bibliothèques que l'app emporte, chacune avec sa licence (toutes compatibles avec la GPL-3.0). */
private val BIBLIOTHEQUES = listOf(
    R.string.bibliotheque_compose to R.string.licence_apache,
    R.string.bibliotheque_material to R.string.licence_apache,
    R.string.bibliotheque_activity to R.string.licence_apache,
    R.string.bibliotheque_kotlin to R.string.licence_apache,
    R.string.bibliotheque_kit to R.string.licence_mit,
)

/**
 * « À propos » (maquettes 14 et 32), dans l'ordre du guide : icône, nom et signature ; Version et
 * « Quoi de neuf » ; ce que l'appli envoie sur Internet (rien) ; Licence, Code source, Auteur,
 * Bibliothèques (dépliées sur place) ; puis les crédits.
 *
 * [onOuvrirLeLien] passe une adresse au navigateur du téléphone et rend faux s'il n'y en a pas.
 * [jour] : le jour du mois écrit dans l'icône.
 */
@Composable
fun EcranAPropos(
    jour: Int,
    version: String,
    onQuoiDeNeuf: () -> Unit,
    onOuvrirLeLien: (String) -> Boolean,
    onRetour: () -> Unit,
    bibliothequesDeplieesAuDepart: Boolean = false,
) {
    val c = Kit.couleurs
    val bandeaux = remember { SnackbarHostState() }
    val portee = rememberCoroutineScope()
    val aucuneApp = stringResource(R.string.aucune_app_pour_ce_lien)
    val ouvrir: (String) -> Unit = { adresse ->
        if (!onOuvrirLeLien(adresse)) {
            portee.launch {
                bandeaux.currentSnackbarData?.dismiss()
                bandeaux.showSnackbar(aucuneApp)
            }
        }
    }
    var bibliotheques by rememberSaveable { mutableStateOf(bibliothequesDeplieesAuDepart) }
    val debutNom = stringResource(R.string.nom_debut)
    val finNom = stringResource(R.string.nom_fin)
    val dansLeNavigateur = stringResource(R.string.dit_ouvrir_dans_le_navigateur)

    Scaffold(
        containerColor = c.fond,
        contentColor = c.texte,
        topBar = { EnTeteDEcran(stringResource(KitR.string.kit_a_propos), onRetour) },
        snackbarHost = { SnackbarHost(bandeaux) { Bandeau(it.visuals.message) } },
    ) { marges ->
        Column(
            Modifier.fillMaxSize().padding(marges)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        ) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(14.dp))
                Icon(Icones.jour(jour), contentDescription = null, tint = c.texte, modifier = Modifier.size(56.dp))
                Spacer(Modifier.height(12.dp))
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontFamily = Outfit, fontWeight = FontWeight.Light, color = c.texteSecondaire)) { append(debutNom) }
                        withStyle(SpanStyle(fontFamily = Outfit, fontWeight = FontWeight.Bold, color = c.accent)) { append(finNom) }
                    },
                    fontSize = 29.sp, letterSpacing = (-0.2).sp, lineHeight = 36.sp,
                    modifier = Modifier.semantics { contentDescription = debutNom + finNom; heading() },
                )
                Text(
                    stringResource(R.string.signature), fontSize = 15.sp, lineHeight = 22.sp, fontStyle = FontStyle.Italic,
                    color = c.texteSecondaire, textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(20.dp))
            }

            Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
                LigneReglage(stringResource(KitR.string.kit_version), valeur = version)
                Separateur()
                LigneReglage(stringResource(KitR.string.kit_quoi_de_neuf), onClick = onQuoiDeNeuf)
            }

            TitreSection(stringResource(KitR.string.kit_envoi_internet), Modifier.padding(top = 0.dp))
            Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
                LigneReglage(stringResource(R.string.rien), sousTitre = stringResource(R.string.pas_d_acces_a_internet))
            }

            Spacer(Modifier.height(20.dp))
            Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
                LigneReglage(
                    stringResource(KitR.string.kit_licence), valeur = stringResource(R.string.licence_gpl),
                    onClick = { ouvrir(ADRESSE_DE_LA_LICENCE) },
                    modifier = Modifier.semantics { stateDescription = dansLeNavigateur },
                )
                Separateur()
                LigneReglage(
                    stringResource(KitR.string.kit_code_source), valeur = stringResource(R.string.github),
                    onClick = { ouvrir(ADRESSE_DU_CODE) },
                    modifier = Modifier.semantics { stateDescription = dansLeNavigateur },
                )
                Separateur()
                LigneReglage(stringResource(KitR.string.kit_auteur), valeur = stringResource(R.string.auteur))
                Separateur()
                LigneQuiSeDeplie(stringResource(KitR.string.kit_bibliotheques), bibliotheques) { bibliotheques = !bibliotheques }
                AnimatedVisibility(bibliotheques) {
                    Column {
                        BIBLIOTHEQUES.forEach { (nom, licence) ->
                            HorizontalDivider(Modifier.padding(start = 32.dp, end = 16.dp), thickness = 1.dp, color = c.separateur)
                            Column(Modifier.fillMaxWidth().padding(start = 32.dp, end = 16.dp, top = 9.dp, bottom = 9.dp)) {
                                Text(stringResource(nom), style = MaterialTheme.typography.bodyMedium, color = c.texte)
                                Text(stringResource(licence), style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire)
                            }
                        }
                    }
                }
            }

            Text(
                stringResource(R.string.credit_police), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Normal,
                color = c.texteSecondaire, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 24.dp),
            )
        }
    }
}

/** Une ligne de carte qui déplie une liste sur place : le chevron pointe à droite (maquette 14), puis vers le bas une fois dépliée (maquette 32). */
@Composable
private fun LigneQuiSeDeplie(titre: String, deplie: Boolean, onClick: () -> Unit) {
    val c = Kit.couleurs
    val etat = stringResource(if (deplie) R.string.dit_replier else R.string.dit_deplier)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClickLabel = etat, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(titre, style = MaterialTheme.typography.bodyLarge, color = c.texte, modifier = Modifier.weight(1f))
        Icon(
            KitIcones.Chevron, contentDescription = null, tint = c.texteAttenue,
            modifier = Modifier.padding(start = 4.dp).size(22.dp).rotate(if (deplie) 90f else 0f),
        )
    }
}

/**
 * « Quoi de neuf » (maquette 31) : les nouveautés de chaque version, la plus récente d'abord,
 * lues dans le journal des changements du dépôt.
 */
@Composable
fun EcranQuoiDeNeuf(versions: List<VersionDuJournal>, onRetour: () -> Unit) {
    val c = Kit.couleurs
    Scaffold(
        containerColor = c.fond,
        contentColor = c.texte,
        topBar = { EnTeteDEcran(stringResource(KitR.string.kit_quoi_de_neuf), onRetour) },
    ) { marges ->
        Column(
            Modifier.fillMaxSize().padding(marges)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            versions.forEach { version ->
                Carte(espacement = 8.dp) {
                    Text(
                        version.numero, style = MaterialTheme.typography.titleMedium, color = c.texte,
                        modifier = Modifier.semantics { heading() },
                    )
                    version.nouveautes.forEach { nouveaute ->
                        Row {
                            Text("•", fontSize = 15.sp, lineHeight = 21.sp, color = c.texteSecondaire, modifier = Modifier.padding(end = 9.dp))
                            Text(nouveaute, fontSize = 15.sp, lineHeight = 21.sp, color = c.texte)
                        }
                    }
                }
            }
        }
    }
}

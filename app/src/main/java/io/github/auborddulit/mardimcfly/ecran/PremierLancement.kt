package io.github.auborddulit.mardimcfly.ecran

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.auborddulit.kit.BoutonPrincipal
import io.github.auborddulit.kit.Carte
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.Outfit
import io.github.auborddulit.mardimcfly.R

/**
 * Premier lancement (maquette 10) : l'icône, le nom et la signature, trois explications courtes,
 * puis le bouton qui demande l'accès aux agendas. [jour] : le jour du mois écrit dans l'icône.
 */
@Composable
fun EcranPremierLancement(jour: Int, onAutoriser: () -> Unit) {
    val c = Kit.couleurs
    val debutNom = stringResource(R.string.nom_debut)
    val finNom = stringResource(R.string.nom_fin)
    Column(
        Modifier.fillMaxSize().background(c.fond).windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp),
    ) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(50.dp))
            Icon(Icones.jour(jour), contentDescription = null, tint = c.texte, modifier = Modifier.size(71.dp))
            Spacer(Modifier.height(14.dp))
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontFamily = Outfit, fontWeight = FontWeight.Light, color = c.texteSecondaire)) { append(debutNom) }
                    withStyle(SpanStyle(fontFamily = Outfit, fontWeight = FontWeight.Bold, color = c.accent)) { append(finNom) }
                },
                fontSize = 29.sp, letterSpacing = (-0.2).sp, lineHeight = 36.sp,
                modifier = Modifier.semantics { contentDescription = debutNom + finNom; heading() },
            )
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.signature), fontSize = 15.sp, lineHeight = 22.sp,
                color = c.texteSecondaire, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(27.dp))
            Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
                Explication(Icones.Calendrier, R.string.lancement_agendas_titre, R.string.lancement_agendas_texte)
                TraitDExplication()
                Explication(Icones.Cadenas, R.string.lancement_prive_titre, R.string.lancement_prive_texte)
                TraitDExplication()
                Explication(Icones.Cloche, R.string.lancement_rappels_titre, R.string.lancement_rappels_texte)
            }
            Spacer(Modifier.height(16.dp))
        }
        val bouton = @Composable { hauteur: Dp ->
            BoutonPrincipal(
                stringResource(R.string.lancement_autoriser), onClick = onAutoriser,
                modifier = Modifier.padding(top = 8.dp, bottom = 12.dp).heightIn(min = hauteur),
            )
        }
        if (texteTresAgrandi()) {
            // Le bouton du kit fait 56 de haut. Avec un texte très agrandi, celui-ci passe sur deux
            // lignes, centrées, et le bouton grandit pour les contenir.
            val styles = MaterialTheme.typography
            MaterialTheme(typography = styles.copy(labelLarge = styles.labelLarge.copy(textAlign = TextAlign.Center))) {
                bouton(suivreLeTexte(56.dp, 16.sp))
            }
        } else {
            bouton(56.dp)
        }
    }
}

@Composable
private fun Explication(icone: ImageVector, titre: Int, texte: Int) {
    val c = Kit.couleurs
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 15.dp, bottom = 12.dp)) {
        Icon(icone, contentDescription = null, tint = c.texte, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(titre), fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium,
                color = c.texte, modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(1.dp))
            Text(stringResource(texte), fontSize = 13.sp, lineHeight = 19.sp, color = c.texteSecondaire)
        }
    }
}

/** Le trait entre deux explications : il part du texte, pas de l'icône, comme sur la maquette. */
@Composable
private fun TraitDExplication() {
    HorizontalDivider(Modifier.padding(start = 52.dp, end = 16.dp), thickness = 1.dp, color = Kit.couleurs.separateur)
}

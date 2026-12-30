package io.github.auborddulit.mardimcfly.ecran

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.mardimcfly.R

/** Les trois vues de l'app, dans l'ordre de la barre d'onglets. */
enum class Onglet(val nom: Int, val icone: ImageVector) {
    AGENDA(R.string.onglet_agenda, Icones.Agenda),
    SEMAINE(R.string.onglet_semaine, Icones.Semaine),
    MOIS(R.string.onglet_mois, Icones.Calendrier),
}

/**
 * La barre d'onglets du bas : Agenda · Semaine · Mois, une icône et un mot par onglet.
 * Écrite dans cette app, pas dans le kit. Chaque onglet se touche sur toute sa largeur.
 */
@Composable
fun BarreOnglets(choisi: Onglet, onOnglet: (Onglet) -> Unit, modifier: Modifier = Modifier) {
    val c = Kit.couleurs
    Column(modifier.fillMaxWidth().background(c.fond)) {
        HorizontalDivider(thickness = 1.dp, color = c.separateur)
        Row(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars).selectableGroup()) {
            Onglet.entries.forEach { onglet ->
                val oui = onglet == choisi
                Column(
                    Modifier.weight(1f)
                        .selectable(selected = oui, role = Role.Tab, onClick = { onOnglet(onglet) })
                        .padding(top = 11.dp, bottom = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier.size(width = 64.dp, height = 32.dp).clip(RoundedCornerShape(50))
                            .background(if (oui) c.accentDoux else Color.Transparent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            onglet.icone, contentDescription = null,
                            tint = if (oui) c.texteAccentDoux else c.texteSecondaire,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(onglet.nom), fontSize = 12.sp, lineHeight = 16.sp,
                        fontWeight = if (oui) FontWeight.Bold else FontWeight.Normal,
                        color = if (oui) c.texte else c.texteSecondaire,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

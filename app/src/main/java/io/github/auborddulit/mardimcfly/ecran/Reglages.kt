package io.github.auborddulit.mardimcfly.ecran

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.auborddulit.kit.Accent
import io.github.auborddulit.kit.Aide
import io.github.auborddulit.kit.Carte
import io.github.auborddulit.kit.EnTeteSecondaire
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.LigneReglage
import io.github.auborddulit.kit.ModeTheme
import io.github.auborddulit.kit.PiedDeVersion
import io.github.auborddulit.kit.SectionApparence
import io.github.auborddulit.kit.Selecteur
import io.github.auborddulit.kit.Separateur
import io.github.auborddulit.kit.TitreSection
import io.github.auborddulit.mardimcfly.EtatAgendas
import io.github.auborddulit.mardimcfly.Langue
import io.github.auborddulit.mardimcfly.R
import java.time.DayOfWeek
import io.github.auborddulit.kit.base.R as KitR

/**
 * Les réglages (maquettes 04, 30, 55 et 56), dans l'ordre du guide : Agendas, Rappels, Affichage, Apparence,
 * Langue, L'appli, puis la ligne de version. Chaque changement s'applique tout de suite, sans
 * bouton « Enregistrer ». Seuls « Agendas affichés » et « À propos » ouvrent un autre écran ;
 * « Notifications » mène à la page de l'app dans les réglages du téléphone.
 *
 * [notifications] : vrai si les rappels peuvent s'afficher ; rien tant que ce n'est pas lu.
 */
@Composable
fun EcranReglages(
    agendas: EtatAgendas,
    couleursDesAgendas: Boolean,
    onCouleursDesAgendas: (Boolean) -> Unit,
    premierJour: DayOfWeek,
    onPremierJour: (DayOfWeek) -> Unit,
    theme: ModeTheme,
    onTheme: (ModeTheme) -> Unit,
    accent: Accent,
    onAccent: (Accent) -> Unit,
    langue: Langue,
    onLangue: (Langue) -> Unit,
    version: String,
    onAgendasAffiches: () -> Unit,
    onAPropos: () -> Unit,
    onRetour: () -> Unit,
    notifications: Boolean? = null,
    onNotifications: () -> Unit = {},
) {
    val c = Kit.couleurs
    Scaffold(
        containerColor = c.fond,
        contentColor = c.texte,
        topBar = { EnTeteDEcran(stringResource(KitR.string.kit_reglages), onRetour) },
    ) { marges ->
        Column(
            Modifier.fillMaxSize().padding(marges)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        ) {
            TitreSection(stringResource(R.string.section_agendas), Modifier.padding(top = 0.dp))
            Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
                LigneReglage(
                    stringResource(R.string.agendas_affiches),
                    // « 4 sur 5 » : écrit seulement une fois les agendas lus.
                    valeur = (agendas as? EtatAgendas.Lus)?.takeIf { it.total > 0 }
                        ?.let { stringResource(R.string.n_sur_m, it.affiches, it.total) },
                    onClick = onAgendasAffiches,
                )
                Separateur()
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.couleurs_des_evenements), style = MaterialTheme.typography.titleMedium, color = c.texte)
                    Selecteur(
                        listOf(false to stringResource(R.string.couleurs_de_l_app), true to stringResource(R.string.couleurs_des_agendas)),
                        couleursDesAgendas, onCouleursDesAgendas,
                    )
                    Aide(stringResource(R.string.couleurs_aide))
                }
            }

            TitreSection(stringResource(R.string.rappels))
            Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
                LigneReglage(
                    stringResource(R.string.notifications),
                    valeur = notifications?.let { stringResource(if (it) R.string.notifications_autorisees else R.string.notifications_coupees) },
                    onClick = onNotifications,
                )
                Aide(
                    stringResource(if (notifications == false) R.string.notifications_aide_coupees else R.string.notifications_aide),
                    Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                )
            }

            TitreSection(stringResource(R.string.section_affichage))
            Carte {
                Text(stringResource(R.string.premier_jour_de_la_semaine), style = MaterialTheme.typography.titleMedium, color = c.texte)
                Selecteur(
                    listOf(DayOfWeek.MONDAY to stringResource(R.string.lundi), DayOfWeek.SUNDAY to stringResource(R.string.dimanche)),
                    premierJour, onPremierJour,
                )
            }

            SectionApparence(theme, onTheme, accent, onAccent)

            TitreSection(stringResource(KitR.string.kit_section_langue))
            Carte {
                Selecteur(
                    listOf(
                        Langue.SYSTEME to stringResource(KitR.string.kit_langue_systeme),
                        Langue.FRANCAIS to stringResource(R.string.langue_francais),
                        Langue.ANGLAIS to stringResource(R.string.langue_anglais),
                    ),
                    langue, onLangue,
                )
            }

            TitreSection(stringResource(KitR.string.kit_section_l_appli))
            Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
                LigneReglage(stringResource(KitR.string.kit_a_propos), onClick = onAPropos)
            }

            PiedDeVersion(stringResource(R.string.pied_de_version, stringResource(R.string.app_name), version))
        }
    }
}

/** L'en-tête d'un écran secondaire du kit, avec la place de l'encoche et les 8 dp de la maquette 04 au-dessus. */
@Composable
internal fun EnTeteDEcran(titre: String, onRetour: () -> Unit) {
    EnTeteSecondaire(
        titre, onRetour,
        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .padding(top = 8.dp),
    )
}

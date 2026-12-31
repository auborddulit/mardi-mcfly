package io.github.auborddulit.mardimcfly.ecran

import android.content.res.Resources
import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.mardimcfly.AgendaAffiche
import io.github.auborddulit.mardimcfly.R
import io.github.auborddulit.mardimcfly.calcul.Horaire
import io.github.auborddulit.mardimcfly.calcul.JourAgenda
import io.github.auborddulit.mardimcfly.calcul.LigneAgenda
import io.github.auborddulit.mardimcfly.calcul.duree
import io.github.auborddulit.mardimcfly.calcul.placeDeMaintenant
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

// Tailles de la maquette 01-agenda : la date dans une colonne de 60, les heures alignées à droite
// sur 110, la barre de couleur à 120, le texte à 134 ; une ligne d'événement fait 56 de haut.
private val COLONNE_DATE = 60.dp
private val COLONNE_HEURES = 50.dp
private val COLONNE_HEURES_12_H = 68.dp
private val HEURES_AU_TEXTE = 24.dp
private val HEURES_A_LA_BARRE = 10.dp
private val BARRE = 3.5.dp
/** Un lundi, pour écrire les noms des sept jours. */
private val LUNDI = LocalDate.of(2026, 6, 15)

/** Comment écrire les heures et les dates, selon la langue et les réglages du téléphone. */
internal class Ecriture(
    val langue: Locale,
    heures24: Boolean,
    /** La colonne des heures : elle s'élargit avec le texte, une heure n'est jamais coupée. */
    val colonneHeures: Dp = if (heures24) COLONNE_HEURES else COLONNE_HEURES_12_H,
    /** La colonne de la date, dans la vue Agenda. */
    val colonneDate: Dp = COLONNE_DATE,
) {
    val heure: DateTimeFormatter = DateTimeFormatter.ofPattern(if (heures24) "HH:mm" else "h:mm a", langue)
    /** L'heure d'un rappel de « Journée » : « 9:00 », ou « 9:00 AM » sur 12 heures. */
    val heureCourte: DateTimeFormatter = DateTimeFormatter.ofPattern(if (heures24) "H:mm" else "h:mm a", langue)
    /** Les étiquettes de la mini-grille de la semaine : « 8:00 », ou « 8 AM » sur 12 heures. */
    val heureDeGrille: DateTimeFormatter = DateTimeFormatter.ofPattern(if (heures24) "H:mm" else "h a", langue)
    /** Les mêmes quand le texte est trop grand pour leur colonne : « 8 ». */
    val heureDeGrilleCourte: DateTimeFormatter = DateTimeFormatter.ofPattern(if (heures24) "H" else "h", langue)
    val jourCourt: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE", langue)
    /** « M », quand « mer. » ne tient pas dans sa colonne. */
    val jourInitiale: DateTimeFormatter = DateTimeFormatter.ofPattern("ccccc", langue)
    val jourEntier: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(langue)
    /** « mercredi 17 juin », dans l'ordre de la langue. */
    val jourEtMois: DateTimeFormatter = DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(langue, "EEEEdMMMM"), langue)
    /** « mercredi 17 juin 2027 », pour une date d'une autre année. */
    val jourMoisEtAnnee: DateTimeFormatter = DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(langue, "EEEEdMMMMy"), langue)
    /** « 19 juin », dans l'ordre de la langue. */
    val jourDuMoisEtMois: DateTimeFormatter = DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(langue, "dMMMM"), langue)
    /** « 30 juin 2027 ». */
    val dateLongue: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(langue)
    /** « juin 2026 », dans l'ordre de la langue. */
    val moisEtAnnee: DateTimeFormatter = DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(langue, "LLLLy"), langue)
    /** « sept. 2026 », quand « septembre 2026 » ne tient pas dans l'en-tête. */
    val moisCourtEtAnnee: DateTimeFormatter = DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(langue, "LLLy"), langue)

    /** Met une majuscule au début : « Mercredi 17 juin », « Juin 2026 ». */
    fun enTete(texte: String): String = texte.replaceFirstChar { it.titlecase(langue) }
}

@Composable
internal fun rememberEcriture(): Ecriture {
    val contexte = LocalContext.current
    val langue = LocalConfiguration.current.locales[0]
    val densite = LocalDensity.current
    val mesure = rememberTextMeasurer()
    val style = LocalTextStyle.current
    val textes = LocalResources.current
    return remember(langue, contexte, densite, mesure, style, textes) {
        val heures24 = DateFormat.is24HourFormat(contexte)
        val deBase = Ecriture(langue, heures24)
        fun largeur(texte: String, taille: Int, gras: FontWeight) =
            mesure.largeur(texte, style.merge(CHIFFRES).copy(fontSize = taille.sp, fontWeight = gras), densite)
        val heures = maxOf(
            largeur(LocalTime.of(22, 0).format(deBase.heure), 15, FontWeight.Medium),
            largeur(textes.getString(R.string.journee), 13, FontWeight.Medium),
            largeur(textes.getString(R.string.debut), 12, FontWeight.Normal),
            largeur(textes.getString(R.string.fin), 12, FontWeight.Normal),
        )
        // Le nom du jour, avec 8 à gauche (comme sur la maquette) et 4 avant les heures.
        val date = DayOfWeek.entries.maxOf { largeur(LUNDI.with(it).format(deBase.jourCourt), 12, FontWeight.Bold) } + 12.dp
        Ecriture(langue, heures24, maxOf(deBase.colonneHeures, heures), maxOf(COLONNE_DATE, date))
    }
}

/**
 * La vue Agenda (maquettes 01, 19 et 20) : les jours à la suite, la date en colonne à gauche,
 * le jour courant sur fond teinté avec la ligne de l'heure qu'il est. En lecture seule.
 *
 * [onVoirPlusTot] et [onVoirPlusTard] sont appelés quand la liste approche de l'un de ses bouts.
 * [remonter] : chaque fois que ce nombre change, la liste revient à aujourd'hui.
 */
@Composable
fun VueAgenda(
    jours: List<JourAgenda>,
    aujourdHui: LocalDate,
    maintenant: LocalTime,
    agendas: Map<Long, AgendaAffiche>,
    etatListe: LazyListState,
    remonter: Int,
    onEvenement: (LigneAgenda) -> Unit,
    onVoirPlusTot: () -> Unit,
    onVoirPlusTard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ecriture = rememberEcriture()

    LaunchedEffect(etatListe, jours) {
        snapshotFlow {
            val visibles = etatListe.layoutInfo.visibleItemsInfo
            (visibles.firstOrNull()?.index ?: 0) to (visibles.lastOrNull()?.index ?: 0)
        }.collect { (premier, dernier) ->
            if (premier <= 1) onVoirPlusTot()
            if (dernier >= jours.size - 2) onVoirPlusTard()
        }
    }
    LaunchedEffect(remonter) {
        if (remonter > 0) etatListe.animateScrollToItem(jours.indexOfFirst { it.jour >= aujourdHui }.coerceAtLeast(0))
    }

    // La place sous le dernier jour laisse le bouton « + Ajouter » ne rien cacher.
    LazyColumn(modifier.fillMaxSize(), state = etatListe, contentPadding = PaddingValues(bottom = 88.dp)) {
        itemsIndexed(jours, key = { _, jour -> jour.jour.toEpochDay() }) { rang, jour ->
            if (jour.jour == aujourdHui) {
                JourCourant(jour, maintenant, agendas, ecriture, onEvenement)
            } else {
                AutreJour(
                    jour, passe = jour.jour < aujourdHui,
                    // Pas de trait sous le bloc teinté d'aujourd'hui, ni au-dessus du premier jour.
                    trait = rang > 0 && jours[rang - 1].jour != aujourdHui,
                    agendas, ecriture, onEvenement,
                )
            }
        }
    }
}

/** Le bloc d'aujourd'hui : fond teinté, « Aujourd'hui · 4 événements », et la ligne de l'heure. */
@Composable
private fun JourCourant(
    jour: JourAgenda,
    maintenant: LocalTime,
    agendas: Map<Long, AgendaAffiche>,
    ecriture: Ecriture,
    onEvenement: (LigneAgenda) -> Unit,
) {
    val c = Kit.couleurs
    val nombre = jour.lignes.size
    val titre = if (nombre == 0) stringResource(R.string.aujourd_hui_rien)
    else pluralStringResource(R.plurals.aujourd_hui_evenements, nombre, nombre)
    val dit = listOf(
        jour.jour.format(ecriture.jourEntier),
        stringResource(R.string.dit_aujourd_hui),
        if (nombre == 0) stringResource(R.string.dit_rien_de_prevu)
        else pluralStringResource(R.plurals.dit_evenements, nombre, nombre),
    ).joinToString(", ")
    val place = placeDeMaintenant(jour.lignes, maintenant)

    Column(Modifier.fillMaxWidth().background(c.accentDoux)) {
        HorizontalDivider(thickness = 2.dp, color = c.accent)
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            // La date : « mer. » puis le numéro dans un rond plein.
            Column(
                Modifier.width(ecriture.colonneDate).padding(start = 8.dp)
                    .clearAndSetSemantics { contentDescription = dit; heading() },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(13.dp))
                Text(
                    jour.jour.format(ecriture.jourCourt), fontSize = 12.sp, lineHeight = 14.sp,
                    fontWeight = FontWeight.Bold, color = c.accent, maxLines = 1,
                )
                Spacer(Modifier.height(2.dp))
                Box(Modifier.size(suivreLeTexte(36.dp, 17.sp)).clip(CircleShape).background(c.accent), contentAlignment = Alignment.Center) {
                    Text(
                        jour.jour.dayOfMonth.toString(), fontSize = 17.sp, fontWeight = FontWeight.Bold,
                        color = c.surAccent, style = CHIFFRES,
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    titre.uppercase(ecriture.langue), fontSize = 12.sp, lineHeight = 15.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp, color = c.texteAccentDoux,
                    modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 4.dp, end = 16.dp)
                        .clearAndSetSemantics { },
                )
                jour.lignes.forEachIndexed { rang, ligne ->
                    if (rang == place) LigneDeMaintenant(maintenant, ecriture)
                    LigneEvenement(ligne, agendas[ligne.occurrence.idAgenda], passe = false, ecriture, onEvenement)
                }
                if (place == nombre && nombre > 0) LigneDeMaintenant(maintenant, ecriture)
            }
        }
    }
}

/** Un jour passé ou à venir : la date à gauche, ses événements à droite. */
@Composable
private fun AutreJour(
    jour: JourAgenda,
    passe: Boolean,
    trait: Boolean,
    agendas: Map<Long, AgendaAffiche>,
    ecriture: Ecriture,
    onEvenement: (LigneAgenda) -> Unit,
) {
    val c = Kit.couleurs
    val nombre = jour.lignes.size
    val dit = jour.jour.format(ecriture.jourEntier) + ", " + pluralStringResource(R.plurals.dit_evenements, nombre, nombre)
    Column(Modifier.fillMaxWidth()) {
        if (trait) HorizontalDivider(thickness = 1.dp, color = c.separateur)
        Row(Modifier.fillMaxWidth().padding(top = 7.dp, bottom = 9.dp)) {
            Column(
                Modifier.width(ecriture.colonneDate).padding(start = 8.dp)
                    .clearAndSetSemantics { contentDescription = dit; heading() },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(5.dp))
                Text(
                    jour.jour.format(ecriture.jourCourt), fontSize = 12.sp, lineHeight = 14.sp,
                    color = c.texteSecondaire, maxLines = 1,
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    jour.jour.dayOfMonth.toString(), fontSize = 20.sp, lineHeight = 28.sp,
                    color = if (passe) c.texteSecondaire else c.texte, style = CHIFFRES,
                )
            }
            Column(Modifier.weight(1f)) {
                jour.lignes.forEach { ligne ->
                    LigneEvenement(ligne, agendas[ligne.occurrence.idAgenda], passe, ecriture, onEvenement)
                }
            }
        }
    }
}

/** La ligne à l'heure qu'il est : un point, un trait, et l'heure au bout. */
@Composable
private fun LigneDeMaintenant(maintenant: LocalTime, ecriture: Ecriture) {
    val c = Kit.couleurs
    val heure = maintenant.format(ecriture.heure)
    val dit = stringResource(R.string.dit_il_est, heure)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 23.dp).padding(end = 16.dp)
            .clearAndSetSemantics { contentDescription = dit },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(c.accent))
        Spacer(Modifier.width(6.dp))
        Box(Modifier.weight(1f).height(2.dp).background(c.accent))
        Spacer(Modifier.width(8.dp))
        Text(
            heure, fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.Bold,
            color = c.texteAccentDoux, style = CHIFFRES, maxLines = 1,
        )
    }
}

/**
 * Un événement : une ligne nue (pas de carte). Les heures, une barre de couleur, le titre,
 * puis le lieu ou la durée et le nom de l'agenda. Le titre n'est jamais écrit dans la couleur
 * de l'événement, et le nom de l'agenda est toujours écrit : la couleur n'est jamais seule.
 *
 * La vue Semaine reprend la même ligne, un peu plus haute et décalée du bord : [retrait] est la
 * place laissée à gauche des heures, [hauteur] la hauteur de la ligne, [marge] l'espace au-dessus
 * et au-dessous de la barre. [detailImpose] remplace le lieu ou la durée (« Dimanche 21 juin »
 * sous le prochain événement).
 */
@Composable
internal fun LigneEvenement(
    ligne: LigneAgenda,
    agenda: AgendaAffiche?,
    passe: Boolean,
    ecriture: Ecriture,
    onEvenement: (LigneAgenda) -> Unit,
    retrait: Dp = 0.dp,
    hauteur: Dp = 56.dp,
    marge: Dp = 4.dp,
    detailImpose: String? = null,
) {
    val c = Kit.couleurs
    val couleurBarre = agenda?.let { couleurDe(it) } ?: c.texteAttenue
    val couleurDuNom = agenda?.let { couleurDuNomDe(it) } ?: c.texteSecondaire
    // En mode « Des agendas », le nom de l'agenda s'écrit en gris, sans gras.
    val nomEnGras = agenda?.couleur == null
    val o = ligne.occurrence

    // Colonne des heures : ce qui s'écrit en haut, ce qui s'écrit dessous, et ce qui se dit.
    val heure = ligne.heure?.format(ecriture.heure)
    val haut: String
    val bas: String
    val ditHeures: String
    when (ligne.horaire) {
        Horaire.JOURNEE -> {
            haut = stringResource(R.string.journee); bas = ""; ditHeures = haut
        }
        Horaire.HEURES -> {
            haut = heure.orEmpty(); bas = ligne.heureFin?.format(ecriture.heure).orEmpty()
            ditHeures = stringResource(R.string.dit_de_a, haut, bas)
        }
        Horaire.DEBUT -> {
            haut = heure.orEmpty(); bas = stringResource(R.string.debut)
            ditHeures = stringResource(R.string.dit_debut, haut)
        }
        Horaire.FIN -> {
            haut = heure.orEmpty(); bas = stringResource(R.string.fin)
            ditHeures = stringResource(R.string.dit_fin, haut)
        }
    }

    // Sous le titre : le lieu, sinon « Jour 2 sur 3 » ou la durée, puis le nom de l'agenda.
    val detail: String? = when {
        detailImpose != null -> detailImpose
        o.lieu.isNotBlank() -> o.lieu
        ligne.total > 1 -> stringResource(R.string.jour_sur, ligne.rang, ligne.total)
        ligne.horaire == Horaire.HEURES && ligne.minutes > 0 -> ecrireDuree(ligne.minutes)
        else -> null
    }
    val titre = o.titre.ifBlank { stringResource(R.string.sans_titre) }
    val nomAgenda = agenda?.nom.orEmpty()
    val dit = listOfNotNull(ditHeures, titre, detail, nomAgenda.ifBlank { null }).joinToString(", ")

    Row(
        Modifier.fillMaxWidth().heightIn(min = hauteur)
            .clickable(role = Role.Button, onClick = { onEvenement(ligne) })
            .clearAndSetSemantics { contentDescription = dit }
            .drawBehind {
                val rayon = (BARRE / 2).toPx()
                drawRoundRect(
                    color = couleurBarre,
                    topLeft = Offset((retrait + ecriture.colonneHeures + HEURES_A_LA_BARRE).toPx(), marge.toPx()),
                    size = Size(BARRE.toPx(), size.height - 2 * marge.toPx()),
                    cornerRadius = CornerRadius(rayon, rayon),
                )
            }
            .padding(start = retrait, top = marge, bottom = marge + 8.dp, end = 16.dp),
    ) {
        Column(Modifier.width(ecriture.colonneHeures), horizontalAlignment = Alignment.End) {
            Text(
                haut, fontSize = if (ligne.horaire == Horaire.JOURNEE) 13.sp else 15.sp, lineHeight = 22.sp,
                fontWeight = if (passe) FontWeight.Normal else FontWeight.Medium,
                color = if (passe) c.texteSecondaire else c.texte, style = CHIFFRES, maxLines = 1, softWrap = false,
            )
            Text(bas, fontSize = 12.sp, lineHeight = 18.sp, color = c.texteSecondaire, style = CHIFFRES, maxLines = 1, softWrap = false)
        }
        Spacer(Modifier.width(HEURES_AU_TEXTE))
        Column(Modifier.weight(1f)) {
            Text(
                titre, fontSize = 17.sp, lineHeight = 22.sp, maxLines = lignesAuPlus(), overflow = TextOverflow.Ellipsis,
                color = if (passe || o.titre.isBlank()) c.texteSecondaire else c.texte,
            )
            val fin = buildAnnotatedString {
                if (detail != null && nomAgenda.isNotBlank()) append(" · ")
                withStyle(
                    SpanStyle(
                        fontWeight = if (nomEnGras) FontWeight.Medium else FontWeight.Normal,
                        color = if (passe) c.texteSecondaire else couleurDuNom,
                    ),
                ) { append(nomAgenda) }
            }
            if (detail == null || texteAgrandi()) {
                Text(
                    buildAnnotatedString { append(detail.orEmpty()); append(fin) },
                    fontSize = 14.sp, lineHeight = 18.sp, color = c.texteSecondaire,
                    maxLines = lignesAuPlus(), overflow = TextOverflow.Ellipsis,
                )
            } else {
                // Une longue adresse est coupée avant le nom de l'agenda, jamais lui.
                DebutPuisFin(
                    debut = { Text(detail, fontSize = 14.sp, lineHeight = 18.sp, color = c.texteSecondaire, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    fin = { Text(fin, fontSize = 14.sp, lineHeight = 18.sp, color = c.texteSecondaire, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }
    }
}

/** « 30 min », « 1 h », « 1 h 30 ». */
@Composable
internal fun ecrireDuree(minutes: Long): String = ecrireDuree(minutes, LocalResources.current)

internal fun ecrireDuree(minutes: Long, textes: Resources): String {
    val d = duree(minutes)
    return when {
        d.heures == 0L -> textes.getString(R.string.duree_minutes, d.minutes)
        d.minutes == 0L -> textes.getString(R.string.duree_heures, d.heures)
        else -> textes.getString(R.string.duree_heures_minutes, d.heures, d.minutes)
    }
}

/** Des chiffres de même largeur, pour que les heures ne « dansent » pas d'une ligne à l'autre. */
internal val CHIFFRES = TextStyle(fontFeatureSettings = "tnum")


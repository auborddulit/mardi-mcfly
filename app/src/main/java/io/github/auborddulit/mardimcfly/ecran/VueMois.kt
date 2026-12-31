package io.github.auborddulit.mardimcfly.ecran

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.LayoutModifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.mardimcfly.AgendaAffiche
import io.github.auborddulit.mardimcfly.R
import io.github.auborddulit.mardimcfly.calcul.JourMois
import io.github.auborddulit.mardimcfly.calcul.LigneAgenda
import io.github.auborddulit.mardimcfly.calcul.Mois
import io.github.auborddulit.mardimcfly.calcul.memeJourDuMois
import io.github.auborddulit.mardimcfly.calcul.pointsDuJour
import io.github.auborddulit.mardimcfly.calcul.semainesDuMois
import io.github.auborddulit.mardimcfly.calcul.titresDuJour
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

// Les mois sont les pages d'un carrousel sans fin visible : la page 0 est janvier 1900.
private val MOIS_ZERO: YearMonth = YearMonth.of(1900, 1)
private const val NOMBRE_DE_MOIS = 4_600

private fun pageDuMois(mois: YearMonth): Int =
    ChronoUnit.MONTHS.between(MOIS_ZERO, mois).toInt().coerceIn(0, NOMBRE_DE_MOIS - 1)

private fun moisDeLaPage(page: Int): YearMonth = MOIS_ZERO.plusMonths(page.toLong())

/**
 * La vue Mois (maquettes 03 et 25) : une carte avec le mois en points de couleur, la semaine du
 * jour choisi dépliée avec ses titres, puis la liste du jour choisi. En lecture seule.
 *
 * Un appui sur un jour le choisit ; un second appui sur le jour déjà choisi ouvre la vue Semaine
 * à ce jour ([onOuvrirSemaine]). Un balayage sur la carte change de mois, page par page ; le même
 * numéro de jour reste choisi. [mois] : les mois déjà lus ; [onVoirMois] demande la lecture de
 * celui qui est à l'écran. [prochain] : le prochain événement après le jour choisi, quand ce jour
 * est vide. [enHaut] : une carte d'état au-dessus du mois, qui défile avec lui.
 */
@Composable
fun VueMois(
    jourChoisi: LocalDate,
    aujourdHui: LocalDate,
    debutDeSemaine: DayOfWeek,
    mois: Map<YearMonth, Mois>,
    agendas: Map<Long, AgendaAffiche>,
    prochain: LigneAgenda?,
    onJour: (LocalDate) -> Unit,
    onVoirMois: (YearMonth) -> Unit,
    onOuvrirSemaine: (LocalDate) -> Unit,
    onEvenement: (LigneAgenda) -> Unit,
    onAjouter: () -> Unit,
    enHaut: @Composable () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val ecriture = rememberEcriture()
    val moisChoisi = YearMonth.from(jourChoisi)
    val pages = rememberPagerState(initialPage = pageDuMois(moisChoisi)) { NOMBRE_DE_MOIS }
    val jourActuel by rememberUpdatedState(jourChoisi)

    // Le jour choisi change de mois (« Aujourd'hui », ou un jour gris du mois voisin) : la carte suit.
    LaunchedEffect(moisChoisi) {
        val page = pageDuMois(moisChoisi)
        if (pages.currentPage != page) pages.animateScrollToPage(page)
    }
    // La carte a été balayée : le même numéro de jour est choisi dans le nouveau mois.
    LaunchedEffect(pages.settledPage) {
        val arrive = moisDeLaPage(pages.settledPage)
        if (arrive != YearMonth.from(jourActuel) && !pages.isScrollInProgress) onJour(memeJourDuMois(jourActuel, arrive))
    }
    LaunchedEffect(pages.currentPage) { onVoirMois(moisDeLaPage(pages.currentPage)) }

    // La place sous la liste laisse le bouton « + Ajouter » ne rien cacher.
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 88.dp)) {
        enHaut()
        // Un mois a quatre, cinq ou six semaines : la carte prend la hauteur de celui qui est à l'écran.
        HorizontalPager(pages, verticalAlignment = Alignment.Top) { page ->
            val affiche = moisDeLaPage(page)
            CarteMois(
                mois = affiche,
                lu = mois[affiche],
                // Le mois voisin montre déjà le jour qui sera choisi en y arrivant.
                jourOuvert = if (affiche == moisChoisi) jourChoisi else memeJourDuMois(jourChoisi, affiche),
                jourChoisi = jourChoisi,
                aujourdHui = aujourdHui,
                debutDeSemaine = debutDeSemaine,
                agendas = agendas,
                ecriture = ecriture,
                onJour = { if (it == jourChoisi) onOuvrirSemaine(it) else onJour(it) },
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        JourChoisi(
            jour = jourChoisi,
            lignes = mois[moisChoisi]?.jour(jourChoisi)?.lignes,
            minutes = 0,
            passe = jourChoisi < aujourdHui,
            agendas = agendas,
            prochain = prochain,
            ecriture = ecriture,
            onEvenement = onEvenement,
            onAjouter = onAjouter,
        )
    }
}

/** La carte d'un mois : les noms des jours, puis une ligne par semaine ; celle du [jourOuvert] est dépliée. */
@Composable
private fun CarteMois(
    mois: YearMonth,
    lu: Mois?,
    jourOuvert: LocalDate,
    jourChoisi: LocalDate,
    aujourdHui: LocalDate,
    debutDeSemaine: DayOfWeek,
    agendas: Map<Long, AgendaAffiche>,
    ecriture: Ecriture,
    onJour: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Kit.couleurs
    // La couleur d'un agenda : l'accent du kit où il est rangé.
    val couleurs = agendas.mapValues { couleurDe(it.value) }
    val couleurInconnue = c.texteAttenue
    val semaines = semainesDuMois(mois, debutDeSemaine)

    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.carte)
            .padding(start = 6.dp, end = 6.dp, top = 11.dp, bottom = 5.dp),
    ) {
        // « lun. », « mar. »… Le lecteur d'écran les ignore : chaque jour se décrit en entier.
        BoxWithConstraints(Modifier.fillMaxWidth().clearAndSetSemantics { }) {
            val jours = (0L..6L).map { semaines.first().plusDays(it) }
            val nomDuJour = nomsDesJours(jours, maxWidth / 7, ecriture)
            Row(Modifier.fillMaxWidth()) {
                jours.forEach { jour ->
                    Text(
                        jour.format(nomDuJour), fontSize = 12.sp, lineHeight = 16.sp,
                        color = c.texteSecondaire, textAlign = TextAlign.Center, maxLines = 1, softWrap = false,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        Spacer(Modifier.height(5.dp))

        semaines.forEach { premierJour ->
            val jours = (0L..6L).map { premierJour.plusDays(it) }
            val ouverte = jourOuvert in jours
            // La semaine dépliée est une plage claire dans la carte ; elle grandit avec la taille du texte.
            // Avec un texte très agrandi, les titres n'y tiennent plus : elle garde ses points, et la
            // liste du jour dit les titres en entier.
            val avecTitres = ouverte && !texteTresAgrandi()
            val ligne = if (ouverte) {
                Modifier.fillMaxWidth().heightIn(min = if (avecTitres) 148.dp else 0.dp).height(IntrinsicSize.Min)
                    .clip(RoundedCornerShape(12.dp)).background(c.fond)
            } else {
                Modifier.fillMaxWidth().height(IntrinsicSize.Min)
            }
            Row(ligne) {
                jours.forEach { jour ->
                    val jourLu = lu?.jour(jour)
                    val description = decrireLeJour(jour, jour == aujourdHui, jourLu?.lignes?.size, ecriture)
                    val ditClic = if (jour == jourChoisi) stringResource(R.string.dit_voir_la_semaine) else null
                    val bouton = Modifier.weight(1f).fillMaxHeight()
                        .then(if (ouverte) Modifier.clip(RoundedCornerShape(12.dp)) else Modifier)
                        .then(if (ouverte && jour == jourOuvert) Modifier.background(c.accentDoux) else Modifier)
                        .clickable(onClick = { onJour(jour) })
                        .clearAndSetSemantics {
                            contentDescription = description
                            selected = jour == jourChoisi
                            role = Role.Button
                            onClick(ditClic) { onJour(jour); true }
                        }
                    if (avecTitres) {
                        JourDeplie(jour, jourLu, mois, jour == aujourdHui, { couleurs[it] ?: couleurInconnue }, bouton)
                    } else {
                        JourReplie(
                            jour, mois, jour == aujourdHui,
                            points = pointsDuJour(jourLu?.lignes.orEmpty()).map { couleurs[it] ?: couleurInconnue },
                            modifier = bouton,
                        )
                    }
                }
            }
            if (ouverte) Spacer(Modifier.height(5.dp))
        }
    }
}

/** Un jour d'une semaine repliée : son numéro, et un point de couleur par événement (quatre au plus). */
@Composable
private fun JourReplie(jour: LocalDate, mois: YearMonth, aujourdHui: Boolean, points: List<Color>, modifier: Modifier = Modifier) {
    val dansLeMois = YearMonth.from(jour) == mois
    Column(modifier.heightIn(min = 48.dp).padding(top = 3.dp, bottom = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        NumeroDuJour(jour, aujourdHui, dansLeMois)
        Spacer(Modifier.height(2.dp))
        Row(Modifier.height(6.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            points.forEach { couleur ->
                // Les jours du mois voisin sont en retrait : leurs points aussi.
                Box(Modifier.size(6.dp).background(if (dansLeMois) couleur else couleur.copy(alpha = 0.5f), CircleShape))
            }
        }
    }
}

/**
 * Un jour de la semaine dépliée : son numéro, puis les titres de ses trois premiers événements,
 * chacun sur deux lignes au plus avec la barre de couleur de son agenda, puis « +1 » s'il en reste.
 * Un titre n'est jamais écrit dans la couleur de l'événement.
 */
@Composable
private fun JourDeplie(
    jour: LocalDate,
    lu: JourMois?,
    mois: YearMonth,
    aujourdHui: Boolean,
    couleurDe: (Long) -> Color,
    modifier: Modifier = Modifier,
) {
    val c = Kit.couleurs
    val titres = titresDuJour(lu?.lignes.orEmpty())
    val ecriture = LocalTextStyle.current.merge(TextStyle(fontSize = 12.sp, lineHeight = 13.sp, color = c.texte))
    val mesure = rememberTextMeasurer()
    Column(modifier.padding(top = 5.dp, bottom = 6.dp)) {
        NumeroDuJour(jour, aujourdHui, YearMonth.from(jour) == mois, Modifier.align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(3.dp))
        titres.lignes.forEach { ligne ->
            val couleur = couleurDe(ligne.occurrence.idAgenda)
            val titre = ligne.occurrence.titre.ifBlank { stringResource(R.string.sans_titre) }
            // La colonne est étroite : le titre passe à la ligne entre deux mots, et un mot trop
            // long dépasse et se fait couper au bord, plutôt que d'être cassé en deux lignes.
            val motLePlusLong = remember(titre, ecriture, mesure) {
                titre.split(' ').maxOf { mesure.measure(it, ecriture, maxLines = 1).size.width }
            }
            Text(
                titre, style = ecriture, maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(start = 2.dp, end = 1.dp, bottom = 4.dp).clipToBounds()
                    .drawBehind { drawRoundRect(couleur, size = Size(2.5.dp.toPx(), size.height), cornerRadius = CornerRadius(1.dp.toPx())) }
                    .padding(start = 6.dp)
                    .then(LargeurDUnMot(motLePlusLong)),
            )
        }
        if (titres.reste > 0) {
            Text(
                stringResource(R.string.plus_n, titres.reste), fontSize = 12.sp, lineHeight = 14.sp,
                color = c.texteSecondaire, maxLines = 1, softWrap = false, style = CHIFFRES,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}

/**
 * Donne au texte au moins la [largeur] de son mot le plus long, sans élargir la place qu'il
 * occupe : ce qui dépasse à droite est coupé par la colonne.
 */
private data class LargeurDUnMot(val largeur: Int) : LayoutModifier {
    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val place = measurable.measure(constraints.copy(maxWidth = maxOf(constraints.maxWidth, largeur)))
        return layout(minOf(place.width, constraints.maxWidth), place.height) { place.place(0, 0) }
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int): Int =
        measurable.minIntrinsicHeight(maxOf(width, largeur))

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int): Int =
        measurable.maxIntrinsicHeight(maxOf(width, largeur))
}

/** Le numéro d'un jour : dans un rond plein pour aujourd'hui, en gris pour un jour du mois voisin. */
@Composable
private fun NumeroDuJour(jour: LocalDate, aujourdHui: Boolean, dansLeMois: Boolean, modifier: Modifier = Modifier) {
    val c = Kit.couleurs
    Box(
        modifier.size(suivreLeTexte(30.dp, 16.sp))
            .then(if (aujourdHui) Modifier.background(c.accent, CircleShape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            jour.dayOfMonth.toString(), fontSize = 16.sp, maxLines = 1, softWrap = false, style = CHIFFRES,
            fontWeight = if (aujourdHui) FontWeight.Bold else FontWeight.Normal,
            color = when {
                aujourdHui -> c.surAccent
                dansLeMois -> c.texte
                else -> c.texteAttenue
            },
        )
    }
}

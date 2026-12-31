package io.github.auborddulit.mardimcfly.ecran

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.auborddulit.kit.BoutonRond
import io.github.auborddulit.kit.BoutonSecondaire
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.KitIcones
import io.github.auborddulit.mardimcfly.AgendaAffiche
import io.github.auborddulit.mardimcfly.R
import io.github.auborddulit.mardimcfly.calcul.GRILLE_DEBUT
import io.github.auborddulit.mardimcfly.calcul.GRILLE_FIN
import io.github.auborddulit.mardimcfly.calcul.JourSemaine
import io.github.auborddulit.mardimcfly.calcul.LigneAgenda
import io.github.auborddulit.mardimcfly.calcul.PlageHoraire
import io.github.auborddulit.mardimcfly.calcul.Semaine
import io.github.auborddulit.mardimcfly.calcul.heureTouchee
import io.github.auborddulit.mardimcfly.calcul.numeroDeSemaine
import io.github.auborddulit.mardimcfly.calcul.premierJourDeLaSemaine
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

// Tailles de la maquette 02-semaine : la carte commence à 16 des bords ; dedans, les heures
// occupent 38 à gauche, la grille s'arrête à 8 du bord droit et fait 240 de haut.
private val COLONNE_DES_HEURES = 38.dp
private val MARGE_DROITE = 8.dp
private val HAUTEUR_GRILLE = 240.dp

/** Le plus grand nombre de traits « Journée » dessinés sous une date. */
private const val TRAITS_AU_PLUS = 3

// Les semaines sont les pages d'un carrousel sans fin visible : la page 0 est une semaine de 1900.
private val JOUR_ZERO: LocalDate = LocalDate.of(1900, 1, 1)
private const val NOMBRE_DE_SEMAINES = 20_000

private fun pageDe(premierJour: LocalDate, debutDeSemaine: DayOfWeek): Int =
    ChronoUnit.WEEKS.between(premierJourDeLaSemaine(JOUR_ZERO, debutDeSemaine), premierJour).toInt()
        .coerceIn(0, NOMBRE_DE_SEMAINES - 1)

private fun premierJourDeLaPage(page: Int, debutDeSemaine: DayOfWeek): LocalDate =
    premierJourDeLaSemaine(JOUR_ZERO, debutDeSemaine).plusWeeks(page.toLong())

/**
 * L'en-tête des vues Semaine et Mois (maquettes 02 et 03) : « Juin 2026 », la pastille
 * « Aujourd'hui » et la loupe. Le mois est celui du jour choisi. La vue Semaine ajoute le numéro
 * de semaine ([avecNumero]).
 */
@Composable
fun EnTetePeriode(
    jourChoisi: LocalDate,
    debutDeSemaine: DayOfWeek,
    avecNumero: Boolean,
    onAujourdHui: () -> Unit,
    onChercher: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Kit.couleurs
    val ecriture = rememberEcriture()
    val mois = ecriture.enTete(jourChoisi.format(ecriture.moisEtAnnee))
    val moisCourt = ecriture.enTete(jourChoisi.format(ecriture.moisCourtEtAnnee))
    val numero = numeroDeSemaine(premierJourDeLaSemaine(jourChoisi, debutDeSemaine))
    val ditSemaine = stringResource(R.string.dit_semaine, numero)
    val semaineEcrite = stringResource(R.string.semaine_numero, numero)
    val pastilleEcrite = stringResource(R.string.aujourd_hui)

    val styleMois = LocalTextStyle.current.merge(
        TextStyle(fontSize = 26.sp, lineHeight = 34.sp, fontWeight = FontWeight.Medium, letterSpacing = (-0.2).sp, color = c.texte),
    )
    val styleNumero = LocalTextStyle.current.merge(CHIFFRES).merge(TextStyle(fontSize = 14.sp, color = c.texteSecondaire))
    val stylePastille = LocalTextStyle.current.merge(
        TextStyle(fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = c.texteAccentDoux),
    )

    val titre = @Composable { ecrit: String, numeroAussi: Boolean, place: Modifier ->
        Row(
            place.clearAndSetSemantics {
                contentDescription = if (avecNumero) "$mois, $ditSemaine" else mois
                heading()
            },
        ) {
            Text(ecrit, style = styleMois, modifier = Modifier.weight(1f, fill = false).alignByBaseline())
            if (numeroAussi) {
                Spacer(Modifier.width(6.dp))
                Text(semaineEcrite, style = styleNumero, maxLines = 1, softWrap = false, modifier = Modifier.alignByBaseline())
            }
        }
    }
    val pastille = @Composable {
        // La pastille fait 32 de haut ; la zone à toucher en fait 48.
        Box(
            Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(50))
                .clickable(role = Role.Button, onClick = onAujourdHui),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                pastilleEcrite, style = stylePastille, maxLines = 1, softWrap = false,
                modifier = Modifier.background(c.accentDoux, RoundedCornerShape(50)).padding(horizontal = 14.dp, vertical = 7.dp),
            )
        }
    }
    val loupe = @Composable { BoutonRond(KitIcones.Chercher, stringResource(R.string.chercher), onChercher) }

    // « Septembre 2026 » ne tient pas toujours à côté du numéro et de la pastille : le mois s'écrit
    // alors « Sept. 2026 ». Avec un texte agrandi, l'en-tête passe sur deux lignes.
    val mesure = rememberTextMeasurer()
    val densite = LocalDensity.current
    val agrandi = texteAgrandi()
    BoxWithConstraints(modifier.fillMaxWidth().padding(start = 24.dp, end = 16.dp, top = 16.dp, bottom = 12.dp)) {
        val pris = 8.dp + mesure.largeur(pastilleEcrite, stylePastille, densite) + 28.dp + 8.dp + 48.dp +
            if (avecNumero) 6.dp + mesure.largeur(semaineEcrite, styleNumero, densite) else 0.dp
        val ecrit = listOf(mois, moisCourt).firstOrNull { pris + mesure.largeur(it, styleMois, densite) <= maxWidth }
        if (ecrit != null && !agrandi) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                titre(ecrit, avecNumero, Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                pastille()
                Spacer(Modifier.width(8.dp))
                loupe()
            }
        } else {
            Column {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    titre(mois, false, Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    loupe()
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    // Déjà dit avec le mois.
                    if (avecNumero) Text(semaineEcrite, style = styleNumero, modifier = Modifier.padding(end = 12.dp).clearAndSetSemantics { })
                    pastille()
                }
            }
        }
    }
}

/**
 * La vue Semaine (maquettes 02, 23 et 24) : une carte avec les sept jours et une mini-grille de
 * blocs de couleur sans texte, puis la liste du jour choisi. En lecture seule.
 *
 * Un balayage sur la carte change de semaine ; le même jour de la semaine reste choisi.
 * [semaines] : les semaines déjà lues, par leur premier jour ; [onVoirSemaine] demande la lecture
 * de celle qui est à l'écran. [prochain] : le prochain événement après le jour choisi, quand ce
 * jour est vide. [onAppuiLong] reçoit le jour et l'heure touchés, arrondie à 30 minutes.
 */
@Composable
fun VueSemaine(
    jourChoisi: LocalDate,
    aujourdHui: LocalDate,
    debutDeSemaine: DayOfWeek,
    semaines: Map<LocalDate, Semaine>,
    agendas: Map<Long, AgendaAffiche>,
    prochain: LigneAgenda?,
    onJour: (LocalDate) -> Unit,
    onVoirSemaine: (LocalDate) -> Unit,
    onEvenement: (LigneAgenda) -> Unit,
    onAjouter: () -> Unit,
    onAppuiLong: (LocalDate, LocalTime) -> Unit,
    modifier: Modifier = Modifier,
    enHaut: @Composable () -> Unit = {},
) {
    val ecriture = rememberEcriture()
    val premierJourChoisi = premierJourDeLaSemaine(jourChoisi, debutDeSemaine)
    val pages = rememberPagerState(initialPage = pageDe(premierJourChoisi, debutDeSemaine)) { NOMBRE_DE_SEMAINES }
    val jourActuel by rememberUpdatedState(jourChoisi)

    // Le jour choisi change de semaine (« Aujourd'hui », par exemple) : la carte suit.
    LaunchedEffect(premierJourChoisi) {
        val page = pageDe(premierJourChoisi, debutDeSemaine)
        if (pages.currentPage != page) pages.animateScrollToPage(page)
    }
    // La carte a été balayée : le même jour de la semaine est choisi dans la nouvelle semaine.
    LaunchedEffect(pages.settledPage) {
        val premier = premierJourDeLaPage(pages.settledPage, debutDeSemaine)
        val actuel = premierJourDeLaSemaine(jourActuel, debutDeSemaine)
        if (premier != actuel && !pages.isScrollInProgress) {
            onJour(premier.plusDays(ChronoUnit.DAYS.between(actuel, jourActuel)))
        }
    }
    LaunchedEffect(pages.currentPage) { onVoirSemaine(premierJourDeLaPage(pages.currentPage, debutDeSemaine)) }

    // La place sous la liste laisse le bouton « + Ajouter » ne rien cacher.
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 88.dp)) {
        enHaut()
        HorizontalPager(pages, beyondViewportPageCount = 1) { page ->
            val premier = premierJourDeLaPage(page, debutDeSemaine)
            CarteSemaine(
                premierJour = premier,
                semaine = semaines[premier],
                jourChoisi = jourChoisi,
                aujourdHui = aujourdHui,
                agendas = agendas,
                ecriture = ecriture,
                onJour = onJour,
                onAppuiLong = onAppuiLong,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        val lu = semaines[premierJourChoisi]?.jour(jourChoisi)
        JourChoisi(
            jour = jourChoisi,
            lignes = lu?.lignes,
            minutes = lu?.minutes ?: 0,
            passe = jourChoisi < aujourdHui,
            agendas = agendas,
            prochain = prochain,
            ecriture = ecriture,
            onEvenement = onEvenement,
            onAjouter = onAjouter,
        )
    }
}

/** La carte d'une semaine : les sept dates, les traits « Journée », puis la mini-grille. */
@Composable
private fun CarteSemaine(
    premierJour: LocalDate,
    semaine: Semaine?,
    jourChoisi: LocalDate,
    aujourdHui: LocalDate,
    agendas: Map<Long, AgendaAffiche>,
    ecriture: Ecriture,
    onJour: (LocalDate) -> Unit,
    onAppuiLong: (LocalDate, LocalTime) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Kit.couleurs
    val jours = (0L..6L).map { premierJour.plusDays(it) }
    val heures = semaine?.heures ?: PlageHoraire(GRILLE_DEBUT, GRILLE_FIN)
    // La couleur d'un agenda : l'accent du kit où il est rangé.
    val couleurs = agendas.mapValues { couleurDe(it.value) }
    val couleurInconnue = c.texteAttenue

    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.carte)) {
        // Les sept dates. Chacune est un bouton, décrit en entier pour le lecteur d'écran.
        BoxWithConstraints(Modifier.fillMaxWidth().padding(start = COLONNE_DES_HEURES, end = MARGE_DROITE)) {
          val nomDuJour = nomsDesJours(jours, maxWidth / 7, ecriture)
          Row(Modifier.fillMaxWidth()) {
            jours.forEach { jour ->
                val lu = semaine?.jour(jour)
                DateDeSemaine(
                    nom = jour.format(nomDuJour),
                    jour = jour,
                    lu = lu,
                    choisi = jour == jourChoisi,
                    aujourdHui = jour == aujourdHui,
                    traits = lu?.journees.orEmpty().take(TRAITS_AU_PLUS).map { couleurs[it.idAgenda] ?: couleurInconnue },
                    ecriture = ecriture,
                    onClick = { onJour(jour) },
                    modifier = Modifier.weight(1f),
                )
            }
          }
        }
        Row(Modifier.fillMaxWidth().height(HAUTEUR_GRILLE)) {
            EtiquettesDesHeures(heures, ecriture)
            Grille(
                jours = jours,
                semaine = semaine,
                heures = heures,
                rangChoisi = jours.indexOf(jourChoisi),
                couleurDe = { couleurs[it] ?: couleurInconnue },
                onJour = onJour,
                onAppuiLong = onAppuiLong,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            Spacer(Modifier.width(MARGE_DROITE))
        }
        Spacer(Modifier.height(12.dp))
    }
}

/**
 * Ce que le lecteur d'écran dit d'un jour des vues Semaine et Mois : « mercredi 17 juin,
 * aujourd'hui, 4 événements ». [nombre] est absent tant que la période n'est pas lue.
 */
@Composable
internal fun decrireLeJour(jour: LocalDate, aujourdHui: Boolean, nombre: Int?, ecriture: Ecriture): String =
    listOfNotNull(
        jour.format(ecriture.jourEtMois),
        if (aujourdHui) stringResource(R.string.dit_aujourd_hui) else null,
        when (nombre) {
            null -> null
            0 -> stringResource(R.string.dit_rien_de_prevu)
            else -> pluralStringResource(R.plurals.dit_evenements, nombre, nombre)
        },
    ).joinToString(", ")

/** Comment écrire les noms des [jours] dans des colonnes de cette [largeur] : « mer. », ou « M » si l'un d'eux n'y tient pas. */
@Composable
internal fun nomsDesJours(jours: List<LocalDate>, largeur: Dp, ecriture: Ecriture): DateTimeFormatter {
    val mesure = rememberTextMeasurer()
    val style = LocalTextStyle.current.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold)
    val densite = LocalDensity.current
    val tient = jours.all { mesure.largeur(it.format(ecriture.jourCourt), style, densite) + 3.dp <= largeur }
    return if (tient) ecriture.jourCourt else ecriture.jourInitiale
}

/** « mer. » et « 17 » au-dessus d'une colonne, avec un trait de couleur par événement « Journée ». */
@Composable
private fun DateDeSemaine(
    nom: String,
    jour: LocalDate,
    lu: JourSemaine?,
    choisi: Boolean,
    aujourdHui: Boolean,
    traits: List<Color>,
    ecriture: Ecriture,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Kit.couleurs
    val dit = decrireLeJour(jour, aujourdHui, lu?.lignes?.size, ecriture)
    Column(
        modifier.clickable(role = Role.Button, onClick = onClick)
            .clearAndSetSemantics { contentDescription = dit; selected = choisi }
            .padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            nom, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 1, softWrap = false,
            fontWeight = if (aujourdHui) FontWeight.Bold else FontWeight.Normal,
            color = if (aujourdHui) c.accent else c.texteSecondaire,
        )
        Spacer(Modifier.height(5.dp))
        Box(
            Modifier.size(suivreLeTexte(30.dp, 17.sp)).then(if (aujourdHui) Modifier.clip(CircleShape).background(c.accent) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                jour.dayOfMonth.toString(), fontSize = 17.sp, maxLines = 1, softWrap = false, style = CHIFFRES,
                fontWeight = if (aujourdHui) FontWeight.Bold else FontWeight.Medium,
                color = if (aujourdHui) c.surAccent else c.texte,
            )
        }
        Spacer(Modifier.height(2.dp))
        // Les traits « Journée » se partagent la largeur de la colonne, à 4 des bords.
        Row(Modifier.fillMaxWidth().height(5.dp).padding(horizontal = 4.dp)) {
            traits.forEachIndexed { rang, couleur ->
                if (rang > 0) Spacer(Modifier.width(2.dp))
                Box(Modifier.weight(1f).fillMaxHeight().background(couleur, RoundedCornerShape(50)))
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** « 8:00 », « 10:00 »… à gauche de la grille, une étiquette toutes les deux heures. */
@Composable
private fun EtiquettesDesHeures(heures: PlageHoraire, ecriture: Ecriture) {
    val c = Kit.couleurs
    val parHeure = HAUTEUR_GRILLE / heures.heures
    // Avec un texte très agrandi et une grille étirée, une étiquette sur deux suffit.
    val pas = if (parHeure * 2 < 15.dp * LocalDensity.current.fontScale) 4 else 2
    // « 18:00 » s'écrit « 18 » quand le texte est trop grand pour la colonne.
    val style = LocalTextStyle.current.merge(CHIFFRES).copy(fontSize = 12.sp, fontWeight = FontWeight.Medium)
    val tient = rememberTextMeasurer().largeur(LocalTime.of(22, 0).format(ecriture.heureDeGrille), style, LocalDensity.current) + 4.dp <= COLONNE_DES_HEURES
    val format = if (tient) ecriture.heureDeGrille else ecriture.heureDeGrilleCourte
    Box(Modifier.width(COLONNE_DES_HEURES).fillMaxHeight().clearAndSetSemantics { }) {
        for (heure in heures.debut until heures.fin step pas) {
            Text(
                LocalTime.of(heure, 0).format(format), fontSize = 12.sp, lineHeight = 14.sp,
                fontWeight = FontWeight.Medium, color = c.texteSecondaire, style = CHIFFRES,
                maxLines = 1, softWrap = false, textAlign = TextAlign.End,
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 4.dp)
                    .offset(y = parHeure * (heure - heures.debut) - 7.dp),
            )
        }
    }
}

/**
 * La mini-grille : un trait toutes les deux heures, une colonne par jour, la colonne du jour
 * choisi teintée et entourée, et un bloc de couleur sans texte par événement. Les blocs ne
 * disent rien que la liste du jour ne dise en texte : le lecteur d'écran les ignore.
 */
@Composable
private fun Grille(
    jours: List<LocalDate>,
    semaine: Semaine?,
    heures: PlageHoraire,
    rangChoisi: Int,
    couleurDe: (Long) -> Color,
    onJour: (LocalDate) -> Unit,
    onAppuiLong: (LocalDate, LocalTime) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Kit.couleurs
    val toucher by rememberUpdatedState(onJour)
    val appuyerLongtemps by rememberUpdatedState(onAppuiLong)
    Canvas(
        modifier.pointerInput(jours, heures) {
            fun jourEn(x: Float) = jours[(x / (size.width / 7f)).toInt().coerceIn(0, 6)]
            detectTapGestures(
                onTap = { toucher(jourEn(it.x)) },
                onLongPress = { appuyerLongtemps(jourEn(it.x), heures.heureTouchee(it.y / size.height)) },
            )
        },
    ) {
        val colonne = size.width / 7f
        val parMinute = size.height / (heures.heures * 60f)
        val trait = 1.dp.toPx()

        // Un trait horizontal toutes les deux heures, un trait vertical entre les jours.
        for (heure in heures.debut until heures.fin step 2) {
            val y = (heure - heures.debut) * 60 * parMinute
            drawLine(c.separateur, Offset(0f, y), Offset(size.width, y), trait)
        }
        for (rang in 0..7) {
            val x = rang * colonne
            drawLine(c.separateur, Offset(x, 0f), Offset(x, size.height), trait)
        }

        // La colonne du jour choisi : teintée, puis entourée par-dessus les blocs.
        val rayon = CornerRadius(7.dp.toPx())
        val bord = 2.dp.toPx()
        if (rangChoisi >= 0) {
            drawRoundRect(c.accentDoux, Offset(rangChoisi * colonne, 0f), Size(colonne, size.height), rayon)
        }

        // Les blocs : à 5 du bord gauche de la colonne et 4 du bord droit, 2 entre deux blocs voisins.
        val gauche = 5.dp.toPx()
        val largeur = colonne - 9.dp.toPx()
        val entre = 2.dp.toPx()
        val coin = CornerRadius(4.dp.toPx())
        jours.forEachIndexed { rang, jour ->
            semaine?.jour(jour)?.blocs?.forEach { bloc ->
                val part = (largeur - (bloc.colonnes - 1) * entre) / bloc.colonnes
                val x = rang * colonne + gauche + bloc.colonne * (part + entre)
                // Seule la partie du bloc qui tombe dans les heures de la grille est dessinée.
                val debut = maxOf(bloc.debut, heures.debut * 60)
                val fin = minOf(bloc.fin, heures.fin * 60)
                if (fin <= debut) return@forEach
                val y = (debut - heures.debut * 60) * parMinute
                val hauteur = maxOf((fin - debut) * parMinute - trait, 4.dp.toPx())
                drawRoundRect(couleurDe(bloc.occurrence.idAgenda), Offset(x, y), Size(part, hauteur), coin)
            }
        }

        if (rangChoisi >= 0) {
            drawRoundRect(
                c.accent, Offset(rangChoisi * colonne + bord / 2, bord / 2),
                Size(colonne - bord, size.height - bord), rayon, style = Stroke(bord),
            )
        }
    }
}

/**
 * Sous la carte des vues Semaine et Mois : « Mercredi 17 juin · 4 événements · 3 h 30 », puis la
 * liste du jour choisi. Un jour sans événement (maquettes 24 et 25) : « Rien de prévu ce
 * jour-là. », le prochain événement s'il y en a un, et le bouton « Ajouter un événement ».
 *
 * [lignes] est absent tant que la période n'est pas lue. [minutes] : le temps occupé, écrit après
 * le nombre d'événements dans la vue Semaine ; la vue Mois ne l'écrit pas et donne 0.
 */
@Composable
internal fun JourChoisi(
    jour: LocalDate,
    lignes: List<LigneAgenda>?,
    minutes: Int,
    passe: Boolean,
    agendas: Map<Long, AgendaAffiche>,
    prochain: LigneAgenda?,
    ecriture: Ecriture,
    onEvenement: (LigneAgenda) -> Unit,
    onAjouter: () -> Unit,
) {
    val c = Kit.couleurs
    val nombre = lignes?.size ?: 0
    val resume = listOfNotNull(
        ecriture.enTete(jour.format(ecriture.jourEtMois)),
        if (nombre > 0) pluralStringResource(R.plurals.dit_evenements, nombre, nombre) else null,
        if (minutes > 0) ecrireDuree(minutes.toLong()) else null,
    ).joinToString(" · ")
    Text(
        resume, fontSize = 14.sp, lineHeight = 18.sp, color = c.texteSecondaire,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 3.dp).semantics { heading() },
    )
    if (lignes == null) return // La période n'est pas encore lue : rien à affirmer sur ce jour.

    if (nombre > 0) {
        lignes.forEach { ligne ->
            LigneDeSemaine(ligne, agendas, passe, ecriture, onEvenement)
        }
        return
    }

    Text(
        stringResource(R.string.rien_de_prevu_ce_jour), fontSize = 17.sp, lineHeight = 24.sp, color = c.texte,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 23.dp),
    )
    if (prochain != null) {
        Text(
            stringResource(R.string.prochain_evenement).uppercase(ecriture.langue), fontSize = 12.sp, lineHeight = 16.sp,
            fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp, color = c.texteSecondaire,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 22.dp, bottom = 10.dp).semantics { heading() },
        )
        LigneDeSemaine(
            prochain, agendas, passe = false, ecriture, onEvenement,
            detailImpose = ecriture.enTete(prochain.jour.format(ecriture.jourEtMois)),
        )
    }
    BoutonSecondaire(
        stringResource(R.string.ajouter_un_evenement), onClick = onAjouter, icone = KitIcones.Ajouter,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = if (prochain != null) 20.dp else 28.dp),
    )
}

/** La ligne d'événement de la vue Agenda, aux tailles de la maquette 02 : 58 de haut, à 10 du bord. */
@Composable
private fun LigneDeSemaine(
    ligne: LigneAgenda,
    agendas: Map<Long, AgendaAffiche>,
    passe: Boolean,
    ecriture: Ecriture,
    onEvenement: (LigneAgenda) -> Unit,
    detailImpose: String? = null,
) {
    LigneEvenement(
        ligne, agendas[ligne.occurrence.idAgenda], passe, ecriture, onEvenement,
        retrait = RETRAIT_DE_LA_LISTE, hauteur = 58.dp, marge = 5.dp, detailImpose = detailImpose,
    )
}

private val RETRAIT_DE_LA_LISTE: Dp = 10.dp

package io.github.auborddulit.mardimcfly.ecran

import android.view.View
import android.view.ViewGroup
import android.view.inspector.WindowInspector
import androidx.compose.ui.Modifier
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.node.SemanticsModifierNode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsConfiguration
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextLayoutResult
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Assert.assertEquals
import org.robolectric.RuntimeEnvironment

/*
 * Ce que chaque écran doit respecter (guide de style, § 11), contrôlé à chaque image dessinée :
 * - tout ce qui se touche a un nom pour le lecteur d'écran, et fait au moins 48 dp ;
 * - quand le texte est agrandi au maximum (200 %), aucun texte n'est coupé.
 */

/** Dessine l'écran tel qu'il est, boîtes comprises, puis le contrôle. Les images agrandies vont dans captures-200/. */
@OptIn(ExperimentalRoborazziApi::class)
internal fun photographier(nom: String) {
    val agrandi = RuntimeEnvironment.getFontScale() > 1f
    captureScreenRoboImage("build/${if (agrandi) "captures-200" else "captures"}/$nom.png")
    assertEquals("$nom : pour le lecteur d'écran", emptyList<String>(), defautsPourLeLecteur())
    if (agrandi) assertEquals("$nom : textes coupés", emptyList<String>(), textesCoupes())
}

private fun ecrans(): List<RootForTest> {
    val trouves = ArrayList<RootForTest>()
    fun chercher(vue: View) {
        if (vue is RootForTest) trouves.add(vue)
        if (vue is ViewGroup) for (i in 0 until vue.childCount) chercher(vue.getChildAt(i))
    }
    WindowInspector.getGlobalWindowViews().forEach(::chercher)
    check(trouves.isNotEmpty()) { "aucun écran à contrôler" }
    return trouves
}

/** Ce qui se touche sans avoir de nom, ou sur moins de 48 dp. */
internal fun defautsPourLeLecteur(): List<String> {
    val defauts = ArrayList<String>()
    for (ecran in ecrans()) {
        val cote = with(ecran.density) { 48 * density } - 0.5f
        fun voir(noeud: SemanticsNode) {
            val dit = noeud.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() +
                noeud.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
            val seTouche = SemanticsActions.OnClick in noeud.config && SemanticsProperties.Disabled !in noeud.config
            // Un lien dans un texte (une note) est dit par ce texte. Ce qui dépasse de l'écran sera contrôlé là où on le voit.
            val lien = noeud.config.any { it.key.name == "LinkTestMarker" }
            val entier = noeud.boundsInRoot.run { width + 0.5f >= noeud.size.width && height + 0.5f >= noeud.size.height && width > 0 }
            if (seTouche && !lien && entier && noeud.layoutInfo.isPlaced) {
                val nom = dit.joinToString(" ").trim()
                val zone = noeud.touchBoundsInRoot
                if (nom.isEmpty()) defauts.add("sans nom, en $zone")
                if (zone.width < cote || zone.height < cote) defauts.add("« $nom » : ${zone.width} × ${zone.height}")
            }
            noeud.children.forEach(::voir)
        }
        voir(ecran.semanticsOwner.rootSemanticsNode)
    }
    return defauts
}

/**
 * Les textes coupés ou finis par « … », y compris ceux que le lecteur d'écran ignore : on parcourt
 * donc les textes dessinés eux-mêmes, par des chemins internes de Compose.
 */
internal fun textesCoupes(): List<String> {
    val coupes = ArrayList<String>()
    fun lire(objet: Any, debut: String): Any? =
        objet.javaClass.methods.first { (it.name == debut || debut.endsWith('$') && it.name.startsWith(debut)) && it.parameterCount == 0 }.invoke(objet)

    fun voir(noeud: Any) {
        if (lire(noeud, "isPlaced") != true) return
        var maillon = lire(lire(noeud, "getNodes$")!!, "getHead$") as Modifier.Node?
        while (maillon != null) {
            if (maillon is SemanticsModifierNode) {
                val config = SemanticsConfiguration()
                // Les vieux modificateurs de Compose passent pour parlants sans l'être.
                try {
                    with(maillon) { config.applySemantics() }
                } catch (_: ClassCastException) {
                }
                val textes = ArrayList<TextLayoutResult>()
                config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(textes)
                for (t in textes) {
                    // Un point de tolérance pour les arrondis.
                    val coupe = t.multiParagraph.didExceedMaxLines || (0 until t.lineCount).any {
                        t.isLineEllipsized(it) || t.getLineRight(it) - t.getLineLeft(it) > t.size.width + 1 || t.getLineBottom(it) > t.size.height + 1
                    }
                    if (coupe) coupes.add("« ${t.layoutInput.text.text} »")
                }
            }
            maillon = lire(maillon, "getChild$") as Modifier.Node?
        }
        (lire(noeud, "getChildren$") as List<*>).forEach { voir(it!!) }
    }
    for (ecran in ecrans()) voir(lire(ecran, "getRoot")!!)
    return coupes
}

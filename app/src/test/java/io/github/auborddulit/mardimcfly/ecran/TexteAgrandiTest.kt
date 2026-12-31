package io.github.auborddulit.mardimcfly.ecran

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import io.github.auborddulit.kit.Accent
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.KitTheme
import io.github.auborddulit.kit.ModeTheme
import org.junit.Rule
import org.robolectric.annotation.Config

/*
 * Tous les écrans, avec le texte du téléphone agrandi au maximum : les mêmes essais, refaits à
 * 200 %. Chaque image est contrôlée (Controles.kt) : aucun texte coupé, tout se touche et se nomme.
 */

/** Les écrans de [CapturesTest], un par un dans le même essai. */
abstract class CapturesControlees : CapturesTest() {
    @get:Rule val ecran = createComposeRule()
    private var montre by mutableStateOf<Triple<Int, Boolean, @Composable () -> Unit>?>(null)
    private var pose = false

    override fun capturer(nom: String, sombre: Boolean, contenu: @Composable () -> Unit) {
        montre = Triple((montre?.first ?: 0) + 1, sombre, contenu)
        if (!pose) {
            pose = true
            ecran.setContent {
                montre?.let { (rang, sombre, contenu) ->
                    key(rang) {
                        KitTheme(mode = if (sombre) ModeTheme.SOMBRE else ModeTheme.CLAIR, accent = Accent.SARCELLE) {
                            Box(Modifier.fillMaxSize().background(Kit.couleurs.fond)) { contenu() }
                        }
                    }
                }
            }
        }
        ecran.waitForIdle()
        photographier("$dossier$nom-${if (sombre) "sombre" else "clair"}")
    }

    protected open val dossier = ""
}

@Config(fontScale = 2f) class CapturesAgrandiesTest : CapturesControlees()
@Config(fontScale = 2f) class EcranFormulaireAgrandiTest : EcranFormulaireTest()
@Config(fontScale = 2f) class EcranRepetitionAgrandiTest : EcranRepetitionTest()
@Config(fontScale = 2f) class EcranDetailAgrandiTest : EcranDetailTest()
@Config(fontScale = 2f) class EcransDesReglagesAgrandisTest : EcransDesReglagesTest()

/** À la taille normale, sur un téléphone plus étroit (360 dp, ou un Pixel dont l'affichage est agrandi). */
@Config(qualifiers = "fr-rFR-w360dp-h740dp-mdpi")
class CapturesEtroitesTest : CapturesControlees() {
    override val dossier = "etroit/"
}

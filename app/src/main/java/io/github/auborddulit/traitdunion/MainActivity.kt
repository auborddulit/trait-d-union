package io.github.auborddulit.traitdunion

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import io.github.auborddulit.kit.Accent
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.KitTheme
import io.github.auborddulit.kit.ModeTheme

/** Les écrans de l'appli. L'accueil est toujours en bas de la pile. */
enum class Ecran { ACCUEIL, REGLAGES, A_PROPOS, QUOI_DE_NEUF }

/**
 * Trait d'Union est d'abord un pack d'icônes : les lanceurs lisent directement ses ressources
 * (appfilter.xml et les dessins). Cette activité montre seulement les icônes et le mode d'emploi.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val reglages = Reglages(this)
        setContent {
            var mode by remember { mutableStateOf(reglages.mode) }
            var accent by remember { mutableStateOf(reglages.accent) }
            KitTheme(mode = mode, accent = accent) {
                App(
                    mode = mode,
                    onMode = { mode = it; reglages.mode = it },
                    accent = accent,
                    onAccent = { accent = it; reglages.accent = it },
                )
            }
        }
    }
}

@Composable
private fun App(mode: ModeTheme, onMode: (ModeTheme) -> Unit, accent: Accent, onAccent: (Accent) -> Unit) {
    // Gardée quand Android recrée l'écran (changement de langue, rotation).
    val pile = rememberSaveable(
        saver = listSaver<SnapshotStateList<Ecran>, String>(
            save = { liste -> liste.map { it.name } },
            restore = { noms -> mutableStateListOf(*noms.map { Ecran.valueOf(it) }.toTypedArray()) },
        ),
    ) { mutableStateListOf(Ecran.ACCUEIL) }
    val ouvrir: (Ecran) -> Unit = { pile.add(it) }
    val retour: () -> Unit = { if (pile.size > 1) pile.removeAt(pile.lastIndex) }
    BackHandler(enabled = pile.size > 1, onBack = retour)

    Box(Modifier.fillMaxSize().background(Kit.couleurs.fond).windowInsetsPadding(WindowInsets.safeDrawing)) {
        when (pile.last()) {
            Ecran.ACCUEIL -> EcranAccueil(onReglages = { ouvrir(Ecran.REGLAGES) })
            Ecran.REGLAGES -> EcranReglages(mode, onMode, accent, onAccent, onAPropos = { ouvrir(Ecran.A_PROPOS) }, onRetour = retour)
            Ecran.A_PROPOS -> EcranAPropos(onQuoiDeNeuf = { ouvrir(Ecran.QUOI_DE_NEUF) }, onRetour = retour)
            Ecran.QUOI_DE_NEUF -> EcranQuoiDeNeuf(onRetour = retour)
        }
    }
}

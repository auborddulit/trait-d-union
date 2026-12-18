package io.github.auborddulit.traitdunion

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.auborddulit.kit.Accent
import io.github.auborddulit.kit.Aide
import io.github.auborddulit.kit.Carte
import io.github.auborddulit.kit.EnTeteAccueil
import io.github.auborddulit.kit.EnTeteSecondaire
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.LigneReglage
import io.github.auborddulit.kit.ModeTheme
import io.github.auborddulit.kit.Outfit
import io.github.auborddulit.kit.PiedDeVersion
import io.github.auborddulit.kit.SectionApparence
import io.github.auborddulit.kit.Selecteur
import io.github.auborddulit.kit.Separateur
import io.github.auborddulit.kit.TitreSection
import io.github.auborddulit.kit.base.R as KitR

private const val DEPOT = "https://github.com/auborddulit/trait-d-union"

/** Une icône du pack : le dessin (fabriqué par outils/generer.py) et le nom de l'app. */
private data class Icone(val dessin: Int, val nom: String)

/** Les icônes d'une liste fabriquée par outils/generer.py : [tableauNoms] et [tableauDessins] vont ensemble. */
private fun iconesDuPack(context: Context, tableauNoms: Int, tableauDessins: Int): List<Icone> {
    val res = context.resources
    val noms = res.getStringArray(tableauNoms)
    val dessins = res.obtainTypedArray(tableauDessins)
    try {
        return noms.indices.map { Icone(dessins.getResourceId(it, 0), noms[it]) }
    } finally {
        dessins.recycle()
    }
}

private fun versionDeLAppli(context: Context): String {
    val pm = context.packageManager
    val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        pm.getPackageInfo(context.packageName, 0)
    }
    return info.versionName.orEmpty()
}

private fun ouvrirLien(context: Context, adresse: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(adresse))) }
}

@Composable
private fun Defilant(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
    ) { content() }
}

// ----- Accueil

@Composable
fun EcranAccueil(onReglages: () -> Unit) {
    val context = LocalContext.current
    val c = Kit.couleurs
    val icones = remember { iconesDuPack(context, R.array.tdu_noms, R.array.tdu_dessins) }
    val autres = remember { iconesDuPack(context, R.array.tdu_autres_noms, R.array.tdu_autres_dessins) }
    Column(Modifier.fillMaxSize()) {
        EnTeteAccueil(
            icone = painterResource(R.drawable.ic_trait),
            debutNom = stringResource(R.string.nom_debut),
            finNom = stringResource(R.string.nom_fin),
            onReglages = onReglages,
        )
        Defilant {
            Text(
                stringResource(R.string.intro), style = MaterialTheme.typography.bodyMedium, color = c.texteSecondaire,
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 16.dp),
            )
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.accentDoux).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    stringResource(R.string.mode_emploi_titre), style = MaterialTheme.typography.titleMedium,
                    color = c.texteAccentDoux, modifier = Modifier.semantics { heading() },
                )
                Text(stringResource(R.string.mode_emploi_texte), style = MaterialTheme.typography.bodyMedium, color = c.texteAccentDoux)
            }
            TitreSection(pluralStringResource(R.plurals.nombre_icones, icones.size, icones.size))
            GrilleIcones(icones)
            if (autres.isNotEmpty()) {
                TitreSection(pluralStringResource(R.plurals.autres_icones_titre, autres.size, autres.size))
                Text(
                    stringResource(R.string.autres_icones_texte), style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire,
                    modifier = Modifier.padding(start = 10.dp, end = 10.dp, bottom = 8.dp),
                )
                GrilleIcones(autres)
            }
            Text(
                stringResource(R.string.nouvelles_apps), style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp, horizontal = 16.dp),
            )
        }
    }
}

@Composable
private fun GrilleIcones(icones: List<Icone>) {
    Carte(espacement = 8.dp) {
        icones.chunked(4).forEach { rangee ->
            Row(Modifier.fillMaxWidth()) {
                rangee.forEach { CaseIcone(it, Modifier.weight(1f)) }
                repeat(4 - rangee.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun CaseIcone(icone: Icone, modifier: Modifier) {
    val c = Kit.couleurs
    Column(modifier.padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        // Le nom est lu par le lecteur d'écran : l'image n'a pas besoin de description.
        Icon(painterResource(icone.dessin), contentDescription = null, tint = c.texte, modifier = Modifier.size(52.dp))
        Spacer(Modifier.height(6.dp))
        Text(
            icone.nom, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Normal, color = c.texte,
            textAlign = TextAlign.Center, maxLines = 2, modifier = Modifier.padding(horizontal = 2.dp),
        )
    }
}

// ----- Réglages

@Composable
fun EcranReglages(
    mode: ModeTheme,
    onMode: (ModeTheme) -> Unit,
    accent: Accent,
    onAccent: (Accent) -> Unit,
    onAPropos: () -> Unit,
    onRetour: () -> Unit,
) {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize()) {
        EnTeteSecondaire(stringResource(KitR.string.kit_reglages), onRetour)
        Defilant {
            // Trait d'Union n'a pas de réglage à lui : on commence par l'apparence (guide de style, § 7).
            SectionApparence(mode, onMode, accent, onAccent)
            if (choixLangueDisponible) {
                var langue by remember { mutableStateOf(langueActuelle(context)) }
                TitreSection(stringResource(KitR.string.kit_section_langue))
                Carte {
                    Selecteur(
                        listOf(
                            Langue.SYSTEME to stringResource(KitR.string.kit_langue_systeme),
                            Langue.FRANCAIS to stringResource(R.string.langue_francais),
                            Langue.ANGLAIS to stringResource(R.string.langue_anglais),
                        ),
                        langue,
                        { langue = it; choisirLangue(context, it) },
                    )
                    Aide(stringResource(R.string.langue_aide))
                }
            }
            TitreSection(stringResource(KitR.string.kit_section_l_appli))
            Carte(interieur = androidx.compose.foundation.layout.PaddingValues(0.dp), espacement = 0.dp) {
                LigneReglage(stringResource(KitR.string.kit_a_propos), onClick = onAPropos)
            }
            PiedDeVersion(stringResource(R.string.pied_version, versionDeLAppli(context)))
        }
    }
}

// ----- À propos

@Composable
fun EcranAPropos(onQuoiDeNeuf: () -> Unit, onRetour: () -> Unit) {
    val context = LocalContext.current
    val c = Kit.couleurs
    var bibliotheques by rememberSaveable { mutableStateOf(false) }
    val sansMarge = androidx.compose.foundation.layout.PaddingValues(0.dp)
    Column(Modifier.fillMaxSize()) {
        EnTeteSecondaire(stringResource(KitR.string.kit_a_propos), onRetour)
        Defilant {
            Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(painterResource(R.drawable.ic_trait), contentDescription = null, tint = c.texte, modifier = Modifier.size(64.dp))
                Spacer(Modifier.height(8.dp))
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontFamily = Outfit, fontWeight = FontWeight.Light, color = c.texteSecondaire)) {
                            append(stringResource(R.string.nom_debut))
                        }
                        withStyle(SpanStyle(fontFamily = Outfit, fontWeight = FontWeight.Bold, color = c.accent)) {
                            append(stringResource(R.string.nom_fin))
                        }
                    },
                    fontSize = 28.sp,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    stringResource(R.string.signature), style = MaterialTheme.typography.bodyMedium,
                    fontStyle = FontStyle.Italic, color = c.texteSecondaire, textAlign = TextAlign.Center,
                )
            }
            Carte(interieur = sansMarge, espacement = 0.dp) {
                LigneReglage(stringResource(KitR.string.kit_version), valeur = versionDeLAppli(context))
                Separateur()
                LigneReglage(stringResource(KitR.string.kit_quoi_de_neuf), onClick = onQuoiDeNeuf)
            }
            TitreSection(stringResource(KitR.string.kit_envoi_internet))
            Carte {
                Text(stringResource(KitR.string.kit_rien_envoye), style = MaterialTheme.typography.bodyLarge, color = c.texte)
            }
            Spacer(Modifier.height(16.dp))
            Carte(interieur = sansMarge, espacement = 0.dp) {
                LigneReglage(stringResource(R.string.licence_code), valeur = "GPL-3.0", onClick = { ouvrirLien(context, "$DEPOT/blob/main/LICENSE") })
                Separateur()
                LigneReglage(
                    stringResource(R.string.licence_icones), valeur = "CC BY-SA 4.0",
                    onClick = { ouvrirLien(context, "$DEPOT/blob/main/LICENCE-ICONES.md") },
                )
                Separateur()
                LigneReglage(stringResource(KitR.string.kit_code_source), valeur = "GitHub", onClick = { ouvrirLien(context, DEPOT) })
                Separateur()
                LigneReglage(stringResource(KitR.string.kit_auteur), valeur = "auborddulit")
                Separateur()
                LigneReglage(stringResource(KitR.string.kit_bibliotheques), valeur = "3", onClick = { bibliotheques = !bibliotheques })
                if (bibliotheques) {
                    Separateur()
                    LigneReglage(stringResource(R.string.lib_kit), valeur = "MIT")
                    LigneReglage(stringResource(R.string.lib_compose), valeur = "Apache-2.0")
                    LigneReglage(stringResource(R.string.lib_outfit), valeur = "OFL-1.1")
                }
            }
            Text(
                stringResource(R.string.credit_arcticons), style = MaterialTheme.typography.labelSmall, color = c.texteSecondaire,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
            )
        }
    }
}

// ----- Quoi de neuf

/** Le journal des changements (CHANGELOG.md, copié dans l'appli), dans la langue de l'appli. */
private fun journal(context: Context): List<Pair<String, String>>? {
    val texte = runCatching { context.assets.open("CHANGELOG.md").bufferedReader().readText() }.getOrNull() ?: return null
    val francais = context.resources.configuration.locales[0].language == "fr"
    val voulue = if (francais) "### Français" else "### English"
    val versions = mutableListOf<Pair<String, String>>()
    var titre: String? = null
    var garder = false
    val lignes = StringBuilder()
    fun finir() {
        titre?.let { versions.add(it to lignes.toString().trim()) }
        lignes.clear()
    }
    texte.lines().forEach { ligne ->
        when {
            ligne.startsWith("## ") -> { finir(); titre = ligne.removePrefix("## ").trim(); garder = false }
            ligne.startsWith("### ") -> garder = ligne.trim() == voulue
            garder && titre != null -> lignes.appendLine(ligne.replace(Regex("^- "), "• "))
        }
    }
    finir()
    return versions
}

@Composable
fun EcranQuoiDeNeuf(onRetour: () -> Unit) {
    val context = LocalContext.current
    val c = Kit.couleurs
    val versions = remember { journal(context) }
    Column(Modifier.fillMaxSize()) {
        EnTeteSecondaire(stringResource(KitR.string.kit_quoi_de_neuf), onRetour)
        Defilant {
            if (versions == null) {
                Aide(stringResource(R.string.journal_absent))
            } else {
                versions.forEach { (titre, texte) ->
                    TitreSection(titre)
                    Carte { Text(texte, style = MaterialTheme.typography.bodyMedium, color = c.texte) }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

package io.github.auborddulit.traitdunion

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import io.github.auborddulit.kit.Accent
import io.github.auborddulit.kit.ModeTheme

/** Choix enregistrés sur le téléphone : thème et couleur d'accent. La langue, c'est le téléphone qui la garde. */
class Reglages(context: Context) {
    private val prefs = context.getSharedPreferences("reglages", Context.MODE_PRIVATE)

    var mode: ModeTheme
        get() = ModeTheme.depuisCle(prefs.getString("theme", null))
        set(v) = prefs.edit().putString("theme", v.cle).apply()

    var accent: Accent
        get() = Accent.depuisCle(prefs.getString("accent", null))
        set(v) = prefs.edit().putString("accent", v.cle).apply()
}

/** Langue de l'appli : Système (celle du téléphone), français ou anglais. */
enum class Langue(val etiquette: String) { SYSTEME(""), FRANCAIS("fr"), ANGLAIS("en") }

/** Le choix de la langue par appli existe à partir d'Android 13. */
val choixLangueDisponible: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

fun langueActuelle(context: Context): Langue {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return Langue.SYSTEME
    val locales = context.getSystemService(LocaleManager::class.java).applicationLocales
    if (locales.isEmpty) return Langue.SYSTEME
    return when (locales[0].language) {
        "fr" -> Langue.FRANCAIS
        "en" -> Langue.ANGLAIS
        else -> Langue.SYSTEME
    }
}

/** Applique la langue tout de suite : Android recrée l'écran dans la nouvelle langue. */
fun choisirLangue(context: Context, langue: Langue) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    context.getSystemService(LocaleManager::class.java).applicationLocales =
        if (langue == Langue.SYSTEME) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(langue.etiquette)
}

<img src="docs/icon.png" alt="" width="96" align="right">

# Mister Trait

Un pack d'icônes au trait pour mes apps Android, dans le style [Arcticons](https://github.com/Arcticons-Team/Arcticons), **sans Google et sans compte**.

*J'ai pitié des icônes en couleur.*

Anciennement Trait d'Union.

## Ce qu'elle fait

- Elle donne une icône au trait blanc à mes apps : Dirty Hurry, Task Norris, Data Vador, Paillasson, Inspector Widget, Gust Busters, Hannibal Lecteur, The French Tchou, Harry Popote, All Your Tank, MailGyver, Mairie Poppins, Indiana Notes, Magnum P.A., Mardi McFly, John McClean et Scanface.
- Pour Mardi McFly, le calendrier, elle a aussi **une icône par jour du mois** : un lanceur qui sait s'en servir affiche le jour, « 30 » le 30. Paillasson ne le fait pas encore : il montre l'icône fixe, « 88 ».
- Elle se marie avec Arcticons : dans Paillasson, choisis Arcticons comme pack d'icônes et Mister Trait comme **pack d'appoint**. Les apps absentes d'Arcticons prennent alors l'icône de Mister Trait.
- **Mister Trait noir** : les mêmes icônes au trait noir, pour un fond d'écran clair. C'est une app à part, à installer à la place de la première ou à côté.
- Elle marche aussi seule, avec n'importe quel lanceur qui lit les packs d'icônes (format ADW / Nova).

<p><img src="docs/apercu.png" width="420" alt="Écran d'accueil de Mister Trait, en clair et en sombre"></p>

### D'où viennent les icônes

Chaque app range son dessin au trait dans son propre dépôt, sous `branding/arcticons/<nom>.svg`. À chaque fabrication, et une fois par semaine, GitHub Actions :

1. récupère ces dessins (liste des apps dans [`sources.json`](sources.json)) ;
2. les convertit en icônes Android ([`outils/generer.py`](outils/generer.py)) ;
3. écrit la table qui dit quelle icône va à quelle app (`appfilter.xml`), puis fabrique l'APK.

Une app qui n'a pas encore de dessin est sautée. Son icône arrive toute seule à la fabrication suivante.

**Ajouter une app** : une ligne dans `sources.json`, avec le dépôt, le nom du dessin, l'identifiant de l'app et son activité de lancement.

**Icône qui affiche le jour** (app de calendrier) : l'app range 31 dessins de plus à côté du premier, `<nom>_01.svg` à `<nom>_31.svg`, et sa ligne de `sources.json` reçoit `"jours": "<nom>_"`. Le pack écrit alors une ligne `calendar` dans `appfilter.xml`, comme Arcticons. S'il manque un seul des 31 dessins, l'app garde son icône fixe.

**Taille** : tous les dessins suivent la taille commune du guide de style (kit graphisme, § 2). Si une app garde un dessin plus grand chez elle, `"echelle"` le réduit dans le pack seulement.

### Autres icônes

Une deuxième catégorie donne une icône au trait à des apps d'autres éditeurs qui n'en ont pas dans Arcticons : La Fourche, Courses U, GF Connect, eBikes Dashboard, Phaserunner, PanneauPocket, Zettle, Libre SMS Backup, Anton Paar Homebrew et KBHB.

- Ce sont des **dessins originaux** qui montrent ce que fait l'app (un chariot, une fourche, un compteur…), **pas les logos** des marques. Les noms des apps servent seulement à les désigner.
- Ils sont rangés dans [`branding/autres/`](branding/autres) et listés dans `sources.json` (partie `autres`). Aperçu : [`docs/autres-icones.png`](docs/autres-icones.png).
- L'activité de lancement de ces apps n'est pas connue : Paillasson les reconnaît par leur identifiant, mais d'autres lanceurs peuvent ne pas les trouver.

## Installer

Télécharge `MisterTrait.apk` depuis la [dernière version](https://github.com/auborddulit/trait-d-union/releases/latest), sur le téléphone, et ouvre-le. Pour le trait noir, prends `MisterTraitNoir.apk`.

Chaque demande de fusion fournit aussi une **appli d'essai** (`….traitdunion.dev`, qui s'installe à côté de la vraie), à prendre dans l'onglet *Actions* (artefact `apk-essai`).

## Vie privée

Rien : l'appli n'a pas accès à Internet. Elle n'a aucune permission.

## Licence

- Code : GPL-3.0 ou ultérieure ([`LICENSE`](LICENSE)).
- Icônes : CC BY-SA 4.0, comme Arcticons ([`LICENCE-ICONES.md`](LICENCE-ICONES.md)).
- Kit graphisme (sous-module `kit-graphisme-app/`) : MIT. Police Outfit : SIL Open Font License.

---

## English

A line icon pack for my Android apps, in the [Arcticons](https://github.com/Arcticons-Team/Arcticons) style, without Google and without an account.

*I pity the colour icon.* Formerly Trait d'Union.

- Use it with Paillasson as a **fallback pack** next to Arcticons, or alone with any launcher that reads ADW / Nova icon packs.
- Mardi McFly, the calendar, also gets one icon per day of the month (a `calendar` entry in `appfilter.xml`): launchers that support it show today's date. Paillasson does not yet and shows the fixed icon.
- **Mister Trait noir** holds the same icons in black, for light wallpapers. It is a separate app (`MisterTraitNoir.apk`).
- An “Other icons” category adds original line drawings (not the brands' logos) for third-party apps missing from Arcticons.
- The icons come from each app's repository (`branding/arcticons/<name>.svg`) and are fetched at every build and once a week (see `sources.json` and `outils/generer.py`).
- Privacy: nothing leaves the phone; the app has no permission at all.
- License: code GPL-3.0-or-later, icons CC BY-SA 4.0.

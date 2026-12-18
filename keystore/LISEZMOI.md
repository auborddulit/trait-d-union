# Clé d'essai

`dev.keystore` est une clé **publique**, faite exprès pour les essais (mot de passe `traitdev`, nom `trait`).

Sans les secrets GitHub `KEYSTORE_BASE64` et `KEYSTORE_PASSWORD`, la fabrication signe l'appli avec cette clé et lui donne un autre identifiant (`io.github.auborddulit.traitdunion.dev`) : elle s'installe à côté de la vraie et ne peut jamais la remplacer. Comme la clé reste la même d'une fabrication à l'autre, les mises à jour de l'appli d'essai s'installent sans désinstaller.

La vraie clé n'est jamais dans ce dépôt : elle vit dans les Secrets GitHub.

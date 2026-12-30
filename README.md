# Hurleur
Réveil Android déclenché par les notifications Telegram, pendant une plage horaire.

- Bouton marche/arrêt, plage horaire (23h à 8h par défaut), extinction automatique à la fin
- Ne sonne que pour les messages contenant « down » (réglable dans l'app)
- Rappels jusqu'à ce que le réveil soit confirmé
- Appels Telegram et notifications permanentes : ignorés

## Installer
Télécharger `Hurleur.apk` (version 1.3) sur le téléphone et l'ouvrir. Play Protect peut le bloquer : la solution est dans le [guide complet](GUIDE.md).

## Compiler
`./build.sh` sous Ubuntu, avec les paquets aapt, apksigner, zipalign, dalvik-exchange, libandroid-23-java, android-sdk-platform-23 et un JDK.

`cle.jks` (clé) et `cle.pass` (son mot de passe) signent l'app. Ils ne sont pas dans ce dépôt : à garder privés et à conserver, sinon les mises à jour ne s'installent plus par-dessus l'ancienne version. S'ils manquent, `build.sh` en crée de nouveaux.

## Fichiers
- `src/fr/gaspard/hurleur/` : code de l'app (`Rules.java` contient les règles de plage et de filtre)
- `test/RulesTest.java` : tests de ces règles, lancés à chaque compilation
- `generer_ressources.py` : génère le logo et la sirène

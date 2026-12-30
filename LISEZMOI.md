# Hurleur
Réveil Android déclenché par les notifications Telegram, pendant une plage horaire.

- Compiler : `./build.sh` (paquets Ubuntu : aapt apksigner zipalign dalvik-exchange libandroid-23-java android-sdk-platform-23, plus un JDK)
- `cle.jks` (clé) et `cle.pass` (son mot de passe) signent l'app. Ils ne sont pas dans ce dépôt : à garder privés et à conserver, sinon les mises à jour ne s'installent plus par-dessus l'ancienne version.
- `src/.../Rules.java` : règles (plage, filtre), testées par `test/RulesTest.java`
- Appels Telegram et notifications permanentes : ignorés.

# Guide de Hurleur

## À quoi ça sert
Hurleur transforme une notification Telegram en vrai réveil. Il est fait pour les alertes à ne pas rater la nuit, par exemple un site qui tombe en panne.

Il faut un téléphone Android 7 ou plus récent. L'app n'existe pas sur iPhone.

## Ce que fait l'app
- **Bouton allumé / éteint** : allumé, Hurleur surveille Telegram pendant la plage choisie (23h à 8h par défaut), puis s'éteint tout seul. L'option « Chaque nuit » le rallume tous les soirs.
- **Telegram uniquement** : les notifications des autres apps sont ignorées, ainsi que les appels Telegram.
- **Filtre par mot** : par défaut, seuls les messages contenant « down » sonnent. Un message « Up » est ignoré. Le mot se change dans Réglages > Messages. Champ vide : tous les messages sonnent.
- **Réveil** : sirène au volume maximum, vibration, écran allumé avec le texte du message, même en mode silencieux.
- **Ne pas déranger** : si ce mode bloque les alarmes, Hurleur le désactive pour sonner. Il ne le réactive pas ensuite.
- **Rappels** : sans réponse, il sonne 3 minutes, puis recommence 5 minutes plus tard, jusqu'à 20 fois.
- **Arrêt** : il faut résoudre 2 calculs, ou faire un appui long selon le réglage.
- **Journal** : l'heure et le début de chaque message qui a sonné ou a été ignoré par le filtre.

Les messages sont lus sur le téléphone et rien n'est envoyé ailleurs : l'app n'a pas l'autorisation d'accéder à Internet.

## Installer
1. Sur le téléphone, télécharger [`Hurleur.apk`](Hurleur.apk) depuis ce dépôt.
2. Ouvrir le fichier depuis les Téléchargements et accepter l'installation depuis cette source si Android le demande.
3. Si Google Play Protect bloque l'installation, voir la partie suivante.
4. Ouvrir Hurleur et régler chaque ligne de « À régler avant de dormir », jusqu'à voir « Tout est prêt ».
5. Toucher « Tester le réveil », puis verrouiller le téléphone : il doit sonner 10 secondes après.
6. Faire un essai avec un vrai message Telegram, pendant la plage.

## Problème connu : « Appli bloquée pour protéger votre appareil »
Rencontré sur un Samsung Galaxy S10 Plus. Google Play Protect affiche :

> Appli bloquée pour protéger votre appareil

Il n'y a qu'un bouton OK, et l'app n'est pas installée.

**Pourquoi** : Play Protect refuse les apps installées hors du Play Store quand elles peuvent lire les notifications, une autorisation souvent utilisée par des arnaques. Hurleur en a besoin pour entendre Telegram. Le message ne veut pas dire qu'un virus a été trouvé.

**Solution utilisée** : couper Play Protect le temps de l'installation.

1. Ouvrir le Play Store, toucher la photo de profil, puis **Play Protect**.
2. Toucher la roue dentée en haut à droite.
3. Désactiver « Analyser les applis avec Play Protect » (le nom peut varier).
4. Installer `Hurleur.apk`.
5. **Réactiver Play Protect tout de suite après.**

Attention :
- Pendant la coupure, le téléphone ne vérifie plus aucune app : n'installer rien d'autre.
- Ne le faire que si vous faites confiance à ce dépôt. Le code est là pour être vérifié et compilé soi-même.
- Une fois réactivé, Play Protect peut signaler Hurleur ou proposer de le supprimer. Il faut alors choisir de le garder.
- Le blocage peut revenir à chaque nouvelle version.

## Autres blocages possibles
- **L'accès aux notifications est grisé (Android 13 et plus)** : essayer d'abord de l'activer, puis ouvrir les infos de l'app Hurleur, toucher les 3 points en haut à droite et choisir « Autoriser les paramètres restreints ».
- **Samsung endort l'app** : Paramètres > Batterie et maintenance appareil > Batterie > Limites utilisation arrière-plan. Ajouter Hurleur et Telegram aux apps jamais mises en veille.
- **Mode Économie d'énergie** : le couper la nuit, il peut empêcher Telegram de recevoir les messages.

## Quand Hurleur ne sonnera pas
- Téléphone éteint ou sans batterie : le laisser branché.
- Pas d'Internet, ou mode avion : Telegram ne reçoit rien.
- Conversation en sourdine, ou notifications de Telegram coupées.
- Aperçu des messages désactivé dans Telegram : le filtre ne peut pas trouver le mot.
- App arrêtée de force.

Aucune app ne garantit un réveil à 100 %. Pour une alerte critique, prévoir un deuxième moyen.

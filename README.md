# kevamarre — « Largue les amarres ! » (nom provisoire)

Casse-tête tactile : des cordages colorés sont emmêlés entre les bittes d'un quai. On tire un bout vers une
bitte libre, on tourne un cabestan, et tout cordage qui ne croise plus rien se libère tout seul. Le quai vide,
c'est gagné. 80 niveaux écrits et vérifiés par un solveur, un quai du jour, aucun écran de pub.

Kotlin + Compose Multiplatform (Android et iOS, une seule base de code).

## Règles du jeu

- Deux cordages qui se croisent sont noués. Un cordage qui ne croise plus rien se libère (en cascade).
- On ne peut tirer que les cordages du dessus ; le cordage déplacé se repose par-dessus les autres.
- Mondes : le port (bases), la rouille (bouts bloqués), les cabestans (plateaux tournants), les chaînes
  (bittes fermées tant qu'un cordage clé n'est pas libéré).
- Étoiles : 3 au nombre de gestes idéal, 2 jusqu'à deux gestes de plus, 1 au-delà.
- 3 indices au départ, +3 par coffre (tous les 10 niveaux, avec un pavillon pour l'album), +1 par premier
  quai du jour gagné. Annuler est gratuit et illimité.

## Modules

| Module | Rôle |
| --- | --- |
| `kit:core` | Socle Kotlin pur réutilisable : hasard reproductible, sauvegarde versionnée, pile d'écrans |
| `kit:ui` | Socle Compose : vibrations, sons, stockage, retour système, veille |
| `core` | Le jeu en Kotlin pur : règles, solveur, niveaux, progression, sauvegarde, scène animée |
| `composeApp` | Présentation (ViewModels, navigation) et interface Compose partagée |
| `androidApp` | Coquille Android (écran de démarrage, bord à bord) |
| `iosApp` | Coquille iOS (projet généré par XcodeGen) |

## Vérifications

```bash
./gradlew ktlintCheck detekt                      # style et analyse statique
./gradlew :kit:core:jvmTest :core:jvmTest :core:koverVerify   # domaine, couverture >= 90 %
./gradlew :composeApp:desktopTest                 # présentation + parcours complet de l'interface
./gradlew :androidApp:assembleDebug               # APK
```

La CI (`.github/workflows/ci.yml`) bloque sur : ktlint, detekt, tests du domaine (chaque niveau est résolu par
le solveur à son nombre de gestes idéal), couverture, tests de présentation, parcours d'interface sur écran de
téléphone, grille de qualité mesurée (bouton principal entre 72 et 79 % de la hauteur, cibles d'au moins
48 dp), APK debug et release, puis parcours instrumenté avec captures sur émulateur. Sur `main`, elle publie
l'APK dans une version GitHub `v<kev.version>` et construit l'appli iOS.

Sans SDK Android (pas d'accès au dépôt Maven de Google), seuls `kit:core` et `core` sont inclus : ils se
compilent et se testent partout.

## Outils

- `outils/sons.py` : synthétise les 17 sons du jeu (aucun fichier tiers).
- `outils/icones.py` + `outils/icones.mjs` : dessine les icônes et l'écran de démarrage (deux propositions).
- `core/src/jvmTest/.../outils/Atelier.kt` : atelier de création de niveaux (génération, tri par difficulté).

## Publication

La version vient de `kev.version` dans `gradle.properties`. Pour signer l'APK avec la clé de Kevin, ajouter
les secrets `ANDROID_KEYSTORE_BASE64` et `ANDROID_KEYSTORE_PASSWORD` au dépôt ; sans eux l'APK publié est
signé avec la clé de debug.

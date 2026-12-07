# Rouages (kevrouage)

Casse-tête mécanique dans l'atelier d'Adjo, une souris horlogère. Sur une planche, des axes fixes ;
dans la boîte, des roues dentées de trois tailles. Pose-les pour porter la rotation de la manivelle
jusqu'à la cloche. Deux roues engrènent quand la distance entre leurs axes vaut la somme de leurs
rayons ; deux roues qui engrènent tournent en sens contraire ; une boucle impaire de roues se bloque ;
et quand la cloche a une flèche, elle doit tourner dans ce sens-là. Le niveau 1 se gagne en un geste.

« Rouages » est un nom de travail : le nom public reste à choisir.

**Android** : [télécharger la dernière version](https://github.com/YANKAMKEVIN/kevrouage/releases/latest/download/kevrouage.apk)

## Le parti pris

- aucune publicité, aucun achat, pas de vies, pas d'attente, pas de compte, pas de connexion ;
- on voit le sens de rotation d'une roue avant de la lâcher (flèche sur l'axe visé) ;
- annuler, l'indice et recommencer sont gratuits et sans limite ; l'indice dit pourquoi il conseille
  cette roue (elle touche la cloche, elle mène vers elle, le chemin court tournerait à l'envers…) ;
- une impasse est signalée dès qu'elle se crée ; un échec dit quelle règle a cassé et s'annule d'un toucher ;
- la couleur n'est jamais seule : la taille d'une roue se lit à ses points (un, deux, trois), les sens
  à des flèches, et la palette est vérifiée (contrastes, trois daltonismes) dans les tests.

Contenu : 60 niveaux en 6 ateliers (les 4 premiers, faits main, apprennent une règle chacun : poser,
les tailles, le sens, le blocage), des niveaux sans fin ensuite, un coffre et un poinçon toutes les
10 victoires, des nouveautés annoncées à l'avance (courroies, roues rouillées, deux cloches, courroies
croisées), et un mécanisme du jour qui fait grandir une série. Chaque niveau a une solution unique en
un minimum de roues, vérifiée par le solveur dans les tests.

Direction artistique « Établi et plans au crayon » : l'interface est faite de ce dont le jeu parle.
Le fond est une tôle d'acier perforée ; les textes sont sur des plans en papier calque, cadrés et
quadrillés au crayon bleu, avec leur cartouche ; on agit sur l'établi de bois huilé taché d'huile.
Le bouton principal est une barre à six pans orange de sécurité dont l'écrou se visse d'un sixième de
tour sous le doigt (« Engrener ») ; les icônes sont des écrous, les outils de la partie des clés plates,
le nom du jeu est frappé sur une plaque rivetée (police Black Ops One). Au repos, un couple
d'engrenages tracé au crayon tourne lentement derrière Adjo (immobile si le système demande moins
d'animations). Palette : acier #3B4046, calque #D8D2C2, orange #E08A1E, crayon #2F6FB0, contrastes
vérifiés dans les tests du moteur (`EtabliPaletteTest`). Le gabarit commun (`kit/ui`, `GameSkin`)
demande chaque pièce à l'habillage du jeu (`ui/etabli/EtabliSkin.kt`). Tout est dessiné en code, dans
un atelier de réparation d'une ville d'Afrique de l'Ouest ou centrale d'aujourd'hui.

## Architecture

Kotlin Multiplatform et Compose Multiplatform : une seule base de code pour Android et iOS.

| Module | Rôle |
| --- | --- |
| `kit:core` | Socle réutilisable, Kotlin pur : hasard reproductible, sauvegarde versionnée, pile d'écrans |
| `kit:ui` | Socle réutilisable, Compose : vibrations, sons, stockage, retour, veille |
| `core` | Le jeu en Kotlin pur : mécanique des engrenages, solveur, générateur, campagne, sauvegarde, scène animée, palette, déroulé d'une partie |
| `composeApp` | Le jeu à l'écran : ViewModels, navigation, interface Compose partagée |
| `androidApp` | Coquille Android |
| `iosApp` | Coquille iOS (projet Xcode généré par XcodeGen) |

Les règles ne connaissent ni l'écran ni l'horloge. La mécanique (`core/domain/rules`) calcule
engrènements, sens, rapports et blocages par un parcours depuis la manivelle ; le solveur cherche en
largeur les poses de roues les moins nombreuses. La scène (`core/scene`) est une frise chronologique en
Kotlin pur que l'écran lit à chaque image (la manivelle tourne par élans, les dents restent calées) :
le plateau ne redessine que pendant une animation.

## Commandes

```bash
./gradlew ktlintCheck detekt                       # style et analyse
./gradlew :kit:core:jvmTest :core:jvmTest          # moteur (règles, solveur, campagne, sauvegarde, scène)
./gradlew :core:koverVerify                        # couverture du moteur (90 % au moins)
./gradlew :composeApp:desktopTest                  # présentation, palette, parcours d'interface complet
./gradlew :composeApp:run                          # le jeu dans une fenêtre de bureau
./gradlew :androidApp:assembleDebug                # APK de développement
python3 outils/sons.py                             # régénère la banque de sons (synthèse, déterministe)
python3 outils/icone.py                            # régénère icônes, écrans de démarrage et variante de saison
```

Sans SDK Android, seuls `kit:core` et `core` sont inclus : ils se compilent et se testent partout.

## Qualité

La CI bloque sur : ktlint, detekt, tests du moteur avec couverture, tests de présentation, parcours
d'interface complet sur bureau, APK signé et contrôlé (paquet, version, aucune permission réseau),
parcours instrumenté sur émulateur Android avec captures, puis compilation et démarrage sur simulateur
iPhone. Les contrôles d'ergonomie sont automatisés : un seul écran avant de jouer, premier geste en
moins de dix secondes, bouton principal sous le pouce, cibles d'au moins 44 dp, contraste des textes,
simulation des daltonismes.

Captures d'écran sans téléphone : `ScreenCapturesTest` (bureau) rend l'accueil, le carnet, les réglages,
une partie, la pause, l'indice, l'échec et la victoire en téléphone debout (390 × 844 dp, densité 2),
couché et sur ordinateur, dans `composeApp/build/reports/captures`. Quand seuls les journaux de la CI
sont lisibles, lancer le travail « Captures dans le journal » (CI lancée à la main avec `captures` =
vrai ; les autres travaux ne partent pas), puis reconstruire les images :

```bash
gh api -X POST repos/yankamkevin/kevrouage/actions/workflows/ci.yml/dispatches -f ref=<branche> -F 'inputs[captures]=true'
gh api repos/yankamkevin/kevrouage/actions/jobs/<id>/logs > journal.txt
python3 outils/captures-du-journal.py journal.txt captures/
```

La version est dans le fichier `VERSION`. Pour signer l'APK avec la clé de Kevin, ajouter les secrets
`ANDROID_KEYSTORE_BASE64` et `ANDROID_KEYSTORE_PASSWORD` au dépôt ; sans eux, l'APK est signé avec une
clé de debug.

## Crédits

Polices Black Ops One et Nunito (SIL Open Font License ; celle de Black Ops One dans `composeApp/licences/`). Sons, musique, icône et illustrations créés pour
le jeu, par synthèse et dessin en code.

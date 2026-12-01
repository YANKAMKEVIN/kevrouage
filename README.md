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

Direction artistique : tout est dessiné en code (planche de bois clair à frise pyrogravée, laiton,
cuivre et acier, foulard en wax d'Adjo), dans un atelier de réparation d'une ville d'Afrique de l'Ouest
ou centrale d'aujourd'hui.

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

La version est dans le fichier `VERSION`. Pour signer l'APK avec la clé de Kevin, ajouter les secrets
`ANDROID_KEYSTORE_BASE64` et `ANDROID_KEYSTORE_PASSWORD` au dépôt ; sans eux, l'APK est signé avec une
clé de debug.

## Crédits

Polices Fredoka et Nunito (SIL Open Font License). Sons, musique, icône et illustrations créés pour
le jeu, par synthèse et dessin en code.

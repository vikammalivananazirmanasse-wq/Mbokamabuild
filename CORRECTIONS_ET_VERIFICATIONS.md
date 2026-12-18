# Mbokama X Alpha — corrections et vérifications

## Corrections appliquées

- Alignement des versions : Android Gradle Plugin 8.5.2 avec Gradle 8.7, et Java 17.
- Verrouillage du NDK Android 26.1.10909125 dans `app/build.gradle`.
- Déclaration explicite des dépendances AndroidX Activity, Core et Annotation utilisées directement dans le code Java.
- Mise à jour du workflow GitHub : acceptation robuste des licences puis installation explicite du SDK 34, des Build Tools 34.0.0, du NDK 26.1 et de CMake 3.22.1.
- Remplacement du clonage de la branche mouvante de `llama.cpp` par la version identifiée `b13418`.
- Configuration du moteur C++ pour Android : PIC activé, OpenMP/llamafile/RPC/OpenSSL désactivés, compilation des outils/tests/serveur non nécessaires désactivée.
- Simplification du lien natif : la cible `llama` expose déjà GGML comme dépendance publique.
- Renforcement des contrôles avant compilation : XML, syntaxe Python, packages Java, types publics, références `R.id` et présence des sources natives.
- Réduction du parallélisme Gradle pour limiter le risque de mémoire insuffisante sur le runner CI.

## Vérifications réalisées dans cet environnement

- Les fichiers XML Android ont tous été analysés sans erreur.
- Le serveur Python a passé l'analyse syntaxique.
- Les 27 fichiers Java ont passé les contrôles statiques de package, de noms de fichiers et de déclarations publiques.
- Les 12 références Java `R.id` existent dans les ressources XML.
- Le script de validation utilisé par GitHub Actions a été exécuté avec succès en simulant la présence des fichiers de la dépendance native.
- Le workflow YAML a été analysé syntaxiquement.
- La configuration CMake et les API C++ appelées ont été confrontées à la version `b13418` de `llama.cpp`.

## Vérification qui reste à faire

La compilation Gradle/NDK complète n'a pas pu être exécutée dans l'environnement de travail : il ne dispose ni de Gradle, ni du SDK Android/NDK installés, et l'accès réseau nécessaire pour les télécharger n'est pas disponible. Le workflow GitHub effectue cette véritable compilation et génère l'APK de débogage. Il faut donc lancer **Actions → Build Mbokama X Alpha APK → Run workflow** dans le dépôt GitHub et vérifier que le job **Compile and verify Android APK** passe au vert.

Une compilation réussie ne garantit pas à elle seule le fonctionnement de chaque permission ou service sur tous les téléphones. L'installation et les fonctions de l'application doivent ensuite être testées sur l'appareil cible. L'APK debug produit par GitHub est installable pour les essais ; une publication finale nécessite une configuration de signature release.

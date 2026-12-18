# Compiler Mbokama X Alpha en APK

## Compilation automatique avec GitHub Actions

1. Décompresser cette archive.
2. Déposer directement les fichiers et dossiers du projet à la racine d'un dépôt GitHub (le dossier `.github` doit être à la racine).
3. Ouvrir l'onglet **Actions** du dépôt.
4. Choisir **Build Mbokama X Alpha APK** puis **Run workflow**.
5. Attendre la fin du travail **build** et télécharger l'artefact `MbokamaX-Alpha-debug-apk`.
6. Décompresser l'artefact puis installer `app-debug.apk` sur un appareil Android compatible.

Le workflow utilise Java 17, Android Gradle Plugin 8.5.2, Gradle 8.7, Android SDK 34, NDK 26.1.10909125 et CMake 3.22.1. Le moteur natif `llama.cpp` est récupéré sur une version identifiée (`b13418`) afin d’éviter qu’un changement de la branche principale casse une compilation ultérieure.

## Connexion IA cloud

L'APK peut être compilé sans clé API. Pour obtenir des réponses IA cloud, déployer le dossier `serveur-cloud` sur un hébergeur compatible avec Docker/Python, puis définir `OPENROUTER_API_KEY` dans les variables secrètes du serveur. Ne jamais placer cette clé dans le code Android, dans GitHub ou dans l'APK.

Dans `app/build.gradle`, `ALPHA_API_BASE_URL` vaut par défaut `https://mbokama-alpha.onrender.com`. Si le serveur est déployé à une autre adresse, fournir cette URL au build avec `-PalphaApiBaseUrl=https://votre-domaine`.

## Important

Une compilation réussie ne prouve pas que toutes les fonctions fonctionneront sur chaque téléphone. Tester l'installation, le réseau, les permissions et les fonctions locales sur l'appareil cible. Les fonctions cloud exigent un serveur déployé et une clé fournisseur valide.

# Maven — intégrité cryptographique, lot 8 (1.9.6/35)

Référence distante vérifiée : `cdec05872e63b84c646e225ceedd0f070be4d93c`, branche `codex/correction-1.9.5`. Base de travail : ZIP local du lot 7. Le patch historique 1.9.3 fourni dans le dossier de reprise a été relu et adapté, pas appliqué tel quel. Aucun changement de code applicatif, version, dépendance, permission ou clé. Pas de push, release toujours verrouillée.

## Collecte isolée (non exécutée localement)

Lancer manuellement Android CI sur `codex/audit-maven-1.9.6` après avoir appliqué le patch et poussé cette branche, exclusivement si le propriétaire l'autorise. Le job `maven-checksum-candidate` est ignoré sur les autres branches et sur les événements push/PR. Permissions héritées `contents: read`, checkout sans persistance des identifiants, aucune lecture de secrets de signature. Actions épinglées existantes, Gradle 8.14.8 et Java 17, SDK 35, quatre ABI issus du job natif. Le workflow initial reste présent ; aucune suppression de contrôle OSV, RustSec, licences, Lint ou APK.

1. Refuser un fichier de vérification préexistant pour éviter de remplacer une politique approuvée. Premier Gradle User Home neuf, cache d'action désactivé. Générer les SHA-256 lors de l'inventaire, Lint debug/release et assemblage des deux variantes.
2. Valider la forme du XML (métadonnées vérifiées, SHA-256 unique par artefact, aucune exemption/trusted-artifacts, aucun digest alternatif, refus de structure inconnue). Le profil volontairement conservateur exige verify-signatures=false : il ne constitue pas un contrôle PGP. Une politique ultérieure à signatures devra faire l'objet d'une revue distincte.
3. Rejouer les mêmes tâches en mode strict dans un second Gradle User Home neuf après suppression des caches projet et sorties de build ; comparer les deux inventaires et le fichier de métadonnées. Cette seconde résolution réduit le biais du cache, mais utilise le même checkout/runner et les mêmes dépôts ; elle n'est pas une preuve indépendante de provenance.
4. Test négatif : changer uniquement l'empreinte attendue du JAR AGP 8.13.2 dans une copie, relancer `help` en strict, exiger un échec attribuable à la vérification et mentionnant ce JAR, restaurer le XML original. Si le test échoue pour une autre raison ou si l'artefact attendu est absent, bloquer la collecte. Le test négatif Gradle réel n'a pas été exécuté ici.
5. Exporter le fichier candidat, deux inventaires, journal du contrôle négatif, commit et SHA256SUMS dans `Maven-checksum-candidate-UNREVIEWED`. Aucun APK ni secret dans cet artefact. Le reste de la CI peut produire son APK de test habituel. Aucun automatisme ne copie ce XML vers Git.

## Porte d'approbation

En l'absence de `gradle/verification-metadata.xml`, les builds de développement restent autorisés avec avertissement explicite : Gradle strict ne remplace pas un fichier d'empreintes absent. Lorsqu'un fichier existe, le workflow Android vérifie sa structure et lance Gradle en strict. La release, toujours désactivée, exige en plus un fichier non vide. Ce garde structurel ne prouve pas une approbation humaine.

Avant adoption : contrôler le SHA du commit, les empreintes des fichiers exportés, l'ensemble des artefacts (JAR, POM, modules et autres téléchargements Gradle), la provenance officielle Google Maven/Maven Central/Plugin Portal selon les coordonnées, les signatures et clés authentifiées lorsqu'elles existent, et consigner les exceptions et décisions humaines. Refaire une compilation sur runner neuf avec fichier approuvé versionné et vérifier le test négatif. Aucun fichier de métadonnées de production n'est créé dans cette livraison. N'introduire ni exemptions globales ni approbation automatique. Le job de collecte ne doit pas servir de mécanisme de mise à jour automatique des empreintes. L'exécution du bootstrap peut charger/exécuter des dépendances non encore authentifiées ; traiter le runner et ses résultats comme non approuvés. Ne pas utiliser ses sorties comme une release.

Références : https://docs.gradle.org/current/userguide/dependency_verification.html ; https://developer.android.com/build/dependency-verification . La documentation officielle précise que le fichier XML active la vérification et que les sommes de contrôle ne prouvent pas seules l'identité de l'éditeur.

## Validation et limites

Tests Python de politique : XML valide, rejet de structures non autorisées (exemptions, digest faible/invalide, alternative, XML non conforme, etc.), copie négative sans écrasement du fichier original, garde statique workflow/branche/release. Suites historiques Java et Python, branding et contrôle source supply-chain exécutés localement. Pas de Gradle/SDK/NDK/Cargo disponibles : aucune collecte Maven réelle, aucune résolution stricte ni altération Gradle démontrée, aucun scan OSV réel nouveau, aucune nouvelle CI ou APK. A-008 reste ouvert jusqu'à collecte, revue de provenance, adoption et validation stricte. A-006/A-019 et recette physique restent ouverts. Pas de version suivante.

Lot 9 : lecture XML bornée avant décodage (16 Mio), rejet du texte inattendu, réutilisation de l'arbre validé, création exclusive de la copie négative. Tests de taille, contenu mixte, non-écrasement et absence de seconde lecture. Ces protections ne changent pas le statut UNREVIEWED ni l'exigence de provenance.

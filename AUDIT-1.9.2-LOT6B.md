# Audit 1.9.2 — lot 6b, verrouillage Windows

Base distante confirmée 512628f566b921c8d9269d46f1210aef203d63a8. Archive locale intégrant déjà le sous-lot ELF ; pas de checkout Git complet. Empreintes des fichiers Windows, test supply-chain, README et ETAT confirmées par GitHub. Pas de push autorisé par AGENTS.md.

## Lectures et constats
- scripts/build-windows.ps1 (lecture complète) : [Majeur, démontré] ancienne branche conditionnelle BP_KEYSTORE exécutait assembleRelease et copiait BloquePub.apk ; contraire au verrou de publication. Suppression de cinq lignes. Test statique échoue avant (9/10), réussit après (10/10). Ce test vérifie les invocations Gradle littérales et l'absence des deux marqueurs historiques ; ce n'est pas un analyseur PowerShell ni une exécution Windows.
- scripts/build-windows.bat (lecture complète) : [Mineur, soupçon] la commande pause pourrait masquer le code de sortie au parent ; non corrigé faute de reproduction Windows.
- scripts/create-key.ps1 (lecture complète) : création explicitement demandée par lancement du script, garde fichier existant ; non exécuté, non modifié, aucune manipulation de clé.
- scripts/test-supply-chain.py (lecture complète) : ajout d'un test ciblé ; suite déjà appelée en CI.
- scripts/check-supply-chain.py (lecture complète) : contrôle syntaxique des références d'actions et du verrou Cargo ; ne garantit ni intégrité des JAR Maven, ni exhaustivité syntaxique YAML. [Suggestion] poursuivre A-008 ; pas de modification opportuniste.
- README et ETAT : mise à jour ciblée, pas de changement runtime.

## Preuves
Suite Java hôte et 114 tests Python (18+17+7+26+8+10+28), contrôles branding/supply-chain OK. PowerShell, Gradle, SDK Android, NDK, Cargo et adb indisponibles ; aucun build Android ou test instrumenté/physique. Aucun APK produit. Aucun changement de version, permissions, dépendances, identité V2, code applicatif, réseau, signature ni données. La CI historique n'est pas une preuve du nouveau correctif. Le test statique n'est pas une barrière contre invocation directe de Gradle ; le workflow historique assemble également une variante release non destinée à publication. Ne pas déclencher de build release sous le verrou actuel.

## Recette à effectuer
Sur Windows avec JDK/SDK/Gradle et quatre bibliothèques correspondant au commit, exécuter build-windows.ps1 avec environnement de signature absent puis avec BP_KEYSTORE défini sur un chemin fictif, sans clé réelle, en environnement de test. Vérifier uniquement les tâches lintDebug et assembleDebug, aucune création/modification de BloquePub.apk ou d'APK release. Tester démarrage de l'APK Debug si compilation autorisée. Ne pas exécuter create-key.ps1. A-008 et lot 6 restent ouverts. La protection future contre menaces Android reste inchangée.

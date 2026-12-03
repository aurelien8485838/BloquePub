# Audit des licences — complément 1.9.2

## Base, preuves et portée

Référence historique distante : `512628f566b921c8d9269d46f1210aef203d63a8`, branche `codex/preparation-1.9.2`, run 47147196302 (7 jobs actifs réussis, publication ignorée). Le ZIP source 1.9.2 local est la base de ce complément. La relecture distante a échoué durant cette session (connecteur GitHub), donc contrôler le HEAD et `git apply --check` avant application. Le PDF de charte peut différer comme précédemment ; il n'est pas modifié.

Le Cargo.lock de l'artefact 15747721207 correspond octet pour octet au Cargo.lock du ZIP. SHA-256 de l'archive GitHub : `866b4b1940395a9a5bad8fba339fb76e8b43c63ecf5fa65e2f4d8dc6eb6ed928`. Le verrou contient 44 entrées registry et le projet local. Une entrée du verrou ne prouve pas sa présence dans le binaire Android.

## Collecte en CI, sans changement applicatif

Le job indépendant `license-evidence` exécute les tests Python, installe la version Rust déjà utilisée, effectue `cargo fetch --locked`, puis obtient les quatre graphes `cargo metadata --locked --offline --format-version 1 --filter-platform <target>`. Il suit les nœuds atteignables depuis la racine (y compris les dépendances de compilation et de développement : sur-approximation volontaire). Il rapproche toutes les entrées verrouillées et les archives `.crate` en cache. Les archives retenues doivent correspondre à leur SHA-256 dans le verrou ; le manifeste normalisé et les fichiers de licence, notice, copyright, auteurs identifiés sont collectés sans extraction arbitraire de l'archive. Chaque texte comporte chemin d'origine, longueur et SHA-256. Les licences non standard déclarées par `license-file` sont recherchées explicitement.

L'artefact `Rust-licence-evidence` contient `inventory.json`, les manifestes et les textes. Les composants inactifs sans archive sont signalés ; les preuves manquantes des composants atteignables font échouer le job. Les incohérences de graphe ou de somme de contrôle provoquent un échec. La récupération de l'APK de test n'est pas conditionnée à ce job ; le futur job release en dépend, mais reste désactivé (`if: ${{ false }}`). Aucun nouvel outil externe, aucune permission ni dépendance applicative ; versionName 1.9.2 et versionCode 31 inchangés.

Ce collecteur ne valide pas les expressions SPDX, ne décide pas entre les branches d'une licence OR, ne prouve pas qu'un fichier de licence trouvé est complet, ne recense pas systématiquement toutes les mentions intégrées au code, et ne distingue pas exactement liaison finale, proc-macros et build scripts. La comparaison des SHA-256 établit la correspondance avec le verrou, pas l'authenticité indépendante de la publication initiale. Il ne constitue pas un SBOM complet ni un avis juridique. Le rapport fixe `legal_approval` à false. Les textes ne sont pas ajoutés à l'APK tant que leur périmètre et leur présentation n'ont pas été validés.

## Décisions et contrôles humains restants

| Source | Preuve actuelle | Travail requis |
|---|---|---|
| 44 entrées registry Rust | Cargo.lock exact, collecteur prêt | Examiner l'artefact réel, identifier les composants liés/redistribués et obligations, choisir les licences alternatives, conserver les notices, vérifier sources et mentions requises |
| Liste DNS AdGuard distante | URL dans Rules.java, README mentionne GPL-3.0 | Fixer provenance/version et conditions de redistribution, distinguer téléchargement par l'utilisateur et distribution d'une copie modifiée, conserver les notices nécessaires ; vérifier obligations avant diffusion |
| domains.txt | 22 domaines présents dans app/src/main/assets | Documenter l'origine réelle et les droits éventuels ; ne pas inventer d'attribution |
| Kit V2 | Ressources existantes, INTEGRATION.md ne certifie pas les droits | Confirmer droits d'usage et redistribution, marques et disponibilité du nom |
| Code propre | Pas de licence décidée dans le registre | Choix explicite du propriétaire (ne pas imposer une licence sans accord) |
| Maven/Gradle/SDK/NDK | Outillage, audit OSV réussi 1.9.2 | Vérifier les éléments effectivement redistribués, licences/conditions des outils ; vérification cryptographique des artefacts encore ouverte |
| Rust/NDK et bibliothèques système | Toolchain et liens natifs | Examiner les notices des éléments incorporés au binaire, distinctes des crates |

Le registre `LICENCES-A-VERIFIER.tsv` reste ouvert : A-014 ne peut être clôturé par un inventaire automatique. Après exécution CI, analyser chaque preuve, relever les écarts et déterminer les notices exactes à fournir. Une liste de domaines ou un composant déclaré sous GPL n'implique pas automatiquement que l'ensemble de l'application relève de la GPL ; faire vérifier les conditions concrètes si nécessaire. Ne pas redistribuer de nouveaux éléments non validés.

Références : documentation Cargo metadata https://doc.rust-lang.org/cargo/commands/cargo-metadata.html (filtrage de resolve, pas du tableau packages) ; manifeste Cargo https://doc.rust-lang.org/cargo/reference/manifest.html (license, license-file) ; https://github.com/AdguardTeam/AdGuardSDNSFilter .

## Autres risques toujours ouverts

A-004/005 réseau et récupération VPN ; A-006 mémoire ; A-008 vérification cryptographique Maven ; A-009 diagnostics ; A-010 authenticité des filtres ; A-011 mises à jour signées ; A-019 traitements UI ; A-022 edge-to-edge ; audit exhaustif restant et essais physiques. Avertissement de retrait de pin-project-lite 0.2.17 à étudier, sans mettre à jour le verrou à l'aveugle. Aucun nouveau résultat sur Android dans ce complément. Protection anti-menaces future inchangée.

## Validation locale de ce complément

Les mêmes suites Java que 1.9.2 ont été rejouées avec succès (351187 assertions historiques). Les 16 nouveaux tests de collecte utilisent des archives tar.gz et graphes synthétiques : sommes incorrectes, archives/textes manquants, licence déclarée absente, chemins traversants, doublons, nœuds inconnus, cibles manquantes, distinction des cibles et verrou de publication. Les 110 tests Python historiques passent également (126 tests au total), ainsi que les contrôles du branding et de la chaîne d'approvisionnement (21 références d'actions, 6 actions épinglées, 44 entrées registry). Le YAML est analysé localement. Pas de Cargo/Gradle/SDK/NDK ni de véritable collecte de crates dans cet environnement ; le job devra être exécuté sur GitHub pour fournir les licences réelles.

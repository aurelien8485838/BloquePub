# Pépouze 1.6.1 — chaîne de compilation et dépendances

Base GitHub : `9af438316ad53639977b4ae18ed8f784c97f9602` (1.6.0).

## Constats et modifications

* Les journaux de la CI 47006816124 signalent Node.js 20 pour checkout, upload-artifact, download-artifact et setup-gradle. Les six actions du workflow sont maintenant épinglées à des SHA de commit complets. Les fichiers action.yml (setup-gradle/action.yml pour Gradle) ont été consultés aux commits exacts : `runs.using` vaut `node24` pour chacun. Les commentaires indiquent les tags résolus, et scripts/action-pins.json constitue l'inventaire à réviser lors des mises à jour.
* `persist-credentials: false` sur tous les checkout ; permissions globales contents: read conservées. Le job release reste désactivé et dépend désormais aussi de dependency-audit. Aucun changement de secret.
* Cache Gradle partagé désactivé pour limiter la réutilisation d'entrées non contrôlées ; coût possible de durée CI. Le Cargo.lock versionné n'est plus remplacé par un artefact du job hôte. Les compilations natives conservent --locked. Le lockfile reste exporté pour inspection.
* Le contrôle statique vérifie les 19 références d'actions du workflow actuel contre l'inventaire et les 44 paquets externes du lockfile (source crates.io et format SHA-256). Il ne vérifie pas les archives téléchargées lui-même, ne constitue pas un parseur YAML général ni une barrière contre un auteur autorisé à modifier simultanément le workflow et l'inventaire.
* Job dependency-audit indépendant : installation de cargo-audit 0.23.0 avec --locked, Rust 1.93.1 uniquement pour le scanner ; compilation de l'application inchangée (1.85.1). Scan explicite du Cargo.lock versionné contre la base RustSec. Pas de continue-on-error ni d'exception d'advisory introduite. Les résultats restent visibles dans les journaux ; une erreur du scanner fait échouer le job, mais ne bloque pas la construction de l'APK de test. L'audit ne couvre pas automatiquement les composants Android/Gradle, la chaîne de compilation du scanner lui-même ou les vulnérabilités inconnues.

## Contrôles locaux exécutés

* 175776 assertions Java historiques et test du centre embarqué ; 8 tests Python historiques ; 9 nouveaux tests Python de politique ; contrôle branding OK.
* Lecture YAML locale et contrôle des sources/empreintes du lockfile : OK. Le moteur runtime n'a pas été modifié.
* Rust/Cargo, Gradle et SDK Android absents localement. RustSec **non exécuté** : aucune conclusion d'absence de vulnérabilité. Validation des nouveaux workflows, disponibilité et installation du scanner, compatibilité des actions, absence effective d'avertissement Node20, signature et taille du nouvel APK à confirmer dans la CI 1.6.1.
* Les quatre avertissements Lint historiques restent inchangés.

## Sources de vérification

- https://github.com/rustsec/rustsec/tree/e3cf3703ed640854af152d019c976ae78211aa22/cargo-audit
- https://blog.rust-lang.org/2026/02/12/Rust-1.93.1/
- https://github.com/rustsec/advisory-db
- Dépôts officiels des six actions, commits dans scripts/action-pins.json.

La compilation reste dépendante des services GitHub, du runner ubuntu-latest et des registres/outils distants. La reproductibilité binaire et l'audit indépendant ne sont pas établis. Avant publication, examiner tout résultat RustSec, auditer aussi Gradle/Android, vérifier les secrets et la signature officielle ; ne pas ignorer silencieusement les alertes.

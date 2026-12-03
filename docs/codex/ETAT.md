# État de reprise — 3 décembre 2026

- Distant vérifié le 3 décembre 2026 : main `60dde2099acbfca7a2f6b6d26fac3000894bfee3`, Pépouze 1.6.1 / versionCode 23. Le patch historique 1.6.1 est déjà intégré. Les fichiers de passation proviennent de l'archive jointe. Tous les fichiers communs sont identiques sauf `docs/branding/CHARTE-V2.pdf`, conservé dans sa version Git.
- CI [47010175038](https://github.com/aurelien8485838/BloquePub/actions/runs/47010175038) : 175776 assertions Java, 17 tests Python, 7 tests Rust, 48 échanges JNI, quatre ABI, 0 erreur Lint et 4 avertissements par variante. Release ignorée. RustSec exécuté, neuf avertissements `unsound` sur heapless 0.8.0. Aucun avertissement Node20, un avertissement Node `DEP0005` pendant le téléchargement.
- APK debug de la CI (artefact 15672584584) : 2 532 137 octets, SHA-256 `948765a668b8047f86a20d01df44153d910cc6e6ef6d36980209477ccb8f83e8`, v2 et alignement 16 Kio revérifiés localement. Rapports Lint 15674665364 et Cargo.lock 15674156977.
- Correctif sur la branche locale `codex/validation-1.6.1`, basé sur le commit ci-dessus : smoltcp 0.13.1, heapless 0.9.4, Rust 1.93.1 et `cargo audit --deny unsound`. Aucune nouvelle entrée au verrou. Les tests hôte et les compilations NDK des quatre ABI ont réussi localement.
- Validation locale du correctif : scan RustSec sans avis avec `--deny unsound` (base `95ffa3a6ea9f8b8b614bc6c85eff2937f9cc758b`), assemblage Gradle debug/release et Lint réussis. APK locaux 2 443 945 / 2 381 157 octets, quatre ABI, alignement 16 Kio, debug v2. Voir AUDIT-1.6.1.md pour les empreintes, les avertissements et les limites.
- Prochain jalon : vérifier la CI du correctif après autorisation de l'intégrer à GitHub, puis développer la 1.6.2 selon FEUILLE-DE-ROUTE.md. La publication officielle reste verrouillée. Aucun push, merge ni test physique pendant cette session.
- Référence physique : Redmi Note 14 Pro 5G API36 arm64. 1.4.3 PSS diagnostic 177,22 Mio / rapport 172,85 Mio ; 1.5.1 114,56 /132,60 Mio, 198577 domaines et 11 exceptions, index 4794322 octets, 119 UDP4, 0 échec, 0 blocage dans cette campagne, latence moyenne 39 ms, 9 HIT/110 MISS, 18 PASS internes, 48 JNI synthétiques, DoH A/AAAA hors tunnel. TCP/IPv6 réels, blocage explicite 1.5.1+, endurance 24h et objectifs RAM restent à valider.
- Les détails historiques, protocoles et limites se trouvent dans HISTORIQUE.md. Mettre à jour ce fichier à chaque jalon, sans effacer les preuves antérieures.

## Candidate 1.6.2 en préparation locale

- Worktree `/workspace/Pepouze-1.6.2`, branche `codex/preparation-1.6.2`, HEAD Git `60dde2099acbfca7a2f6b6d26fac3000894bfee3`. Les changements de la candidate et de sa base corrigée sont livrés ensemble dans le patch cumulatif. Le worktree de validation 1.6.1 est conservé séparément.
- Candidate 1.6.2/24 : MTU partagée, validation des checksums UDP IPv4/IPv6 et de l'en-tête IPv4, régressions ciblées. Les décisions de filtrage DNS et le moteur Rust du correctif 1.6.1 sont conservés.
- Ordre de validation distante : CI du correctif 1.6.1, puis CI de la candidate 1.6.2 et recette TUN sur Android. Aucun push, merge ni publication.
- Validations locales de la candidate : 175882 assertions Java, 17 tests Python, 7 tests Rust, 48 échanges JNI, RustSec sans avis avec `--deny unsound`, quatre ABI, assemblages et Lint. Détails et empreintes dans AUDIT-1.6.2.md. Patch cumulatif et ZIP source testés sur la base Git indiquée.

## Consolidation 1.6.2 — vérification distante

- Les deux branches Codex sont présentes sur GitHub. Les CI manuelles 47016031732 (correctif 1.6.1) et 47016603575 (candidate 1.6.2) ont réussi ; les logs RustSec ne contiennent plus les neuf avis heapless. APK 1.6.2 Codex vérifié, 2443645 octets, SHA256 `fc6844d0c1e55282f457f4ac47dd47b596087eb5d6d1d14b0853a2885dde0ac4`.
- Consolidation locale basée sur `1d01857a67c60dc94a95089cb979c93d4b19d832` : contrôles UDP des sources, diagnostics fragments IPv6, 276312 assertions Java, 17 Python, politique RustSec stricte et déclenchement CI sur les branches de préparation. Aucun changement de versionCode ou de publication. Voir `AUDIT-1.6.2-CONSOLIDATION.md` pour preuves, limites, procédure et artefacts. La nouvelle CI et la recette physique restent à effectuer avant la 1.6.3.

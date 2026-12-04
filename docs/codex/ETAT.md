# État de reprise — 4 décembre 2026

Référence distante avant lot 15.3 : `bf0fe0a91d637e602f47f3477b38d629b54f3024`, branche `codex/preparation-1.9.6`, 1.9.6/35. CI 63 réussie selon GitHub. Lot 15.3 : dix benchmarks synthétiques exécutés par le worker du centre de tests ; 256 préchauffages et 2048 mesures par contrôle, sauf index (512 domaines, 4 préchauffages et 32 mesures). Protocole 1, nanosecondes, percentiles nearest-rank, cumul des durées unitaires, résultats INFO sans seuil, FAIL si assertion, SKIP si annulation. Aucun trafic ou compteur de production. Les détails sont des chaînes clé=valeur dans le rapport v1, pas encore des métriques JSON typées. Le CPU de campagne reste global au thread, pas par benchmark. Les mesures incluent le coût de la vérification, du chronométrage et des allocations éventuelles ; pas de débit réseau ni de preuve de latence Android/TUN. Suite JVM et contrôles Python/branding/supply-chain réussis localement. CI du delta et recette Android nécessaires. Prochain : 15.4 mémoire, stabilité et sécurité. A-006/A-007/A-008/A-014/A-019, recette physique et signature ouverts. Cyberprotection DNS et diagnostic Android prévus, non implémentés. Publication verrouillée. Les états ci-dessous sont historiques.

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

## 1.6.2 consolidée et candidate 1.6.3

- Branche distante `codex/preparation-1.6.2` : `b935bdadf2a25655a714d62badab4d879917a49f`, CI [47092137602](https://github.com/aurelien8485838/BloquePub/actions/runs/47092137602) réussie, release ignorée. 276312 assertions Java, 17 Python, 7 Rust, 48 JNI, 4 ABI ; RustSec strict `--deny warnings` : 1597 avis chargés, 45 paquets, aucun avis affiché. Lint XML 0 erreur et 4 avertissements historiques par variante. APK debug 2443645 octets SHA256 `944f61ed3fa38b797f28fa445a181ec99719fd6e1b4cd8e8d807f0b93674bee6`, artefact 15711331632, empreintes et intégrité contrôlées ; signature v2 en CI. Recette Android réelle toujours nécessaire.
- Candidate locale 1.6.3/25 (base ci-dessus), confidentialité : brouillons en mémoire, UI de copie sensible, clavier et autofill, aperçu récents API33+, délégation URI exacte, nettoyage APK partiel et révocation, 12 nouveaux tests statiques de politique Android. 276312 assertions Java, 29 Python au total ; aucun changement moteur Rust ni assets. Voir AUDIT-1.6.3.md. CI et recette physique de la candidate à faire ; pas de push ni fusion depuis cette session, main reste en 1.6.1. Publication verrouillée. Ne pas promouvoir ou passer à 1.6.4 avant les validations.

## 1.6.3 vérifiée et candidate 1.6.4

- Branche distante `codex/preparation-1.6.3` : `3ac4f4f933d2cc268f090ad9a5b3f003b2a4bb8b`, CI [47093644637](https://github.com/aurelien8485838/BloquePub/actions/runs/47093644637) réussie, release ignorée. 276312 Java, 29 Python, 7 Rust, 48 JNI, 4 ABI, RustSec strict 1597 avis / 45 paquets / aucun avis affiché, Lint 0 erreur et 4 avertissements par variante. APK 2443697 octets SHA256 `a24249f433ad23bb3154346009ba56cb1b4b0ec551013f63a3c49a1a0868591f`, artefact 15711242715, CRC/SHA256/ELF/ZIP alignement vérifiés localement, v2 en CI. Recette Android toujours attendue.
- Candidate locale 1.6.4/26 sur ce commit : tests de robustesse, Net.copy, contrôle ZIP APK, inventaire Gradle et migration Gradle 8.14.8 à valider avec AGP 8.7.3. 336328 Java, 38 Python (dont 7 sur fixtures de rapports). Voir AUDIT-1.6.4.md. Pas de nouveau runtime/permission ; pas de push ni fusion ; main reste 1.6.1. CI, graphes réels et audit transitif, recette physique requis avant 1.7.0. Publication verrouillée.

## 1.6.4 vérifiée et candidate 1.7.0

- Branche distante `codex/preparation-1.6.4` : `31837db2a78636c98f144015e6613714b9051bfd`, CI [47095211838](https://github.com/aurelien8485838/BloquePub/actions/runs/47095211838) réussie, release ignorée. 336328 Java, 38 Python, 7 Rust, 48 JNI, RustSec strict 1597 avis / 45 paquets / aucun avis affiché. APK debug 2443693 octets SHA256 `d0a06b8322702c3ee3b67d24518bc5a4cb6fff97741025e85a12f0468ec23d84`, artefact 15713331721. Inventaires Gradle réels : aucun module runtime externe ; AGP 8.7.3 sur Gradle 8.14.8 validé. Dette compilation protobuf-java 3.22.3 (CVE-2024-7254) et audit transitif à résoudre avant publication.
- Candidate locale 1.7.0/27 : métadonnées GitHub strictes, digest API obligatoire, taille exacte <5 Mio, reçu privé, revalidation cache et avant installation, fournisseur en lecture seule sous verrou, versions et certificats stricts. Aucun changement du moteur ni permissions. 346403 Java et 41 Python ; CI et recette réelle nécessaires. Voir AUDIT-1.7.0.md. Main reste 1.6.1 ; aucune écriture distante et publication verrouillée. Pas de promotion stable sans recette physique et traitement de la dette compilation.

## 1.7.0 vérifiée et candidate 1.8.0

- Branche distante `codex/preparation-1.7.0`, commit `cae74ecec57be8ba062383365cd9e9fa0f13f5a1` : CI [47099585399](https://github.com/aurelien8485838/BloquePub/actions/runs/47099585399), 7 jobs réussis, release ignorée. 346403 Java, 41 Python, 7 Rust, 48 JNI, RustSec strict 1597 avis / 45 paquets / aucun avis affiché, Lint 0 erreur / 4 avertissements par variante. APK 2443697 octets, SHA256 `d14d4d44d601a87a27e7cb9bf83e084abdb50ca1c625b7d855f4e22e13369b5e`, artefact 15714297637, CRC/SHA256/ELF/ZIP contrôlés, signature v2 en CI. Risque résiduel protobuf-java d'outillage toujours ouvert, recette physique et mises à jour signées non réalisées.
- Candidate locale 1.8.0/28 sur cette base : style natif partagé, sections et titres d'accessibilité, texte adaptable, tailles tactiles, focus, état VPN explicite, labels des sélecteurs, garde installation ; 346403 assertions Java historiques et 51 tests Python (10 nouveaux statiques UI). Aucune nouvelle permission, dépendance ou image ; aucune modification du moteur ni du mécanisme de confiance des mises à jour. Voir AUDIT-1.8.0.md pour limites et recette. CI Android/Rust/RustSec, rendu réel, TalkBack et validation physique restent nécessaires. Main inchangée, pas de push ni fusion, publication officielle verrouillée.

## 1.8.0 auditée — identité V2 et simplification UX

- Sur demande du propriétaire, audit intégral du kit V2, 6 pages de charte, 18 SVG maquettes/promotion, 15 PNG applicatifs, couleurs, typographie, ressources Android, parcours et accessibilité ; voir `AUDIT-1.8.0-UI.md`. Conserver version 1.8.0/28, remplacer la candidate initiale non poussée. Base distante toujours `cae74ecec57be8ba062383365cd9e9fa0f13f5a1` (1.7.0). Marque et images intactes, interface allégée : une action principale, compteur réel contextualisé, détails repliables, statut READY seul en vert, contours et couleurs d'incident issus des tokens, dialogues/exclusions/rapports et consentement améliorés. Aucun changement moteur, permission ou dépendance. Fiche commerciale corrigée ; maquettes historiques non publiables en l'état.
- 346499 Java (96 nouvelles assertions sur 32 états UI), 65 Python (24 UI, 14 nouveaux par rapport à la première candidate), 40 fichiers Java analysés syntaxiquement sans résolution SDK. Patch cumulatif et ZIP contrôlés lors de la livraison ; CI et recette réelle, grandes polices, TalkBack, mode sombre, installation et mesures de ressources attendus. Aucune écriture distante, publication verrouillée. Ne pas considérer la 1.8.0 validée visuellement tant que les captures et essais physiques n'ont pas été examinés. Ne pas passer à 1.9.0 avant validation de cette candidate.

## 1.8.0 auditée vérifiée en CI et candidate bêta 1.9.0

- Distant `codex/preparation-1.8.0` : `1f405093072aa151e4c0c279fc22b1a898fbd28c`, CI [47106239004](https://github.com/aurelien8485838/BloquePub/actions/runs/47106239004), sept jobs réussis, release ignorée. 346499 Java, 65 Python, 7 Rust, 48 JNI, RustSec strict 1597 avis / 45 paquets / aucun avis affiché ; Lint 0 erreur, 12 avertissements par variante (8 nouveaux : six ressources inutilisées, deux Typos français). APK 2447817 octets SHA256 `45c880bec3e0c8397606cb12b83cfc5cf9fb266bad8cf18644abaebb98501c86`, artefact 15718652407 ; ZIP, ELF, CRC et empreintes vérifiés localement, signature v2 en CI. Inventaire Gradle runtime vide ; dette protobuf-java d'outillage toujours ouverte. Pas de recette physique ni validation visuelle instrumentée.
- Candidate locale 1.9.0/29 sur cette base : agrégats passifs sans copie de Snapshot, cadence endurance ancrée et bornée, PSS P50/P95 et échantillons valides, deltas sans tableaux temporaires, nettoyage six chaînes et locale Lint fr. 348883 Java, 65 Python ; identité V2 et interface auditée intactes, aucun changement des décisions de filtrage, permission, dépendance ou mise à jour. Voir AUDIT-1.9.0.md et docs/TEST-BETA-1.9.0.md. Préparation uniquement ; CI et essais réels nécessaires. Main toujours 1.6.1, aucune écriture distante, publication verrouillée. Ne pas passer à RC/stable sans résultats physiques et traitement des risques résiduels.

## 1.9.0 vérifiée et candidate 1.9.1 de prévalidation RC

- Branche distante `codex/preparation-1.9.0`, commit `7c30dcc3579e2cfec3f32e1cb2b629243fd33cfb` : CI [47108825133](https://github.com/aurelien8485838/BloquePub/actions/runs/47108825133) réussie, release ignorée. 348883 Java, 65 Python, 7 Rust, 48 JNI, 4 ABI ; RustSec strict 1597 avis / 45 entrées / aucun avis affiché. Lint XML 0 erreur / 4 avertissements historiques par variante ; les huit avertissements UI ont disparu. APK 2447345 octets, SHA256 `a85e58d7b7cfceb7055fd80e7ee2d5f835245ee1fb507744a054046d6a54f5d1`, artefact 15722130040, CRC/SHA256/ELF/ZIP contrôlés, signature v2 en CI. Graphe runtime vide ; protobuf-java 3.22.3, commons-compress 1.21 et commons-io 2.13.0 affectés par avis connus dans l'outillage. Voir AUDIT-1.9.1.md.
- Candidate locale 1.9.1/30 : migration AGP 8.13.2 (Gradle 8.14.8 inchangé), inventaire Maven structuré et audit OSV bloquant en CI, 20 tests Python supplémentaires (85 total) et 348883 Java. Aucun changement de moteur, UI, permissions, dépendance runtime ou ressources. CI, graphes, OSV réel et recette physique restent à effectuer. Le scan peut révéler d'autres risques à traiter. `docs/VALIDATION-RC.md` explicite la porte RC ; ne pas promouvoir en 2.0 RC tant que preuves et risques ouverts. Main reste 1.6.1 ; pas de push ni merge ; publication officielle verrouillée.

## Audit intégral — lot 4 provisoire (base 1.9.1)

- Base distante figée : `949a1a7d34f750f1da9024531abe1e29a52b30b7` ; Maven 12 composants affectés / 48 avis distincts, publication verrouillée. Correctifs cumulatifs 1–4, pas de changement de version.
- Lot 4 : borne d’édition des exceptions (32 768 caractères, 1 024 tokens de domaines, aucune troncature silencieuse ; anciennes valeurs conservées et réductibles), inventaire des applications hors thread UI avec déduplication par package, possibilité de retirer une exclusion enregistrée non visible, rejet des résultats obsolètes, consentement explicite avant ouverture du réglage d’installation de source inconnue. Branding et permissions inchangés.
- Rendu Android, TalkBack, grandes polices, rotation, fournisseur de packages lent et installation signée à vérifier. A-019 reste ouvert pour la génération des rapports sur UI ; A-006 reste ouvert pour les pics mémoire. Gestion edge-to-edge à valider avant migration targetSdk 36. Future protection anti-menaces documentée, pas implémentée. Voir le dossier externe de lot 4. Aucun push ni fusion.

## Audit intégral — lot 5, optimisation ciblée du parseur

- Base figée 1.9.1 `949a1a7d34f750f1da9024531abe1e29a52b30b7`, correctifs cumulés lots 1–5, version inchangée. Lecture des listes par blocs de 8192 octets, tampon de ligne fixe 4096 octets, limites historiques et grammaire préservées. Interruption contrôlée avant/après lecture, refus d'une lecture sans progression. 2158 nouvelles assertions (comparaison avec parseur témoin du lot 4). Benchmark JVM reproductible, pas de mesure PSS Android. Maven, licences, récupération VPN et recette physique restent ouverts. Pas de push, release verrouillée.

## Candidate expérimentale 1.9.2/31

Base distante 1.9.1 `949a1a7d34f750f1da9024531abe1e29a52b30b7` vérifiée, CI 47113141832 échouée sur Maven (12 composants / 48 avis). Consolidation des lots 1–5 et 18 versions de classpath épinglées ; 351187 assertions Java, 110 tests Python locaux. CI de la candidate et scan OSV réel attendus. Licences, revue restante et essais physiques ouverts. Pas de RC, pas de publication, voir AUDIT-1.9.2.md.

## 1.9.2 compilée — complément d'audit licences

CI 47147196302 du commit `512628f566b921c8d9269d46f1210aef203d63a8` : 7 jobs actifs réussis ; 351187 assertions Java, 110 tests Python, 7 tests Rust, 48 échanges JNI, 11 symboles JNI de production par ABI, 0 avis OSV sur 129 composants, aucun avis RustSec affiché, Lint 0 erreur et 4 avertissements historiques par variante. APK vérifié de 2373917 octets, artefact 15747791666. Verrou Cargo extrait de 15747721207 et identique au ZIP source. Le complément local ajoute une collecte de preuves par cible et archive `.crate`, avec tests simulés. Pas de changement versionName/versionCode ou moteur ; job indépendant `license-evidence`, release toujours verrouillée. Voir `docs/AUDIT-LICENCES.md`. Relecture distante impossible dans cette session : contrôler le HEAD et l'application avant push. La validation juridique, l'exécution réelle du job, l'intégrité Maven et la recette physique restent ouvertes.

## 1.9.2 — preuves de licence, premier résultat réel

Branche `codex/audit-licences-1.9.2`, commit `f58da70a02882475d47d5fddd6ac8ad56a73e948`, [CI 47170381416](https://github.com/aurelien8485838/Pepouze/actions/runs/47170381416) : sept jobs techniques réussis, licence échouée sur deux lacunes (`defmt 0.3.101`, `jni-sys-macros 0.4.1`), artefact 15758092061. OSV 129 composants, 0 affecté. Complément local : provenance VCS issue des archives vérifiées, récupération Git ciblée de la révision exacte pour ces deux identités, cinq tests supplémentaires (21 collecteur), aucune approbation automatique. CI réseau et examen humain nécessaires. Dépôt renommé Pepouze ; URL de mise à jour applicatives anciennes à corriger séparément. Version 1.9.2/31 inchangée, pas de publication, pas de push ni fusion.

### Complément documentaire licences (1.9.2)
Base ee6dce9a9b0ce59c4cc24e4cecf97b2976178f6d. Les deux lacunes defmt et jni-sys-macros disposent désormais de preuves amont exactes examinées et épinglées. Validation technique documentaire locale uniquement (22 tests + rejeu des blobs CI). CI attendue, autorisation juridique false, publication verrouillée. Migration des URL Pepouze toujours à traiter.

## 1.9.3/32 — migration du dépôt

Base `28b8189bd4595455469791a074f9dbe73b29668c`, CI 47193928719 : huit jobs actifs réussis, licence 44 entrées / zéro lacune documentaire, examen juridique ouvert. Candidate locale : URL canonique Pepouze, nom APK et paquet préservés, aucune autorisation de publication. Les anciennes versions peuvent nécessiter une mise à jour manuelle avec la même signature. CI et recette physique attendues.

## Candidate 1.9.4/33 — récupération VPN
Base distante `b6d30b27096c4a400d09ae6c649f524da0187a89`, CI 47198320019 réussie (8 jobs actifs). Correctif local : budget borné également sur échec de reconstruction, démarrages dupliqués sans remise à zéro, annulation à l’arrêt et à la révocation. 108 assertions JVM supplémentaires et un test statique Android. CI et recette physique requises ; politique de panne DNS prolongée inchangée. Audit Maven sur branche séparée, publication verrouillée. Voir AUDIT-1.9.4.md.

## Candidate 1.9.5/34 — continuité DNS
Base locale 1.9.4 non encore retrouvée sur GitHub ; dernière référence distante validée 1.9.3 `b6d30b27096c4a400d09ae6c649f524da0187a89`. Le watchdog ne ferme plus un tunnel fonctionnel pour panne amont prolongée ; état DNS perturbé partagé par l'accueil et la notification, y compris si TCP est dégradé. 108 assertions JVM supplémentaires et un test Python statique (135 tests au total), contrôles locaux réussis. CI des versions 1.9.4 et 1.9.5, essais physiques de panne DNS/portail captif et intégrité Maven nécessaires. Aucun push, publication verrouillée. Voir AUDIT-1.9.5.md.

## 1.9.6 — candidate locale partielle

Base distante confirmée cdec05872e63b84c646e225ceedd0f070be4d93c (CI 47218076680 success). Optimisation du parsing des domaines nus, tests différentiels et benchmark JVM ; version 1.9.6/35. Voir AUDIT-1.9.6.md. Validation Android, comparaison intégrale du tree, A-006/A-019 et chantier Maven toujours ouverts. Pas de publication ni passage à 1.9.7.

### 1.9.6/35 — lot 2 local
Préfiltre exact des longueurs de suffixes pendant la construction de Packed ; 20024 assertions différentielles supplémentaires, suites locales réussies. ABBA JVM synthétique : 56 845 640 → 36 191 992 octets alloués, médiane 310,1305 → 257,2545 ms, payload inchangé. Pas de mesure de pic vivant ou PSS. A-006 reste ouvert ; A-007 DNS/cache puis A-019 et Maven indépendant restent à traiter. Aucun push, aucune CI nouvelle revendiquée.

### 1.9.6/35 — lot 3 local
Cache DNS : évite le parsing sur hit exact, sans changement TTL/LRU ni validation des misses. 20 003 cas de régression supplémentaires, suites Java et contrôles Python réussis ; benchmark JVM 184 → 56 octets/hit. Voir AUDIT-1.9.6.md. Base ZIP lot2, distant non revérifié ; aucune publication. CI et mesures Android, profil mixte et A-006/A-019 restent ouverts.

### 1.9.6/35 — lot 4 local
Backoff TCP 1→5 s après trois cycles calmes, réveil sur file et cadence active 20 ms préservés ; traitement vide de l'adaptateur évité. Deux paires de benchmarks de 12 s : 22→8 polls, fake native ; suites Java et 135 Python réussies. HEAD de référence revérifié cdec05872e63b84c646e225ceedd0f070be4d93c. CI nouvelle et recette physique non exécutées. Prochain : rapports/UI A-019, profil mixte, A-006 et Maven indépendant. Voir AUDIT-1.9.6.md.

## 1.9.6 — lot 5 local
Préparation du rapport v2 hors UI, capture des champs et MemoryProbe au clic, garde globale et rejet des actions obsolètes à la pause. 137 tests Python, suites Java historiques, syntaxe Java, branding et supply-chain réussis ; aucune mesure de fluidité Android. Distant de référence confirmé cdec05872e63b84c646e225ceedd0f070be4d93c. Prochain : profil mixte DNS, coexistence index et Maven indépendant ; recette physique, CI et contre-audit requis. Voir AUDIT-1.9.6.md. Publication verrouillée.

## 1.9.6 — lot 6 local
Profil DNS mixte ABBA, 40 millions de consultations mesurées, 1/4 threads avec/sans diagnostics : allocations -47.2 à -54.5%, temps agrégé médian moyen -13.1 à -24.5%. Nouveau test concurrent 120000 consultations et saturation/expiration réussi, suites historiques préservées. Aucun changement applicatif. Base ZIP lot5, distant non revérifié. A-006, Maven indépendant, CI et recette physique restent ouverts. Voir AUDIT-1.9.6.md.

## 1.9.6 — lot 7 local
Scanner hosts sans regex, 512 assertions différentielles supplémentaires, suites locales réussies. Benchmark coexistence deux index ABBA sur 198577 domaines synthétiques et 22 embarqués : allocations -57,7% vs lot6, -67,8% vs 1.9.5 ; mémoire vivante quasiment inchangée. Liste distante inaccessible (DNS), A-006 reste partiel. Référence distante confirmée cdec05872e63b84c646e225ceedd0f070be4d93c. Maven indépendant, contre-audit et CI/Android restent ouverts. Voir AUDIT-1.9.6.md.

## 1.9.6 — lot 8 local (Maven)
Préparation A-008 sur base ZIP lot7, distant 1.9.5 cdec05872e63b84c646e225ceedd0f070be4d93c confirmé. Collecte manuelle sur branche indépendante, deux caches Gradle neufs, politique SHA-256 et test négatif préparés. Aucun fichier approuvé, aucune résolution réelle locale (Gradle absent). A-008 ouvert ; lancer CI d'audit autorisée, examiner provenance puis intégrer métadonnées revues. Contre-audit et recette Android restent à réaliser. Version et release verrouillée inchangées. Voir docs/AUDIT-MAVEN-CHECKSUMS.md.

## 1.9.6 — lot 9, candidate consolidée locale
Base distante codex/correction-1.9.5 cdec05872e63b84c646e225ceedd0f070be4d93c confirmée ; base de travail ZIP lot 8, manifeste conforme. Contre-audit ciblé des chemins modifiés, durcissement de la validation XML Maven (lecture bornée, texte inattendu, absence de seconde lecture, création exclusive). 144 tests Python et suites Java, branding et supply-chain réussis. Pas de nouvelle mesure de performance. CI complète, artefacts réels et recette Android requis ; A-006/A-008/A-019 restent ouverts. Pas de passage à 1.9.7 ni de publication. Voir AUDIT-1.9.6.md.

## 1.9.6 — lot 10 local
Durcissement des lectures HTTP bornées, 27 assertions nouvelles, suites locales réussies. Base distante c7459d6bfa8808e5943980836782898b6bd8ee4b, CI 47231921810 en cours lors du contrôle. Voir AUDIT-1.9.6.md. Publication verrouillée.

## Lot 12 — extension OSV
Base lot10 3d69ab2e09bd05c85222e68ddbe523f686fa5d98 ; CI Maven 47234395941 réussie. Extension locale du périmètre OSV, A-008 ouvert.

## Lot 12 — contre-vérification des origines
Base distante 0ab48eecc4b741bca684e07dc6f67098d5560059, CI 47347310972 réussie. Contre-vérificateur HTTPS et liaison SHA du rapport OSV au candidat ; 539 chemins validés, réseau DNS indisponible, preuves d'origine et scan OSV réel attendus. Aucun XML approuvé ; pas de publication.

## Lot 13 — recette comparative
Comparateur hors ligne des exports endurance et protocole A-006/A-019 ajoutés. Mesures Android réelles et preuves Maven A-008 encore attendues. Base distante 0c1c8a54c0eee0f17a9a15a6e71c9e9e84dc3c95, CI 47349563270 en cours lors du contrôle. Publication verrouillée.

## Lot 14 — première passe
Contre-audit et durcissement du comparateur de recette sur base c73e395b2ba6f752652e6b68327b8daab31b778b. Voir AUDIT-1.9.6.md. Ne pas assimiler les tests synthétiques à une validation physique ; provenance Maven non approuvée. Poursuivre contre-audit des sources historiques et des optimisations.

## Lot 14.2 — annulation des règles
Contre-audit ciblé du parseur/index, annulation après fermeture et aux frontières de construction/publication ; tests JVM et contrôles ciblés réussis. Base distante lot 13 c73e395b2ba6f752652e6b68327b8daab31b778b, CI 47350364734 success ; patch cumulatif incluant lot 14.1. Pas de validation Android physique ni approbation Maven. Voir AUDIT-1.9.6.md.

## Lot 14.3 — invalidation cache DNS
Base distante 500d00482e2ec1f575a8c4cdf1b996e318cd5aef, CI 47351907929 success. Correction des réponses positives conservées après NOERROR/NXDOMAIN complet non cacheable, tests de concurrence déterministes et JVM historiques. Voir AUDIT-1.9.6.md. Poursuivre cycle de vie VPN. A-006/A-008/A-019 ouverts.

## Lot 14.4 — cycle de vie VPN et workers TCP
Base distante d21614e7961969bcb8ebcc2f75137499eb08885f, CI 47354050097 : huit jobs actifs réussis. Files TCP scellées contre les insertions tardives ; erreurs VPN sérialisées sur MAIN et callbacks obsolètes gardés. Suites JVM, 354 assertions de cycle de vie, 174 tests Python et contrôles ciblés réussis. Android réel et coût du verrou non mesurés. A-006/A-008/A-019 restent ouverts. Voir AUDIT-1.9.6.md. Prochain : 14.5 transport TCP/Rust/JNI.

## Lot 14.5 — fermeture TCP et trames tronquées
Base distante dfd604a1a9933a86a5411f14b3cde997befc5e5a, CI 47355433358 huit jobs actifs réussis. Rejet immédiat des trames DNS incomplètes après lecture vide en CLOSE_WAIT, sans abandonner une réponse en cours. Tests IPv4/IPv6 simulés et suite JVM complète réussis. Voir AUDIT-1.9.6.md. Rust/JNI non modifiés et non compilés localement. A-006/A-008/A-019 ouverts. Prochain : 14.6 mémoire et ressources.

## Lot 14.6 — ressources d'actualisation
Base distante 4fc2ea544e0ae7803c872dfd5ff3dbf60d0a5e8d, CI 47356491113 en cours lors du contrôle. RefreshQueue retire les tâches annulées de la file ; test JVM déterministe de 1000 annulations, suites JVM et contrôles ciblés réussis. Pas de mesure Android ni préemption garantie des I/O. Voir AUDIT-1.9.6.md. Prochain : 14.7 UI/accessibilité/branding. A-006/A-008/A-019 ouverts ; publication verrouillée.

## Lot 14.7 — interface et export
Base distante f368a932d91433b46e4f56b1bfef0bacbd10b938, CI 47357332594 en cours au contrôle initial. Diagnostic obsolète invalidé après pause ; boutons d'export synchronisés avec le sélecteur de destination. 176 tests Python et contrôles branding/supply-chain réussis ; validation Android réelle requise. Voir AUDIT-1.9.6.md. Prochain : 14.8 confidentialité et sécurité transversale. A-006/A-008/A-019 ouverts, publication verrouillée.

## Lot 14.8 — confidentialité et sécurité transversale
Base distante 0f5b4b1f14331092374fa90629ae1540335ee2d5, CI 47358138493 en cours au dernier contrôle. Contrat source manifeste/provider/sauvegarde renforcé ; 8 nouveaux tests (10 mutations rejetées), 184 tests Python et suites JVM réussis. Aucun changement applicatif. Contrôles Android réels et Maven indépendant encore nécessaires. Voir AUDIT-1.9.6.md. Prochain : 14.9 cohérence documentaire. A-006/A-008/A-019 ouverts ; publication verrouillée.

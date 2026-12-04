# Dossier de validation — Pépouze 1.9.6 / 35

État au 4 décembre 2026, socle 14.10 et préparation locale 15.2. Candidate non diffusable. Référence distante avant ce nouveau lot : branche `codex/preparation-1.9.6`, commit `a975e22718eea4699f57f6b9e7b8e819e959b376` (15.1). Ne pas confondre cette référence avec le futur commit intégrant ce document.

## État et preuves

- Socle 14.10 : CI [61](https://github.com/aurelien8485838/Pepouze/actions/runs/47362675205), huit jobs actifs réussis, release et Maven candidat ignorés. Archive APK 15856645324 SHA-256 `d119fac7e847048c21750afd71c1a925a81fca50120e68efeaba5ea680e62660`, archive Lint 15855699944 SHA-256 `b3849f4e26151c9658272520797bef3d93a20fd0a39ec949c97226634e483170`, archive licences Rust 15854667249 SHA-256 `f74e1ddf2aca156c01a5970cb5a20fc2b1d83b71e81724f4b1840fae66f403bd` : les trois empreintes correspondent aux métadonnées GitHub. APK interne 2 374 621 octets, SHA-256 `f1c0a2025fed028b4881cecb07c4fd5db09d87aaba9505093a4ee489807a1d88` conforme au fichier d’empreinte, CRC et absence de doublons vérifiés, quatre bibliothèques natives présentes. Rapports Lint XML : 0 erreur, 4 avertissements par variante. Pas de nouvelle vérification indépendante de signature/alignement ni de manifeste fusionné dans cet environnement. Ces preuves portent sur le socle 14.9, pas sur le nouveau delta.
- Lot 15.1 : extension du modèle `SelfTest.Report`, cinq états et trois scopes ; JSON portable testé localement. Suite JVM complète (code 0), 184 tests Python, branding et supply-chain réussis. Relecture indépendante du JSON (Python) avec caractères de contrôle et Unicode, sérialisation UTF-8 explicite du fixture. Pas d’export JSON depuis l’interface Android à ce stade ; aucun changement moteur, permission ou dépendance. CI du nouveau delta requise.

- API minimale 26, cible et compilation 35, Java cible 17, package historique `fr.bloquepub.app`. APK universel arm64-v8a, armeabi-v7a, x86, x86_64.
- CI [59](https://github.com/aurelien8485838/Pepouze/actions/runs/47358138493) : huit jobs actifs réussis, release ignorée (lot 14.7).
- CI [60](https://github.com/aurelien8485838/Pepouze/actions/runs/47359348142) : sept jobs réussis au dernier contrôle, dependency-audit encore en cours ; ne pas assimiler à une réussite globale. APK de test [15854410449](https://github.com/aurelien8485838/Pepouze/actions/runs/47359348142/artifacts/15854410449), Lint et sécurité [15852294842](https://github.com/aurelien8485838/Pepouze/actions/runs/47359348142/artifacts/15852294842). Voir rapport d'audit courant et vérifier les preuves sur la révision exacte proposée à la promotion.
- Lot 14.8 : 184 tests Python et suites JVM réussis selon le journal historique ; les tests source de confidentialité ne remplacent pas le contrôle du manifeste fusionné ni les essais Android.
- CI Maven [50](https://github.com/aurelien8485838/Pepouze/actions/runs/47234395941) : collecte candidate, rejeu strict sur cache vierge, rejet attendu du JAR AGP modifié. 310 coordonnées, 539 artefacts recensés ; XML non approuvé. Le scan OSV historique de 129 coordonnées ne couvre pas ce périmètre élargi. Exécuter `audit-maven-expanded.py` et `review-maven-origins.py` ; examiner résultats, signatures/provenance et exceptions avant adoption humaine. Aucun fichier de vérification approuvé ne doit être fabriqué.

- Lot 15.2 : 22 contrôles Java hors ligne (10 ajoutés), 1 observation INFO, 2 DoH SKIP sans consentement, 4 contrôles JNI existants sur Android non réexécutés localement. Suite JVM complète et 184 tests Python, branding et supply-chain réussis. CI 62 : 7 jobs actifs réussis et android-build en cours lors du contrôle ; CI du delta à réaliser. Aucun changement de moteur ni permission.

## Portes de validation restantes

| Chantier | Preuve exigée avant clôture |
|---|---|
| A-006, A-007 | Mesures comparatives mémoire et chargement sur Android, conditions et données brutes conservées |
| A-008 | Audit OSV élargi réel, contrôle indépendant de provenance, approbation humaine des empreintes, compilation stricte et test négatif |
| A-014 | Revue humaine des licences et obligations des composants distribués |
| A-019 | CPU, autonomie, latences DNS, fluidité et endurance comparées sur appareil |
| VPN et UI | UDP/TCP IPv4/IPv6, changements réseau, reprise, rotation, TalkBack, grandes polices, exports et annulations |
| Sécurité APK | Manifeste fusionné, permissions effectives, signature officielle, mise à jour et anti-downgrade sur appareil |
| Publication | Autorisation explicite après examen des preuves ; release reste verrouillée |

Protocole de mesures : `TEST-PERF-1.9.6.md` (dans docs). Voir également `VALIDATION-RC.md` pour les critères historiques toujours applicables. Ne pas présenter les mesures JVM synthétiques comme des résultats physiques. Une CI verte ne garantit ni absence de vulnérabilité ni absence de fuite ou de régression.

## Suite immédiate

Le socle technique 14.10 est documenté ci-dessus ; cela ne clôture pas les portes de publication. Poursuivre le lot 15.4 après validation CI du lot 15.3, selon [le contrat du centre d’audit](AUDIT-EMBARQUE.md). Les lots de cyberprotection et de diagnostic Android sont inscrits à la feuille de route et ne sont pas livrés. Conserver 1.9.6 / 35 ; aucune promotion ou publication sans décision explicite.


## Lot 15.3 — benchmarks embarqués

Lot 15.3 : dix benchmarks synthétiques exécutés par le worker du centre de tests ; 256 préchauffages et 2048 mesures par contrôle, sauf index (512 domaines, 4 préchauffages et 32 mesures). Protocole 1, nanosecondes, percentiles nearest-rank, cumul des durées unitaires, résultats INFO sans seuil, FAIL si assertion, SKIP si annulation. Aucun trafic ou compteur de production. Les détails sont des chaînes clé=valeur dans le rapport v1, pas encore des métriques JSON typées. Le CPU de campagne reste global au thread, pas par benchmark. Les mesures incluent le coût de la vérification, du chronométrage et des allocations éventuelles ; pas de débit réseau ni de preuve de latence Android/TUN. Suite JVM et contrôles Python/branding/supply-chain réussis localement. CI du delta et recette Android nécessaires. Prochain : 15.4 mémoire, stabilité et sécurité.

# Dossier de validation — Pépouze 1.9.6 / 35

État au 4 décembre 2026, lot 14.9 documentaire. Candidate non diffusable. Référence source avant ce lot : branche `codex/preparation-1.9.6`, commit `df2ec0991888fc31a81a5e83aeb33f219128a33c`. Ne pas confondre cette référence avec le futur commit intégrant ce document.

## État et preuves

- API minimale 26, cible et compilation 35, Java cible 17, package historique `fr.bloquepub.app`. APK universel arm64-v8a, armeabi-v7a, x86, x86_64.
- CI [59](https://github.com/aurelien8485838/Pepouze/actions/runs/47358138493) : huit jobs actifs réussis, release ignorée (lot 14.7).
- CI [60](https://github.com/aurelien8485838/Pepouze/actions/runs/47359348142) : sept jobs réussis au dernier contrôle, dependency-audit encore en cours ; ne pas assimiler à une réussite globale. APK de test [15854410449](https://github.com/aurelien8485838/Pepouze/actions/runs/47359348142/artifacts/15854410449), Lint et sécurité [15852294842](https://github.com/aurelien8485838/Pepouze/actions/runs/47359348142/artifacts/15852294842). Voir rapport d'audit courant et vérifier les preuves sur la révision exacte proposée à la promotion.
- Lot 14.8 : 184 tests Python et suites JVM réussis selon le journal historique ; les tests source de confidentialité ne remplacent pas le contrôle du manifeste fusionné ni les essais Android.
- CI Maven [50](https://github.com/aurelien8485838/Pepouze/actions/runs/47234395941) : collecte candidate, rejeu strict sur cache vierge, rejet attendu du JAR AGP modifié. 310 coordonnées, 539 artefacts recensés ; XML non approuvé. Le scan OSV historique de 129 coordonnées ne couvre pas ce périmètre élargi. Exécuter `audit-maven-expanded.py` et `review-maven-origins.py` ; examiner résultats, signatures/provenance et exceptions avant adoption humaine. Aucun fichier de vérification approuvé ne doit être fabriqué.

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

Lot 14.10 : consolidation finale, vérification du commit intégrant 14.9, réexécution des suites disponibles, revue des artefacts et des écarts. Conserver 1.9.6 / 35 ; aucune promotion à 1.9.7 ou 2.0.0 sans décision explicite. Les validations physiques et cryptographiques restent ouvertes même si les dix passes documentaires et techniques sont réalisées.

# Critères de validation — Pépouze 1.4.1 (non diffusable)

| Contrôle | Critère | État |
|---|---|---|
| Base 1.4.0 | Commit 809cd2e; deux workflows verts | Confirmé sur GitHub |
| Java 1.4.1 | Suites historiques + état TCP et défauts simulés | 20 540 assertions locales réussies |
| Python | Contrôles APK/ELF | 8 tests locaux réussis |
| Branding | 24 XML, 15 PNG, contrastes | Contrôle statique local réussi |
| Workflow unique | Tests Rust/JNI, 4 ABI, Lint Debug/Release, APK universels | À exécuter |
| APK | Quatre ABI, alignements ELF/ZIP, signature Debug, taille < 5 Mio, SHA-256 | À exécuter |
| Repli | UDP maintenu, TCP local bloqué sans dérivation, état explicite | Tests de transitions et workers simulés réussis; Android à tester |
| Filtrage | Corpus réel, faux positifs, exceptions, actualisation | À tester; corpus synthétique validé |
| Appareils | Android 8+, Redmi, DNS UDP/TCP, IPv4/IPv6, 16 Kio, migration | À tester |
| Ressources | PSS, batterie, latence, endurance | À mesurer |
| Sécurité | Audit et traitement des risques, mise à jour invalidée | À poursuivre |
| Publication | Signature officielle et validation complète | INTERDITE |

Le job release reste désactivé (`if: ${{ false }}`). Les résultats CI 1.4.0 ne valident pas la 1.4.1. Voir AUDIT-1.4.1.md et docs/TEST-UNIFIE-1.4.1.md.

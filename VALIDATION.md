# Critères de validation — Pépouze 1.4.0 (non diffusable)

| Contrôle | Critère | État |
|---|---|---|
| Base 1.3.6 corrigée | Commit 599560e; 2 workflows verts, 2 APK | Confirmé sur GitHub |
| 1.3.6 Lint | Zéro erreur | Confirmé, 4 avertissements graphiques par variante |
| Java 1.4.0 | Suites historiques + filtrage | 20 412 assertions locales réussies |
| Python 1.4.0 | Contrôles APK/ELF | 8 tests locaux réussis |
| Branding | 24 XML, 15 PNG, contrastes | Contrôle statique local réussi |
| CI Android 1.4.0 | Lint, Debug, Release, APK normal sans .so | À exécuter |
| CI TCP 1.4.0 | Rust/JNI, 4 ABI, alignements et APK | À exécuter |
| Filtrage | Corpus réel, faux positifs, exceptions, actualisation | À tester; corpus synthétique validé |
| Appareils | Android 8+, Redmi, DNS UDP/TCP, IPv4/IPv6, 16 Kio | À tester |
| Ressources | APK < 5 Mio; PSS, batterie, latence, endurance | À mesurer |
| Sécurité | Audit et traitement des risques, mise à jour invalidée | À poursuivre |
| Publication | Signature officielle et validation complète | INTERDITE |

Le job release reste désactivé (`if: ${{ false }}`). La 1.3.6 corrigée ne valide pas la 1.4.0. Voir AUDIT-1.4.0.md et docs/TEST-FILTRES-1.4.0.md.

# Critères de validation — 1.3.6 (pas une autorisation de diffusion)

| Contrôle | Critère | État |
|---|---|---|
| Base 1.3.5 GitHub d946684 | Android CI 46975376606 et TCP experimental 46975376543 | Réussis, résultats antérieurs |
| Base 1.3.5 sur Redmi | Installation, activation, compteurs, connexion Internet | Confirmés par captures et retour utilisateur; transport TCP et pubs non vérifiés |
| Java 1.3.6 | Suite complète | 384 assertions, 260 000 entrées aléatoires/mutées, 40 000 mises à jour concurrentes des compteurs; exécutés localement |
| Python 1.3.6 | Contrôles APK/ELF | 8 tests locaux réussis |
| JNI 1.3.6 | Déclarations Java et test natif | Java compilé; exécution Rust/JNI à faire en CI |
| CI Android 1.3.6 | lintDebug, assembleDebug, assembleRelease, APK normal sans .so | À exécuter |
| CI TCP 1.3.6 | Rust 7 tests existants, 16 échanges simples + 32 pipelinés attendus, 4 ABI, ELF/ZIP 16 Kio | À exécuter |
| Packaging expérimental | APK distinct, quatre .so, signature, empreinte et ZIP aligné | À exécuter |
| Diagnostic | Compteurs corrects par transport, copie locale, PSS, pas de régression | Tests Java de logique réussis; Android à tester |
| Android TCP | Test contrôlé Termux, pipeline, saturation, réseau et veille | À tester |
| Appareils | Android 8 à versions récentes, HyperOS, autres marques, pages mémoire 16 Kio | À tester |
| Ressources | APK < 5 Mio visé, mémoire, batterie, latence, endurance 7 jours | À mesurer |
| Efficacité | Blocage contrôlé, faux positifs, applications légitimes, exceptions | À tester |
| Sécurité | Audit source/dépendances/licences, permissions, mise à jour invalide | À poursuivre |
| Signature officielle | Clé privée hors dépôt, contrôles apksigner, mises à jour réelles | À faire |
| Publication | Aucun P0/P1 connu, aucun risque élevé non traité, tests verts | INTERDITE |

Le job release ne peut pas se déclencher (`if: ${{ false }}`). Les résultats 1.3.5 ne valident pas 1.3.6. Voir docs/DIAGNOSTICS-1.3.6.md.

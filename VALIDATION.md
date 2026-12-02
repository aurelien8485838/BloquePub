# Critères de validation — 1.3.5 (pas une autorisation de diffusion)

| Contrôle | Critère | État |
|---|---|---|
| CI Android 1.3.4 après correctifs | Build/Lint réussis, APK debug | Validé sur GitHub commit b0ed469, 0 erreur Lint, 5 avertissements |
| CI TCP 1.3.4 | Rust/JNI hôte et 4 ABI | Validé sur GitHub commit b0ed469 (ancien prototype) |
| Java 1.3.5 | Tous les tests existants et nouveaux | 289 assertions, 260 000 entrées aléatoires/mutées, exécutés localement |
| Scripts de contrôle 1.3.5 | Tests Python | 8 tests exécutés |
| CI Android 1.3.5 | lintDebug, assembleDebug, assembleRelease, vérification native-free | À exécuter |
| CI TCP 1.3.5 | Rust 4 sockets IPv4/IPv6, JNI smoke réel, 16 échanges, 4 ABI, ELF/ZIP 16 Kio | À exécuter |
| Packaging expérimental | APK Debug distinct, quatre .so, signature, ZIP aligné | À exécuter |
| TCP Android | Matrice docs/TEST-TCP-ANDROID.md | À tester |
| Réseau | Captif, DNS privé, Wi-Fi/5G, IPv4/IPv6, avion, pertes, retransmission, fragmentation | À tester; certains cas non pris en charge |
| Appareils | Android 8 à versions récentes, Redmi HyperOS, autres marques | À tester |
| Ressources | APK < 5 Mo visé; RAM/batterie/latence, endurance 7 jours | À mesurer |
| Efficacité | Domaines de référence, faux positifs, applications légitimes, exceptions | À tester |
| Sécurité | Audits source/dépendances/licences, données, permissions, mise à jour invalide | À faire |
| Signature officielle | Clé privée hors dépôt, contrôles apksigner, mises à jour réelles | À faire |
| Publication | Aucun P0/P1 connu, aucun risque élevé non traité, tests verts | INTERDITE |

Les résultats des versions précédentes ne valident pas la 1.3.5. Le job release ne peut pas se déclencher (`if: ${{ false }}`). Ne pas publier de tag avant la décision de validation finale.

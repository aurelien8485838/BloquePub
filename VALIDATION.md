# Validation avant diffusion

Ce document définit les critères de sortie, pas des résultats acquis.

| Contrôle | Critère attendu | État |
|---|---|---|
| Java autonome | 210 assertions et 240 000 entrées aléatoires/mutées sans exception | Exécuté |
| CI Android | lintDebug, assembleDebug et assembleRelease réussis | À exécuter |
| APK | installation Android 8, 11, 13, 15 et versions récentes | À tester |
| Redmi Note 14 Pro 5G | activation, arrêt, révocation, veille, redémarrage | À tester |
| Réseau | Wi-Fi, données mobiles, bascule, IPv4/IPv6, mode avion | À tester |
| DNS | domaines autorisés/bloqués, réponses tronquées, DNS privé, TCP | À tester; TCP non pris en charge |
| Exceptions | application exclue et domaine autorisé | À tester |
| Mises à jour | APK correct, mauvaise clé, mauvais hash, version ancienne, téléchargement interrompu | À tester |
| Ressources | APK < 5 Mo visé; mesurer RAM et batterie sur 24 h | À mesurer |
| Signature | clé privée conservée hors dépôt, APK vérifié par apksigner | À faire |

| Cache et reprise | TTL, éviction, changement réseau, erreurs lecture/écriture, arrêt pendant reprise | Java cache validé; Android à tester |

## Décision de diffusion
Ne pas diffuser le debug. Corriger les erreurs de CI et les régressions réseau avant publication. Le filtrage DNS ne peut pas garantir le blocage de toutes les publicités. L'installation des mises à jour nécessite une confirmation Android. La distribution hors Play peut être soumise aux exigences de vérification des développeurs Android selon le pays et la date.

| Circuit de panne | 3 échecs, temporisation, sonde unique, reprise, changement réseau | Tests Java réussis; watchdog et cycle VPN à tester sur Android |

| Cadrage DNS/TCP | Segmentation, limites, EOF | Java validé; transport non intégré |
| Prototype smoltcp | Tests hôte IPv4/IPv6 | Non exécutés |
| Extensions IPv6 | Padding et fragments atomiques | Java validé; TUN à tester |

| Sessions TCP Java | limite, timeout absolu, réponses, concurrence, fermeture | 32 assertions réussies |
| Pont JNI | test hôte avec -Xcheck:jni, échanges TCP réels | déclarations Java compilées; natif non exécuté |
| NDK 4 ABI | compilation croisée des bibliothèques expérimentales | CI configurée, non exécutée |

| Adaptateur de transport Java | transport simulé, réponses tardives, écritures partielles, saturation | 37 assertions réussies |
| Adaptateur JNI NativeTransport | compilation Java, cycle natif et paquets réels | Java compilé; Rust/JNI non exécutés |
| Sessions natives multiples | interface partagée, IPv4/IPv6 simultanés | non implémentées |

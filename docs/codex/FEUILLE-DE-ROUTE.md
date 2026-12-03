# Feuille de route

| Version | Objectif | Critère de passage |
|---|---|---|
| 1.6.1 | RustSec, chaîne de compilation, épinglage et Node24 | CI complète, résultat scanner réel, alertes traitées, APK vérifié |
| 1.6.2 | Robustesse VPN, paquets et fragmentation IP | Analyse des risques, limites strictes, tests malformés/différentiels, aucune fuite de filtrage ; réassemblage seulement si maîtrisé |
| 1.6.3 | Protection des données et durcissement Android | Audit permissions, composants exportés, fichiers, sauvegardes, rapports et cycle de vie |
| 1.6.4 | Tests de sécurité approfondis | Fuzzing, dépendances Gradle/Android, régressions et limites documentées |
| 1.7.0 | Mises à jour sécurisées GitHub | Signature, provenance, SHA256, versions, anti-downgrade et échecs testés ; publication verrouillée |
| 1.8.0 | Interface Pépouze V2 | Ergonomie, accessibilité, clair/sombre, ressources originales, légèreté |
| 1.9.0 | Bêta complète | Recette multi-appareils, réseaux, autonomie et retours |
| 2.0.0 RC | Validation finale | Critères mesurés, sécurité, signature officielle, décision humaine |
| 2.0.0 | APK universel stable | Autorisation explicite de publication après validation RC |

Le passage à la version suivante ne dispense pas de la recette physique : UDP/TCP v4/v6, blocage volontaire, exceptions, exclusions, transitions réseau, veille, reboot, endurance comparative et mesure mémoire. Ne pas fusionner plusieurs jalons pour masquer des échecs. Voir HISTORIQUE.md et docs/TEST-*.md.

## Préparation de la 1.6.2

Après validation du correctif 1.6.1 sur GitHub Actions, mesurer et harmoniser les contrôles d'entrée IP dans `DnsVpn`, `Packet`, `TcpIpPacket` et les diagnostics. Le chemin UDP contrôle actuellement la présence du checksum IPv6. Le chemin TCP vérifie son checksum, celui de l'en-tête IPv4 et des contraintes supplémentaires de taille, de drapeaux et d'adresses. Vérifier les garanties de la frontière TUN et les implications de compatibilité avant de durcir les règles UDP, notamment le checksum UDP nul autorisé en IPv4 et les options IPv4. Conserver un rejet borné des vrais fragments et les cas IPv6 atomiques pris en charge.

Recette proposée : comparer les décisions d'acceptation et les catégories de rejet, couvrir les limites exactes de longueur et de MTU, les checksums par famille, les chaînes d'extensions et les fragments, puis vérifier sur Android le DNS filtré UDP/TCP v4/v6, les exceptions et le repli visible. Conserver les adresses et ports de destination attendus et les plafonds de files. Mesurer aussi la récupération VPN après transitions réseau et révocation, en s'appuyant sur les protocoles physiques existants.

Une candidate locale isolée 1.6.2/24 met en œuvre la validation UDP et ses régressions. La promotion du jalon attend les validations indiquées dans `ETAT.md` et la recette Android de `AUDIT-1.6.2.md`.

## Porte de prévalidation 1.9.1

Après la bêta 1.9.0, une étape de durcissement de l’outillage est nécessaire : migration AGP, audit Maven OSV bloquant et fiche de preuves RC. Ne pas appeler cette version 2.0.0 RC : les résultats CI et physiques restent à obtenir. Ne pas désactiver les contrôles pour masquer une alerte. Voir `docs/VALIDATION-RC.md`.

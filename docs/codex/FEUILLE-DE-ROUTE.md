# Feuille de route — candidate 1.9.6

Priorité : après consolidation technique du socle 14.10, chantier 15 (centre d’audit embarqué). Les portes physiques, Maven, licences et signature du [dossier courant](../VALIDATION-1.9.6.md) restent ouvertes. Les jalons versionnés ci-dessous sont historiques, pas des versions à réintégrer.

## Programme cible élargi — audit embarqué et cyberprotection

Ordre de travail retenu pour la préparation : renforcer les moyens de validation, puis étudier et développer les protections élargies. La portée de la première diffusion et le numéro de version publique restent soumis à décision explicite ; ne pas promouvoir automatiquement la candidate 1.9.6/35. Toute nouvelle permission/dépendance exige justification et accord. Ne pas réintroduire de coût permanent de diagnostic ni de collecte de navigation.

| Lot | Périmètre | Critère de passage |
|---|---|---|
| 15.1 | Modèle des résultats et format structuré | États distincts, identifiants stables, durées et scopes, JSON portable testé (socle local réalisé) |
| 15.2 | Extension des tests fonctionnels | Filtrage, DNS, IPv4/v6, TCP et cas dégradés ; dix contrôles supplémentaires réalisés localement, CI et recette Android à confirmer |
| 15.3 | Mesures et benchmarks | Protocoles bornés, médiane/percentiles, conditions et unités ; aucune attribution abusive au VPN |
| 15.4 | Diagnostics mémoire, stabilité et sécurité | Observations locales et contrôles accessibles, limites Android explicites |
| 15.5 | Interface Audit & Diagnostic | Clair/sombre, accessibilité, progression, annulation et restauration |
| 15.6 | Exports TXT/JSON/CSV/ZIP | Consentement explicite, schémas versionnés, UTF-8, intégrité, échecs et confidentialité testés |
| 15.7 | Comparaison de campagnes | Compatibilité des contextes, données manquantes et comparaisons non valides signalées |
| 15.8 | Validation du centre | Suites hôte/CI puis recette Android ; pas de régression du moteur |
| 16 | Cyberprotection DNS | Étude puis intégration de sources de domaines malveillants ; provenance, licences, faux positifs, actualisation sûre et coût mesuré |
| 17 | Diagnostic de sécurité Android | Bilan volontaire des applications visibles et configurations accessibles ; contrôle guidé si API indisponible ; pas de verdict d’infection sans preuve |
| 18 | Tests embarqués de cyberprotection | Corpus synthétiques bénins, contrôles d’actualisation, exceptions et limites, rapports sans données personnelles par défaut |
| 19 | Harmonisation UI | Interface cohérente, états et limites lisibles, branding V2 préservé |
| 20 | Audit et optimisation finale | Non-régression, analyse de coût et clôture des portes techniques ; aucune optimisation spéculative |
| 21 | Recette, signature et décision de publication | Mesures physiques, preuves Maven/licences, installation et signature officielles ; autorisation explicite |

Le lot 16 couvre anti-phishing/smishing à l’ouverture d’un lien, malvertising, domaines malveillants et C2 connus, faux sites de mise à jour. Le lot 17 couvre les indices PUA/PUP/adware, les permissions et configurations à risque, applications visibles sans lanceur, navigateur/lanceur par défaut, accessibilité, superposition et administration ; fraude téléphonique, trojans bancaires et empreintes/certificats restent conditionnés par faisabilité et preuve de valeur. Aucun module spécialisé n’est encore livré. La section historique de protection élargie conserve ses contraintes ; son placement après 2.0 n’est plus l’ordre de préparation envisagé, sans engagement de calendrier ou de version publique.

Contrat du centre : [AUDIT-EMBARQUE.md](../AUDIT-EMBARQUE.md).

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

## Après stabilisation 2.0 : protection Android élargie (demande du propriétaire)

Étudier, sans engagement de version ni promesse de couverture totale, une protection DNS contre les domaines malveillants connus (phishing/smishing à l’ouverture d’un lien, malvertising, faux sites de mise à jour, serveurs C2 de trojans/spyware), en mutualisant le moteur existant et après validation des sources, licences, faux positifs et coût mémoire. Distinguer blocage d’un domaine et détection d’une application malveillante. Les connexions par IP, DNS propres aux apps et attaques purement locales peuvent échapper au filtre.

Puis étudier un bilan local à la demande : lanceur et navigateur par défaut, PUA/PUP et adware, applications visibles sans activité de lancement, permissions à risque, abus d’accessibilité, superposition, administration d’appareil, fraude téléphonique, trojans bancaires. Respecter les restrictions de visibilité Android et indiquer les contrôles impossibles ou guidés. Une permission sensible ou une application sans icône ne prouve pas une infection. Éventuelle analyse d’empreintes/certificats seulement si les bénéfices, la provenance des signatures et les coûts sont démontrés. Aucun accès aux SMS, surveillance intrusive, MITM, télémétrie, service permanent supplémentaire ou nouvelle permission sans validation explicite. Aucun de ces modules n’est implémenté par le lot 4.

## 1.9.6 — optimisation mesurée (en cours)

Candidate partielle : parsing des lignes simples (A-007). Avant clôture : mesurer les listes réelles, pics de reconstruction et coexistence des index (A-006), allocations DNS/cache et UI, CPU/réveils (A-019), CI et recette physique comparative. Traiter séparément les empreintes Maven avec preuves indépendantes, sans approbation automatique. Voir AUDIT-1.9.6.md. Publication verrouillée.

Lot 2 : préfiltre de longueurs pendant construction de l'index, benchmark ABBA et régressions différentielles réussis localement. Mesurer coexistence et pic réel, listes denses, DNS/cache et A-019 ; ne pas assimiler allocations cumulées et PSS. Voir AUDIT-1.9.6.md.

Lot 3 : optimisation hits DNS, tests et benchmark JVM réussis. Mesurer trafic mixte et contention avant clôture ; poursuivre CPU/réveils et UI, coexistence des index, Maven indépendant et recette CI/Android.

Lot 4 : cadence TCP inactive adaptative, traitement vide supprimé, tests hôte IPv4/IPv6 réussis ; mesurer CPU/veille et retransmissions sur Android. A-019 rapports/UI, A-006, profil DNS mixte et Maven restent ouverts. Publication verrouillée.

Lot 5 : préparation asynchrone des rapports (A-019 partiel), contrôles statiques et historiques réussis ; mesurer latences UI, vérifier rotation/pause et exports Android. Poursuivre profil DNS mixte, A-006 et Maven indépendant avant consolidation ; ne pas publier.

Lot 6 : profil mixte DNS et concurrence JVM validés, sans changement moteur ; latences individuelles, trafic réseau réel et ART restent à mesurer. Poursuivre A-006 coexistence et pic mémoire puis Maven indépendant et consolidation. Publication verrouillée.

Lot 7 : scanner hosts et benchmark coexistence deux index sur JVM, A-006 partiel (liste distante indisponible, PSS et pic Android non mesurés). Poursuivre empreintes Maven sur branche indépendante, contre-audit et recette ; publication verrouillée.

Lot 8 : collecte Maven A-008 préparée sur branche indépendante, contrôle strict et négatif à exécuter en CI ; preuve de provenance et approbation humaine avant intégration du XML. Ne pas fermer A-008 sans ces preuves. Contre-audit de tous les lots, A-006/A-019 et recette physique restent ouverts. Publication verrouillée.

Lot 9 : contre-audit ciblé du delta et durcissement Maven local, 144 tests Python et suites Java réussis. Candidate consolidée pour CI de développement ; contre-audit intégral et validation physique restent incomplets. Exécuter CI sur branche de préparation, audit Maven sur branche dédiée et recette comparative Android avant clôture. A-006/A-008/A-019 restent ouverts ; publication verrouillée.

Lot 10 : durcissement Net.copy et checkedBody, tests HTTP et suites locales réussis ; attendre preuves CI exactes et recette Android, A-006/A-008/A-019 ouverts.

Lot 12 : exécuter audit OSV étendu puis authentification indépendante ; aucune approbation automatique.

Lot 12 complément : exécuter review-maven-origins.py et audit-maven-expanded.py sur poste connecté indépendant, examiner les écarts et signatures, approbation humaine avant intégration du XML et replay strict. Tests des outils intégrés en CI ; A-008 ouvert. Poursuivre recette physique A-006/A-019 sans changer de version.

Lot 13 : appliquer docs/TEST-PERF-1.9.6.md, comparer les rapports avec scripts/compare-endurance.py ; ne pas fermer A-006/A-019 sans mesures physiques, ni A-008 sans preuves indépendantes.

Lot 14, première passe : comparateur durci ; poursuivre contre-audit du moteur, des interactions et des preuves CI. A-006/A-008/A-019 ouverts ; aucun passage de version ni publication.

Lot 14.2 : contrôles d'annulation parseur et construction, suites JVM réussies ; approfondir cache DNS et concurrence, moteur VPN, Rust/JNI et validation Android/Maven. Ne pas clôturer A-006/A-008/A-019.

Lot 14.3 : invalidation conservatrice du cache positif après réponse complète NOERROR/NXDOMAIN, tests de concurrence. Poursuivre lot 14.4 (cycle de vie VPN, générations et annulations). Validation Android et Maven toujours requise.

Lot 14.4 : scellement des files TCP et garde de callbacks de service, tests JVM et statiques réussis ; vérifier révocation/rechargement et changements de réseau sur Android. Poursuivre 14.5 transport TCP/Rust/JNI. A-006/A-008/A-019 ouverts, publication verrouillée.

Lot 14.5 : adaptateur TCP durci contre les trames incomplètes en CLOSE_WAIT ; tests JVM réussis. Confirmer FIN et réutilisation des slots sur Android réel. Poursuivre 14.6 mémoire et ressources, puis autres passes finales. A-006/A-008/A-019 ouverts ; publication verrouillée.

Lot 14.6 : rétention des tâches d'actualisation annulées corrigée, test déterministe JVM. Confirmer annulations et replanifications JobService sur Android et réaliser les mesures physiques. Poursuivre 14.7 interface/accessibilité/branding. A-006/A-008/A-019 ouverts ; publication verrouillée.

Lot 14.7 : protection du diagnostic contre les livraisons obsolètes et cohérence des boutons d'export ; tests statiques réussis, charte inchangée. Vérifier sur Android réel rotation, pause/reprise, sélecteur de documents, TalkBack et grandes polices. Poursuivre 14.8 confidentialité et sécurité transversale. A-006/A-008/A-019 ouverts ; publication verrouillée.

Lot 14.8 : durcissement des contrôles source de confidentialité ; manifeste et ressources inchangés. Vérifier manifeste fusionné, sauvegarde/transfert, grants et installation sur Android. Poursuivre 14.9 cohérence documentaire intégrale, puis consolidation. A-006/A-008/A-019 ouverts ; publication verrouillée.


## Lot 15.3 — benchmarks embarqués

Lot 15.3 : dix benchmarks synthétiques exécutés par le worker du centre de tests ; 256 préchauffages et 2048 mesures par contrôle, sauf index (512 domaines, 4 préchauffages et 32 mesures). Protocole 1, nanosecondes, percentiles nearest-rank, cumul des durées unitaires, résultats INFO sans seuil, FAIL si assertion, SKIP si annulation. Aucun trafic ou compteur de production. Les détails sont des chaînes clé=valeur dans le rapport v1, pas encore des métriques JSON typées. Le CPU de campagne reste global au thread, pas par benchmark. Les mesures incluent le coût de la vérification, du chronométrage et des allocations éventuelles ; pas de débit réseau ni de preuve de latence Android/TUN. Suite JVM et contrôles Python/branding/supply-chain réussis localement. CI du delta et recette Android nécessaires. Prochain : 15.4 mémoire, stabilité et sécurité.

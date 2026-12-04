# Centre d’audit embarqué — contrat de préparation

## Lot 15.1 (socle réalisé localement)

Le moteur existant `SelfTest` est portable et ne modifie ni les règles réelles ni le tunnel. `NativeSelfTest` utilise des pairs simulés. `TestCenterActivity` continue à afficher et exporter son rapport TXT ; le JSON suivant est un composant du rapport futur, pas encore un export Android complet. Aucun nouveau test réseau ni trafic automatique n’est ajouté. Le modèle appartient au worker de la campagne et ne doit être transmis qu’une fois la collecte terminée.

### Schéma `pepouze.selftest.v1`

Objet JSON avec `schema`, `summary` (compteurs entiers `pass`, `fail`, `skip`, `warn`, `info`) et `tests` (tableau ordonné). Chaque entrée contient :

| Champ | Type | Signification |
|---|---|---|
| id | chaîne | Identifiant stable de contrôle, pas d’identifiant d’utilisateur |
| scope | chaîne | `SYNTHETIC`, `LIVE_SNAPSHOT`, `NETWORK_OUTSIDE_TUNNEL` |
| status | chaîne | `PASS`, `FAIL`, `SKIP`, `WARN`, `INFO` |
| duration_ms | entier >= 0 ou null | Durée monotone du contrôle exécuté ; null si non mesurée |
| detail | chaîne | Détail synthétique ou mesure agrégée, pas de message brut d’exception |

`PASS` = critère exécuté et réussi ; `FAIL` = échec de contrôle ; `SKIP` = non exécuté ou interrompu ; `WARN` = avertissement ; `INFO` = information sans verdict. Les deux tests DoH (`DOH-1`, `DOH-28`) conservent leurs identifiants en l’absence de consentement. Une interruption n’est ni un succès ni un échec réseau ; un timeout ordinaire reste un échec. Les durées synthétiques ne sont pas des latences réelles du TUN. Les états WARN sont réservés aux contrôles dont les seuils sont justifiés dans les lots suivants.

Exemple de structure (illustratif, pas un résultat de campagne réelle) :

```json
{"schema":"pepouze.selftest.v1","summary":{"pass":0,"fail":0,"skip":1,"warn":0,"info":0},"tests":[{"id":"DOH-1","scope":"NETWORK_OUTSIDE_TUNNEL","status":"SKIP","duration_ms":null,"detail":"Test externe non demandé"}]}
```

## Contrat cible des lots suivants

- Dix catégories : filtrage, DNS, moteur natif, stabilité VPN, mémoire, performances, autonomie/CPU, sécurité/confidentialité, stockage/actualisation, interface/compatibilité. Les tests inaccessibles via les API Android doivent être explicitement guidés ou marqués non testés.
- Identifiants et schémas stables/versionnés, mesures structurées (valeur, unité, contexte, seuil documenté si applicable), identité de version, environnement et conditions de mesure, date UTC, début/fin/annulation. Distinguer une suite incomplète d’un succès ; préciser les intervalles non observés.
- Profils rapide, approfondi, performances, endurance passive et comparaison. Limiter la concurrence, le volume, les temps de test et la mémoire ; arrêter ou signaler toute interférence entre campagnes. Les benchmarks ne doivent pas pénaliser durablement le VPN.
- Export volontaire TXT/JSON/CSV/ZIP, encodage UTF-8 explicite, fichiers bornés, empreintes SHA-256 et manifeste du ZIP, état d’export fiable, contrôles d’URI et d’erreurs. Une empreinte détecte une modification, ne prouve pas l’authenticité. Prévisualisation et avertissement avant export de modèle, dates ou observations ; aucun envoi automatique. Pas de domaine consulté, adresse IP personnelle, identifiant matériel, liste d’applications personnelle ou message brut d’exception dans le rapport par défaut. Les données détaillées éventuellement nécessaires au diagnostic Android devront faire l’objet d’un choix explicite et d’une revue de confidentialité.
- Comparer uniquement des campagnes compatibles (version de schéma, matériel, configuration, réseau et conditions). Ne pas transformer une mesure manquante en zéro, ni attribuer toute variation de batterie à Pépouze. Ne pas annoncer un score de blocage réel à partir de compteurs DNS ou de tests synthétiques.
- Les sockets internes de Pépouze ne traversent pas son VPN. Les tests de bout en bout UDP/TCP v4/v6 et la recette de transitions réseau, veille, récupération, installation et UI doivent être réalisés via application tierce/instrumentation ou protocole guidé. Aucun test de domaine malveillant réel ne doit être nécessaire à une campagne embarquée ; préférer des témoins synthétiques inoffensifs.
- Les protections élargies des lots 16–17 nécessitent d’abord une étude de faisabilité, provenance/licences des listes, coût mémoire/CPU et risques de faux positifs ; le lot 18 ajoute les contrôles correspondants. Pas de verdict antivirus global, pas d’accès SMS, MITM, surveillance intrusive ou permissions supplémentaires sans validation explicite.

Voir [feuille de route](codex/FEUILLE-DE-ROUTE.md), [dossier de validation](VALIDATION-1.9.6.md) et [protocole de performances](TEST-PERF-1.9.6.md). Les objectifs de publication restent soumis à preuve et autorisation.

## Lot 15.2 — contrôles fonctionnels supplémentaires

Dix identifiants synthétiques : FILTER-BOUNDARY, DNS-TRUNCATED-REPLY, UDP-REJECT-IP4, UDP-REJECT-IP6, CACHE-ISOLATION, CACHE-INVALIDATION, CACHE-BOUND, POLICY-RECHECK, TCP-EOF, TCP-PIPELINE-FRAME. Fixtures locales et petites, aucun trafic réseau, aucune modification du moteur. 22 PASS Java hors ligne et 1 INFO sur la fixture hôte ; campagne préannulée : 23 SKIP, aucun appel de la sonde live. Les tests de framing ne prouvent pas le comportement de fermeture TCP natif ou TUN. Le contrôle pipeline vérifie deux messages distincts concaténés et leur ordre dans le parseur.


## Lot 15.3 — benchmarks embarqués

Lot 15.3 : dix benchmarks synthétiques exécutés par le worker du centre de tests ; 256 préchauffages et 2048 mesures par contrôle, sauf index (512 domaines, 4 préchauffages et 32 mesures). Protocole 1, nanosecondes, percentiles nearest-rank, cumul des durées unitaires, résultats INFO sans seuil, FAIL si assertion, SKIP si annulation. Aucun trafic ou compteur de production. Les détails sont des chaînes clé=valeur dans le rapport v1, pas encore des métriques JSON typées. Le CPU de campagne reste global au thread, pas par benchmark. Les mesures incluent le coût de la vérification, du chronométrage et des allocations éventuelles ; pas de débit réseau ni de preuve de latence Android/TUN. Suite JVM et contrôles Python/branding/supply-chain réussis localement. CI du delta et recette Android nécessaires. Prochain : 15.4 mémoire, stabilité et sécurité.

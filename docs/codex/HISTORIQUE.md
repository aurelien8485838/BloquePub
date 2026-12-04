# Pépouze — dossier de reprise du développement

Archive historique : les références à BloquePub et aux anciennes versions sont conservées comme preuves. Dépôt courant `aurelien8485838/Pepouze` ; point de reprise dans [ETAT.md](ETAT.md) et [dossier courant](../VALIDATION-1.9.6.md).

État au 3 décembre 2026. Ce dossier est destiné à être joint à une nouvelle conversation ChatGPT. Il ne faut pas présumer que celle-ci possède le contexte de la discussion d'origine. Le dépôt GitHub et les fichiers sources restent la référence technique. Les résultats historiques ci-dessous proviennent des travaux et rapports de la discussion précédente ; les prochaines validations doivent être effectuées sur les véritables journaux et artefacts.

## 1. Mission et contraintes permanentes
- Pépouze (anciennement BloquePub) : bloqueur publicitaire DNS pour Android, gratuit, léger, sans root, sans compte, sans télémétrie, sans Google Play nécessaire et sans dépendance à Codex.
- Un seul APK universel, partageable et installable manuellement, intégrant UDP et TCP IPv4/IPv6. Conserver le package `fr.bloquepub.app`, le dépôt et les identifiants techniques existants. Ne pas créer de seconde application expérimentale.
- Filtrage exact par domaine et suffixe, exceptions prioritaires, pas de filtre probabiliste introduisant des faux positifs supplémentaires. Ne pas promettre 100 % de blocage. Pas de MITM HTTPS, pas d'anonymisation VPN, pas de journal de navigation. Les résolveurs distants connaissent les domaines qu'ils résolvent.
- Identité Pépouze V2 : slogan « Naviguez pépouze. », palette #174D37 #D6F5C4 #F7F9F2 #79B65B, logo et mascottes originaux, icônes adaptatives/monochromes, thème clair/sombre et cartes arrondies. Kit commercial V2 joint. Préserver la qualité visuelle. Pas de statistiques fictives.
- Distribution via GitHub, publication officielle volontairement verrouillée (`if: ${{ false }}`) tant que les validations ne sont pas terminées. Mises à jour sécurisées prévues. Ne jamais exposer les clés de signature ou secrets.
- Utilisateur : Windows PowerShell, Redmi Note 14 Pro 5G (24090RA29G, Android API 36, arm64-v8a). Préfère télécharger un ZIP complet et un patch Git, puis pousser lui-même. Écriture GitHub précédemment refusée (403) ; ne pas supposer que l'accès en écriture fonctionne.

## 2. Point de départ exact
Dépôt : https://github.com/aurelien8485838/BloquePub ; branche main ; CI : https://github.com/aurelien8485838/BloquePub/actions.
Dernier commit distant vérifié le 3 décembre 2026 : `9af438316ad53639977b4ae18ed8f784c97f9602` — Pépouze 1.6.0 DNS and HTTPS security hardening.
Dernière CI 1.6.0 : https://github.com/aurelien8485838/BloquePub/actions/runs/47006816124 — success, release skipped. Host 143914049507, Android 143915115682. APK 2 532 141 octets, SHA256 8c3a085fcd3114bebfbb638f45817bada1b7d232947aa96d0db67de67708b62b, signature APK v2 et alignement validés en CI. Artefacts APK 15673760490, Lint 15673745406. Lint debug/release : 0 erreur, 4 avertissements historiques chacun (2 IconXmlAndPng, 2 MonochromeLauncherIcon). Node20 avertissements checkout/upload/download/setup-gradle.
Dernière version développée localement : **1.6.1**, ZIP `Pepouze-1.6.1-projet.zip`, patch `Pepouze-1.6.1.patch` prévu pour le commit ci-dessus. Pas encore poussée au moment de ce dossier. Le ZIP contient 225 fichiers dont l'audit détaillé AUDIT-1.6.1.md. Ne pas appliquer deux fois le patch. Vérifier de nouveau main avant de commencer.

## 3. Architecture
Java Android natif sans Compose, min API26, compile/target35 (vérifier build.gradle pour évolution), Rust smoltcp/JNI. VpnService DNS uniquement ; adresses virtuelles 10.231.0.2 et fd42:4250::2. DoH Cloudflare et Google (TLS Android standard, pas de pinning). 4 slots TCP par famille, 8 total. Files bornées, repli UDP en cas de panne TCP détectable, visible dans l'interface ; pas de contournement DNS TCP non filtré. Crash natif fatal non récupérable dans le processus. APK arm64-v8a, armeabi-v7a, x86, x86_64 ; ELF alignés 16 Kio. Rust 1.85.1 pour moteur, smoltcp 0.12.0, jni 0.21.1, Gradle 8.9, AGP 8.7.3, NDK 27.2.12479018. Vérifier les sources avant toute modification.

## 4. Historique des versions et résultats
| Version | Travail | Assertions Java annoncées/réussies | État |
|---|---|---:|---|
| 1.3.5 | TCP Rust expérimental, variantes séparées | — | Installé sur Redmi, navigation OK, TCP réel non prouvé |
| 1.3.6 | Stabilisation, diagnostics, V2, pools UDP/TCP bornés | 384 | CI verte |
| 1.4.0 | Parser filtres, limites, compaction suffixes | 20412 | CI verte |
| 1.4.1 | APK unique, TCP obligatoire et repli visible | 20540 | CI verte |
| 1.4.2 | Politique DNS commune UDP/TCP | 21869 | CI verte |
| 1.4.3 | Centre de tests embarqué, export TXT | 21869 + runner | CI verte, testé sur Redmi |
| 1.5.0 | Allocations cache, clé sans copie en consultation | 22132 | Intégré cumulativement dans 1.5.1 |
| 1.5.1 | Index compact exact, diagnostics V2 | 132155 | CI verte, gains physiques observés |
| 1.5.2 | Réduction pics chargement, fichier temporaire privé | 134984 | CI verte |
| 1.5.3 | Cycle de vie UI, réveils TCP, mesure avant/arrière-plan | 135327 | CI verte |
| 1.5.4 | Cache HIT/ABSENT/EXPIRED/BYPASS, latence DoH | 145350 | CI verte |
| 1.5.5 | Parseur commun IPv6, extensions limitées | 155403 | CI verte |
| 1.5.6 | Endurance locale 30 min/2 h/24 h | 155731 | CI verte |
| 1.6.0 | Enveloppe DNS, noms compressés, restrictions HTTPS/Age | 175776 | CI verte |
| 1.6.1 | Épinglage actions, RustSec, contrôle supply chain | 175776 | Local seulement, 17 tests Python |

CI historiques : 1.4.3 46995207330 ; 1.5.1 46998236567 (f55ce3e6ff01e132afbe1faa0db1f9313fba466e) ; 1.5.2 46999941632 (1a653140526657781f842d972e44b38e7fcf1b0f) ; 1.5.3 47002299376 (36ee68296984c79d43252c19d78f069d1afe9eeb) ; 1.5.4 47003212980 (4af6dcd1b4384d48902c3432e75d279fb02f7004) ; 1.5.5 47004071138 (f6cdcd63a8e07ccf8400654bc8ed2aa0459963d8) ; 1.5.6 47005577904 (296db967bb7e7af2162f76b1e0990e20c4a14ad2). Tous success, release skipped. 7 tests Rust, 48 échanges JNI (16 multisessions + 32 pipeline), 8 Python historiques. Les assertions sont des comptes de suites et non une garantie de sécurité. Les tests JNI Linux et synthétiques Android ne prouvent pas le passage TUN réel.

## 5. Derniers travaux 1.6.1 à valider
Lire AUDIT-1.6.1.md dans le ZIP. Six actions GitHub épinglées à des SHA complets, 19 occurrences, toutes déclarent Node24 dans leur action.yml aux commits vérifiés. Checkout persist-credentials:false, permissions contents:read globales, cache Gradle partagé désactivé. Cargo.lock versionné utilisé directement, --locked, 44 paquets externes crates.io avec checksums. Job dependency-audit indépendant, cargo-audit 0.23.0 --locked, Rust 1.93.1 pour scanner seulement. Pas de continue-on-error ni d'exception advisory. Publication dépend de l'audit mais reste désactivée. Le job ne bloque pas la construction d'un APK de test, son échec fait échouer la CI globale. 9 nouveaux tests Python de politique, 17 total, 175776 assertions Java locales. RustSec NON exécuté localement : aucune conclusion d'absence de vulnérabilité. Contrôle statique ne remplace pas un audit de dépendances, ne couvre pas Gradle/Android, scanner ou vulnérabilités inconnues. Reproductibilité binaire non démontrée. Vérifier éventuels problèmes d'installation scanner, changements d'actions, compatibilité upload/download, disparition Node20, Lint, signature, poids. Ne pas affaiblir les contrôles pour obtenir une CI verte.

## 6. Mesures physiques de référence (rapports utilisateur)
1.4.3 /14 : 2026-12-02T23:38:54Z, VPN arrêté, 16 PASS /0 FAIL /1 SKIP DoH, 48 échanges JNI, index 198577/11, 22/22 domaines embarqués. PSS avant/après 163705/164081 Kio, final 173951 Kio (169,87 Mio), campagne 50 ms CPU 30 ms, batterie 55/55 sur 20 s. Aucun trafic réel.
1.4.3 diagnostic VPN READY : UDP4 14 traitements /2 blocages /0 échec, moyenne 98 max241 ms, 7 paquets invalides/non pris en charge, PSS 181473 Kio (177,22 Mio). Autres canaux zéro.
1.4.3 /14 : 2026-12-02T23:41:23Z, VPN actif TCP READY, 16 PASS /0 FAIL /1 SKIP DoH, 48 JNI, 198577/11. UDP4 18/2/0, moyenne91 max241, 8 paquets invalides, PSS 176997 Kio (172,85 Mio), avant/après 174571/175348 Kio. Batterie 54/54 sur 8,7 s.
1.5.1 diagnostic : UDP4 104/0/0, moyenne42 max317 ms, cache 9/95, rejets 10 (4 IPV6_EXTENSION +6 OTHER_PROTOCOL), PSS 117313 Kio (114,56 Mio). P50/P95/P99 bornes 50/200/500 ms.
1.5.1 /16 : 2026-12-03T00:06:54Z, VPN actif TCP READY, WiFi validé, DNS privé inactif, index 198577/11, tableaux utiles 4794322 octets (4,57 Mio), 22/22 domaines embarqués. 18 PASS /0 FAIL /0 SKIP, DoH A 27ms et AAAA 17ms hors tunnel, 48 JNI synthétiques, campagne 113ms CPU thread48ms. PSS avant/après 131105/131801 Kio, final 135780 Kio (132,60 Mio). Détail Kio Java14032 native20948 code2124 stack1480 graphics50463 private-other3380 system43060 total-pss135487 total-swap51764. UDP4 119/0/0 moyenne39 max317 ms, delta4, cache9/110, 10 paquets rejetés mêmes catégories, zéro pertes/rejets file, autres canaux zéro. Batterie51/51 sur11s. Toutes recettes manuelles non testées. Baisse PSS observée 35,4% diagnostic simple, 23,3% rapport complet vs1.4.3 ; conditions non contrôlées. Aucun blocage réel en 1.5.1 : vérifier explicitement doubleclick.net via TUN. Graphique 49,28 Mio et système42,05 Mio, pas preuve que les images soient responsables.

Benchmarks historiques locaux, non assimilables aux mesures Android : 1.5.1 index synthétique 198577 domaines+11 exceptions, 21,76 ->5,81 Mio mémoire retenue JVM (-73,3%), tableaux 5647951 octets, lookup médian 53->81ms/100000, décisions comparées identiques sur 100000 entrées. 1.5.2 pic RSS benchmark Linux 113,32->84,18 Mio (-25,7%), chargement790,86->696,52ms. 1.5.3 deux workers TCP simulés au repos 24->6 cycles en3,2s (3 essais), -75% cycles et non CPU/batterie. UI rafraîchit 2s actif stable/5s arrêté/1s transition, images détachées au stop. 1.5.6 289 échantillons 24h simulées, pas 24h physiques.

## 7. Validation physique à poursuivre
Objectifs provisoires : PSS repos <50 Mio, activité <80 Mio, APK <5 Mio, surcoût DNS médian <50ms, reprise réseau <10s, delta batterie <2 points/24h avec usages comparables, pas de crash ni panne durable. Distinguer objectifs des mesures réelles. Rapports V2 : mesurer avant/arrière-plan (préparer, attendre Prêt, Accueil 20s téléphone éveillé, revenir, exporter), trois répétitions. Campagnes d'endurance 30min puis 2h puis 24h, VPN OFF vs ON si sûr, conditions similaires, sans recharge, exporter avant remplacement. Pas de wake lock ni service supplémentaire, mesures différées en veille, trous signalés, interruption sauvegardée localement non reprise automatiquement. Batterie téléphone non attribuable à Pépouze seul.
Termux avec dnsutils non exclu du VPN (l'application Pépouze elle-même est exclue, ADB shell seul insuffisant). VPN actif, pas d'autre VPN, DNS privé éventuellement désactivé temporairement uniquement si sûr, restaurer ensuite. Tester :
```
pkg install dnsutils
dig +notcp +time=10 +tries=1 @10.231.0.2 example.com A
dig +tcp +time=10 +tries=1 @10.231.0.2 example.com A
dig -6 +notcp +time=10 +tries=1 @fd42:4250::2 example.com AAAA
dig -6 +tcp +time=10 +tries=1 @fd42:4250::2 example.com AAAA
```
Répéter avec doubleclick.net, NXDOMAIN attendu si bloqué, vérifier compteur. Tester 4 connexions concurrentes puis saturation et récupération, exceptions, exclusions apps, WiFi/mobile, mode avion, veille, reboot, révocation VPN, DNS privé strict, portail captif, comparaison publicités, mise à jour signature compatible, endurance. Voir docs/TEST-TCP-ANDROID.md et protocoles inclus. Les véritables fragments IP ne sont pas réassemblés ; 1.5.5 accepte seulement extensions padding et fragments atomiques validés, refuse options inconnues/routage/duplications, normalise TCP après vérification checksum. Ne pas introduire un réassemblage non borné.

## 8. Feuille de route conservée
- 1.6.1 : envoyer patch, vérifier CI et RustSec, traiter alertes réelles avant de poursuivre.
- 1.6.2 : robustesse VPN, paquets malformés, fragmentation IP ; étude de risque et solutions bornées, contrôle exact, tests différentiels/fuzzing, ne pas introduire de contournement.
- 1.6.3 : protection des données, durcissement Android, composants exportés, permissions, sauvegardes, fichiers privés, cycle de vie, rapports et données sensibles.
- 1.6.4 : tests sécurité approfondis, résistance aux entrées malformées, audit des dépendances Gradle/Android et limites des audits, validation physique. Ne pas prétendre audit indépendant réalisé.
- 1.7.0 : mises à jour sécurisées GitHub (signature, version, SHA256, provenance, prévention downgrade, gestion échecs et clés). Publication toujours verrouillée jusqu'à validation explicite.
- 1.8.0 : interface Pépouze V2 complète, ergonomie et accessibilité, modes clair/sombre, préserver ressources et légèreté.
- 1.9.0 : bêta complète, recette physique multi-appareils/réseaux, autonomie, retours utilisateurs.
- 2.0.0 RC : validation finale, critères de sortie mesurés, sécurité et signature officielle.
- 2.0.0 : APK universel stable, gratuit, partageable, sans télémétrie. Ne pas déclarer stable prématurément.

## 9. Méthode de travail à conserver
1. Vérifier GitHub main et CI du commit exact (fetch_commit, fetch_commit_workflow_runs, fetch_workflow_run_jobs, fetch_workflow_job_logs, fetch_workflow_run_artifacts, download_workflow_artifact via connecteur GitHub). Ne pas se contenter du statut vert : lire journaux et assertions, scanner, Lint XML, vérifier 4 ABI et signature/alignment. Si CI en cours, ne pas inventer résultat. Télécharger ZIP APK, contrôler SHA256 d'archive et APK, tester intégrité ZIP, lister .so, fournir APK extrait si réellement disponible. Distinguer signature vérifiée en CI et localement.
2. Comparer les sources locales au commit GitHub, au minimum hash Git des fichiers modifiés. Idéalement vérifier toute l'arborescence. Créer branche de travail locale ; ne pas écraser modifications utilisateur. Conserver contrôles et identité. Corriger anomalies réellement démontrées. Exécuter `bash scripts/test.sh`, `python3 scripts/test-ci-checks.py`, `python3 scripts/check-branding.py`, `python3 scripts/test-supply-chain.py`, contrôle supply chain et outils disponibles. Rust/Cargo/Gradle/SDK n'étaient pas disponibles localement lors des précédents travaux ; revérifier environnement. Ne jamais inventer exécution.
3. Générer ZIP complet et patch Git (git diff --cached --binary), tester git apply --check et apply sur base propre, comparer fichiers ZIP et patch, vérifier chemins et empreintes. Inclure audit et protocole, versionName/versionCode cohérents. Fournir liens vers fichiers effectivement présents. Pas de promesse de travail asynchrone.
4. Instructions PowerShell, après avoir téléchargé patch 1.6.1 :
```
git status
git rev-parse HEAD
# attendu 9af438316ad53639977b4ae18ed8f784c97f9602
# si HEAD différent ou fichiers modifiés, vérifier avant d'appliquer
git apply --check "$HOME\Downloads\Pepouze-1.6.1.patch"
git apply "$HOME\Downloads\Pepouze-1.6.1.patch"
git add .
git commit -m "Pepouze 1.6.1 supply chain security and RustSec audit"
git push
```
5. Répondre en français, synthèse claire, chiffres exacts, fichiers et commandes, limites explicites. Ne pas répéter questions déjà résolues. Les archives historiques sont conservées dans le dossier de transmission ; les audits sources complètent ce résumé. Ne pas prétendre que le contexte ChatGPT est transféré automatiquement.

## 10. Message de démarrage dans la nouvelle discussion
« Je poursuis le développement de Pépouze. Lis intégralement PEPOUZE-REPRISE.md joint et consulte le ZIP source 1.6.1 et son audit. Respecte les contraintes et la feuille de route. Vérifie le dernier commit GitHub aurelien8485838/BloquePub. Si la 1.6.1 n'est pas encore poussée, indique-moi comment appliquer le correctif fourni sans le dupliquer. Si elle est poussée, audite réellement sa CI : 175776 assertions Java, 17 Python, Rust/JNI, quatre ABI, Lint, signature, intégrité, poids APK, job dependency-audit/RustSec, actions épinglées et disparition Node20. Récupère l'APK si disponible. Corrige les anomalies réellement constatées, puis développe 1.6.2 selon la feuille de route, avec tests effectivement exécutés, ZIP complet et patch Git vérifiés. Ne déclare pas de résultats non mesurés. »

## 11. Reprise et audit du 3 décembre 2026

La 1.6.1/23 est sur main au commit `60dde2099acbfca7a2f6b6d26fac3000894bfee3`. CI [47010175038](https://github.com/aurelien8485838/BloquePub/actions/runs/47010175038) verte, release ignorée. RustSec a exécuté le scan et autorisé neuf avertissements `unsound` concernant heapless 0.8.0. Signature debug v2, alignement, SHA-256 de l'APK, quatre ABI et Lint ont été confirmés à partir des artefacts. La correction est préparée sur la branche locale `codex/validation-1.6.1` avec smoltcp 0.13.1, heapless 0.9.4, Rust 1.93.1 et un contrôle bloquant `--deny unsound`. Voir AUDIT-1.6.1.md pour les vérifications et ETAT.md pour la reprise.

Validation locale du correctif : 7 tests Rust, 48 échanges DNS JNI, 175776 assertions Java, 17 tests Python, 4 builds NDK et assemblage Gradle des deux variantes. RustSec sur le verrou corrigé ne signale aucun avis avec `--deny unsound`. La CI corrigée et la recette VPN physique restent à effectuer.

## 12. Candidate locale 1.6.2

La reprise a confirmé que main est toujours à `60dde2099acbfca7a2f6b6d26fac3000894bfee3`. La candidate 1.6.2/24 est isolée du correctif 1.6.1 pour conserver les deux jalons. Les contrôles UDP d'entrée et leur recette sont détaillés dans AUDIT-1.6.2.md.

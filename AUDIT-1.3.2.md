# Audit et prototype réseau — 1.3.2

## Modifications effectivement réalisées
- Cadrage DNS/TCP incrémental Java, indépendant du tunnel : préfixe 16 bits, messages de 12 à 65535 octets, segmentation, plusieurs messages, fin de flux incomplète, invalidation après erreur. La mémoire du décodeur est bornée à un message; les files du futur transport devront être bornées séparément.
- Prototype smoltcp 0.12.0 isolé avec scénarios IPv4/IPv6 en boucle locale et workflow CI séparé. Aucun JNI, aucune socket TCP de production, aucun changement de routage. La réponse synthétique ne constitue pas un résolveur.
- IPv6 UDP : acceptation bornée des extensions Hop-by-Hop/Destination ne contenant que du padding et des fragments atomiques; rejet des fragments réels, extensions non prises en charge, longueurs incohérentes et options non traitées. Pas de réassemblage IP. Les sommes de contrôle entrantes restent à étudier sur TUN réel (offload); aucune prétention de validation complète.
- Buffer de lecture TUN ramené de 65535 à 1501 octets pour MTU 1500; paquets excédentaires rejetés. Gain théorique de 64034 octets par lecteur, hors surcoûts; valider comportement du descripteur sur Android.
- Vérification du type MIME des réponses DoH; limite de message 65535 octets. TLS et validation question/ID existants conservés.
- Watchdog : réinitialisation du début de période saine si le contrôle observe une panne; ne garantit pas la détection des pannes entre deux contrôles.

## Résultats effectivement exécutés
`bash scripts/test.sh` : 45 + 32 + 53 + 48 = 178 assertions réussies. 100000 entrées aléatoires, 100000 réponses mutées, 20000 flux cadrés aléatoires et 20000 paquets IPv6 mutés. Ce ne sont ni 240000 connexions TCP ni des essais sur appareil. Voir TESTS.txt.

## Blocages et risques résiduels
- Rust/Cargo, Gradle et SDK Android non disponibles dans l'environnement : aucun test Rust, APK, lint Android ou JNI exécuté. La compatibilité du prototype avec smoltcp reste à démontrer. CI expérimentale écrite mais non déclenchée.
- TCP reste absent du tunnel. Les réponses UDP tronquées peuvent échouer. Le prototype ne doit pas être activé avant tests de retransmission, pression mémoire, sessions, arrêt et validation Android.
- Fragmentation IPv4/IPv6 réelle, extensions non padding, DNS privé, portail captif, délais absolus de résolution et pannes intermittentes restent ouverts. Les délais HttpsURLConnection sont des délais par opération, pas une échéance globale. Validation structurelle complète des réponses DNS non mise en cache à approfondir.
- Le cache reste volontairement limité aux réponses positives sans EDNS. Aucune mesure RAM/batterie/APK. Vérifier les dépendances Rust, générer Cargo.lock et épingler la toolchain avant intégration.
- Publication toujours verrouillée par défaut. Ne pas activer BP_RELEASE_APPROVED. Ne pas distribuer le debug.

## Prochaine décision
Compiler et exécuter le prototype sur hôte, puis définir l'adaptateur TUN/JNI avec budgets globaux et tests d'intégration. Si le coût natif est trop élevé, réévaluer la stratégie; ne pas écrire une pile TCP artisanale. Obtenir en parallèle la première compilation Android avant de poursuivre les phases de publication.

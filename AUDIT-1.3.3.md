# Audit 1.3.3 — transport expérimental et sessions

## Changements vérifiables
- TcpSessions : propriétaire unique (thread boucle événementielle), 8 sessions, identifiants non réutilisés, chunks 4096 octets, DNS 65535 octets maximum, une requête en attente par session. Inactivité 10 s, assemblage incomplet 15 s, résolution 15 s. Le transport futur doit respecter la contre-pression; le pipelining reçu est rejeté, donc ce prototype n'est pas conforme à toutes les exigences RFC 7766. Les réponses sont associées à la question/ID; les données remises à l'appelant sont copiées.
- JNI expérimental : interface IP sans descripteur Android, files RX/TX limitées à 16 paquets de 1500 octets chacune, buffers socket 4096 octets par direction, poll monotone, entrées JNI bornées avant allocation, état thread-local, pas de pointeur natif exposé. Un socket serveur par instance/thread, une famille IP à la fois. Ne gère pas encore la reconnexion/réécoute TCP, FIN, plusieurs clients, échéances natives, routage complet, backpressure de sortie jusqu'au TUN ni la liaison au moteur Java de sessions. Le code est isolé hors APK.
- Le VPN ne programme plus de récupération lorsqu'il constate une autorisation révoquée; modification Android non compilée.
- CI expérimentale : Rust 1.85.1, smoltcp 0.12.0, jni 0.21.1, tests hôte, JNI -Xcheck:jni, NDK 27.2.12479018 API 26, 4 ABI. Cargo.lock doit être généré et archivé par CI, puis intégré au dépôt après validation. Les versions transitives ne sont donc pas encore figées dans ce ZIP; les actions référencées par tags devront être verrouillées avant publication. Aucun secret requis pour les essais.

## Mémoire (budgets de conception, pas mesures)
Files IP natives : 48 000 octets de données maximum par instance; buffers socket 8192 octets. Le gestionnaire Java peut conserver jusqu'à 8 messages DNS de 65535 octets, soit 524280 octets de données persistantes, auxquels s'ajoutent objets, copies temporaires, réponses, buffers de transport. Les 8 sessions Java ne correspondent pas encore à 8 connexions natives. Les allocations Rust au-delà du budget des files doivent être auditées après compilation.

## Validation
Voir TESTS.txt : 210 assertions (178 héritées et 32 nouvelles), 240000 entrées générées/mutées dans suites existantes. Déclarations et programme JNI compilés en Java, pas de bibliothèque chargée. Rust/Cargo, Gradle et SDK Android absents; curl vers static.rust-lang.org échoue à résoudre le nom. Aucun APK, aucun test natif, appareil ou mesure de consommation.

## Points bloquants
1. Exécuter Android CI et TCP experimental sur GitHub Actions; conserver logs et Cargo.lock. Corriger les erreurs de compilation, y compris les incompatibilités éventuelles des API exactes smoltcp/JNI.
2. Test de bout en bout via deux interfaces IP distinctes : handshake, segments, retransmissions, FIN/RST, saturation, sessions IPv4/IPv6 simultanées, annulation et reconnexion. Relier gestionnaire de sessions Java, DNS Resolver et transport Rust. Assurer pipelining borné, timers, gestion des écritures partielles et génération de session.
3. Fragmentation IP, DNS privé, portails captifs, deadlines globales de résolution, comportement HyperOS, consommation, sécurité de la dépendance native. Le VPN de production reste UDP uniquement.
4. Ne pas publier : verrou GitHub Actions maintenu. La roadmap 1.3 n'est pas validée.

## Références techniques
- https://github.com/smoltcp-rs/smoltcp/releases/tag/v0.12.0
- https://docs.rs/smoltcp/latest/smoltcp/phy/trait.Device.html (API récente, à confirmer sur 0.12)
- https://github.com/jni-rs/jni-rs/releases/tag/v0.21.1

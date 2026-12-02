# Audit 1.3.4 — validation partielle

Base : archive 1.3.3. Publication toujours interdite. Aucun APK produit.

## Modifications
- TcpTransportAdapter : contrat transport indépendant, propriétaire unique, huit sessions Java, identifiant monotone de connexion et identifiant distinct de requête, reprise des écritures partielles, limites de bloc 4096 octets, rejet des réponses tardives, fermeture sur erreurs et expiration.
- NativeTransport : adaptation expérimentale du contrat aux appels JNI existants. Un seul socket natif, une famille IP par instance, pas de réutilisation. État de connexion et abort exposés par JNI. Aucun branchement au VPN Android. FIN traité par arrêt conservateur; fermeture ordonnée et drainage à compléter. Le propriétaire doit annuler les callbacks lors de la destruction de l'instance; les identifiants sont locaux à l'instance.
- CI native compile les sources Java communes et le pont; CI Android exige la présence de l'APK de test. Publication toujours verrouillée. La CI n'a pas été exécutée.
- Le test de transport simule deux connexions, segmentation, réponse, écritures partielles, saturation, réponse obsolète sur une nouvelle requête de la même connexion, expiration et échec d'écriture. Ce n'est pas un test TCP/IP natif.

## Vérification
247 assertions Java réussies, dont 37 nouvelles; 240000 entrées aléatoires ou mutées issues des suites existantes. Compilation Java du pont JNI réussie. Rust, Cargo, SDK Android et Gradle absents; téléchargement Rust échoué (résolution DNS). Test Rust supplémentaire écrit mais non exécuté. Pas de preuve de compilation Rust ou de fonctionnement JNI. Pas de mesure de performance.

## Blocages et décisions
- P0 : obtenir une exécution réelle de la CI Android et Rust, corriger les erreurs avant toute autre version majeure. Le dépôt GitHub est public et le connecteur classique avait refusé l'écriture (403); importer le projet par un moyen autorisé pour lancer la CI. Ne pas exposer de clé privée.
- P0 : tester la pile native avec de vrais paquets et raccorder au TUN. Le prototype actuel reste isolé. Un socket natif par instance/thread; les huit sessions Java ne sont pas huit connexions natives. Les sessions natives simultanées restent à concevoir et valider sur une interface partagée.
- P1 : fermeture TCP ordonnée (FIN et demi-fermeture), retransmissions, réouverture, événements de connexion courts, rejeu, limite de temps globale, fragmentation IP, DNS privé, portail captif. Le transport de production reste UDP seulement.
- P1 : Cargo.lock généré en CI mais pas présent dans le projet. Capturer et vérifier le lock avant diffusion. Vérifier le NDK/ABI et la compatibilité des pages 16 Kio.
- P1 : les IDs de connexion/requête sont locaux à l'adaptateur; le code de production devra ajouter une génération de tunnel et ne jamais envoyer une réponse d'une ancienne instance vers une nouvelle.
- P2 : cache EDNS/négatif, taille, RAM et autonomie réelles.

Référence de conception : https://docs.rs/smoltcp/0.12.0/smoltcp/socket/tcp/struct.Socket.html .

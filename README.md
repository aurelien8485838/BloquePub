# BloquePub — 1.3.3 (candidat de développement à valider)

Bloqueur DNS Android gratuit, sans root ni compte. Projet natif Java 17, Android API 26–35 (versions ultérieures à tester). Aucun SDK publicitaire, aucune bibliothèque applicative externe. Le VPN local ne route que l'adresse du résolveur virtuel; les autres connexions passent normalement par le réseau. Les requêtes autorisées sont transmises via HTTPS à Cloudflare, puis Google en secours; ces fournisseurs voient les requêtes. GitHub reçoit les requêtes de mise à jour et AdGuard les requêtes de téléchargement des filtres. Pas de télémétrie ni de journal des domaines dans BloquePub.

## Démarrage sans Android Studio : GitHub Actions
1. Décompresser le ZIP. Dans le dossier BloquePub, ouvrir PowerShell. Installer Git pour Windows depuis https://git-scm.com/download/win si nécessaire. Vérifier que le dépôt public https://github.com/aurelien8485838/BloquePub est toujours vide. Si ce n'est pas le cas, ne pas forcer un push; cloner et copier les fichiers dans le clone.
2. Exécuter `git init -b main`, `git add .`, `git commit -m "Initialiser BloquePub"`, `git remote add origin https://github.com/aurelien8485838/BloquePub.git`, `git push -u origin main`. Git peut demander de configurer user.name et user.email ainsi que l'authentification dans le navigateur. Les fichiers cachés .github et .gitignore doivent être inclus. Ne pas publier de secrets.
3. Ouvrir https://github.com/aurelien8485838/BloquePub/actions. Sélectionner Android CI, puis le dernier lancement. Si nécessaire activer Actions dans Settings > Actions > General. Une fois vert, télécharger l'artifact BloquePub-test et extraire app-debug.apk. Ne pas diffuser ce build de test.
4. Sur le Redmi, autoriser l'installation depuis la source utilisée, ouvrir l'APK, arrêter tout autre VPN, activer BloquePub et accepter la demande VPN. Les permissions de notification sont facultatives mais utiles. Vérifier navigation et applications.

## Compilation Windows locale
Installer JDK 17, Android Studio avec SDK Android 35 et build-tools 35.0.0, et Gradle 8.9 (https://gradle.org/releases/). Configurer JAVA_HOME, ANDROID_HOME et PATH, ou local.properties avec sdk.dir. Lancer `scripts/build-windows.bat` ou `powershell -File scripts/build-windows.ps1`. Aucun wrapper Gradle binaire n'est inclus; CI installe Gradle 8.9. Le script produit un APK debug, et un APK release si les variables de signature sont définies.

## Signature officielle (uniquement après les tests)
1. Avec le JDK 17 et keytool dans PATH, exécuter `powershell -File scripts/create-key.ps1`. Choisir un mot de passe solide, garder le fichier BloquePub-release.jks dans votre profil Windows et une copie hors ligne. Le format PKCS12 utilise le même mot de passe pour la clé et le magasin.
2. Dans PowerShell: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("$HOME\BloquePub-release.jks")) | Set-Clipboard`.
3. Dans GitHub > dépôt BloquePub > Settings > Secrets and variables > Actions > New repository secret, créer BP_KEY_B64 avec le contenu du presse-papiers; créer BP_STORE_PASSWORD et BP_KEY_PASSWORD avec le mot de passe. Ne jamais coller ces valeurs dans le chat, un fichier source ou un commit. Vider le presse-papiers. Restreindre l'accès au dépôt et activer la 2FA GitHub. Vérifier les workflows et leurs dépendances avant de leur confier des secrets.
4. Lorsque tous les tests sur appareils sont satisfaisants, dans le dépôt local: `git tag v1.3.3` puis `git push origin v1.3.3`. Le workflow compile, vérifie la signature avec apksigner et publie BloquePub.apk et son SHA-256 dans Releases. Le dépôt doit rester public et Actions autorisé à créer une release. Les versions debug et officielles n'ont pas la même clé: désinstaller le debug avant d'installer le premier APK officiel (réglages perdus).
5. Pour la suite, incrémenter versionCode et versionName dans app/build.gradle; refaire les tests, commit/push puis créer le tag correspondant (ex. v1.1.1). Ne jamais changer de clé. Le programme ne crée pas de nouvelles versions de lui-même.

## Mises à jour
Filtres toutes les 6 h (JobScheduler, périodicité indicative); APK toutes les 24 h sur réseau non facturé; vérification manuelle possible. Les tâches peuvent être différées par Android. Téléchargement HTTPS de la dernière release stable. Contrôles de taille, empreinte SHA-256 obligatoire (digest GitHub ou fichier BloquePub.apk.sha256), nom de paquet, certificat identique et versionCode supérieur. Android vérifie encore la signature lors de l'installation. Notification puis installation via l'interface Android après consentement et autorisation d'installer depuis BloquePub. Aucun contournement de la sécurité Android. Le téléchargement est automatique, l'installation ne l'est pas. Les anciennes règles restent si la mise à jour est rejetée. Source de filtres distante : https://github.com/AdguardTeam/AdGuardSDNSFilter (GPL-3.0); les données tierces ne sont pas incluses dans ce ZIP et restent soumises à leurs licences. Le filtre ne comprend qu'un sous-ensemble des règles DNS simples et exceptions sans modificateurs.

## Limites et validation obligatoire
- Prototype non compilé ici (SDK Android et Gradle absents). Tests Java autonomes uniquement. Aucun APK signé, aucune release publiée. Aucun benchmark réel.
- DNS UDP IPv4 et IPv6 vers les deux résolveurs virtuels; les autres connexions sont routées normalement. DNS sur TCP, paquets fragmentés, réponses >1472 octets (IPv4) ou >1452 octets (IPv6), DNS privés/DoH intégrés, domaines de contenu partagés ne sont pas couverts. Les requêtes volumineuses peuvent échouer. Pas de blocage YouTube garanti. Pas de filtrage HTTPS des pages.
- Ne pas activer « Bloquer les connexions sans VPN » (incompatible avec le routage partiel). VPN permanent Android possible après essais; pas de démarrage automatique garanti sur HyperOS. Sur Redmi, vérifier paramètres de batterie (sans restriction si nécessaire), démarrage automatique et notification. Exceptions par application (applications lançables visibles) et par domaine disponibles. La modification des exceptions par application réétablit le VPN. Le compteur est par processus et mesure des requêtes, pas des publicités visibles.
- Les résolveurs externes sont nécessaires; si les deux échouent, le DNS renvoie SERVFAIL. Désactiver BloquePub pour rétablir la résolution normale. Deux tentatives de rétablissement du tunnel après erreur de lecture/écriture; cache positif borné pour les requêtes DNS classiques. Une panne persistante déclenche une récupération bornée, puis un arrêt si nécessaire (comportement Android non validé).
- Tester au minimum: consentement refusé/accordé, arrêt, révocation, Wi-Fi/5G, mode avion, veille 24h, redémarrage, DNS privé, réseau IPv6, DNS TCP, applications bancaires, jeux, navigation, exceptions, consommation mémoire/batterie, taille APK, mise à jour invalide et signée de version supérieure. Tester Android 8, 11, 13, 15 et versions récentes sur plusieurs marques. Ne diffuser qu'après résolution des anomalies.

## Tests réalisés
`bash scripts/test.sh` : compilation Java de Dns/Packet/RuleParser, 210 assertions et 240 000 entrées aléatoires ou mutées sur parsing, filtrage suffixe, exceptions, réponse DNS, identifiant, checksums IPv4/IPv6/UDP et paquets invalides. CI prévoit lint et compilation Android. Aucun test appareil effectué.

## Changements hérités de 1.1.0
- DNS IPv6/UDP en plus d’IPv4, contrôles de longueur et checksum UDP IPv6 en sortie.
- Exclusions par application et affichage des erreurs VPN.
- Empreinte SHA-256 obligatoire pour les nouvelles mises à jour, contrôle du numéro de version de l’APK par rapport au tag.
- Publication atomique de l’ensemble des règles en mémoire, validation des exceptions avant remplacement des filtres, normalisation des domaines.
- Gestion des tâches d’actualisation annulées ou replanifiées.

## Conditions de sortie
Voir VALIDATION.md. Le DNS TCP reste non implémenté et peut entraîner des échecs de résolution des réponses tronquées. Les changements Android ne sont pas validés par compilation dans cet environnement; ne pas diffuser avant CI et essais réels.

## Changements 1.2.0
Voir AUDIT-1.2.0.md. Publication bloquée par défaut : la variable GitHub Actions BP_RELEASE_APPROVED doit être true uniquement après validation complète. CI vérifie aussi la compilation release non signée.

## Changements 1.3.0
Voir NETWORK-1.3.0.md. Le DNS TCP reste un blocage de publication. Les tests Android et la compilation CI restent obligatoires.

## Changements 1.3.1
Voir AUDIT-1.3.1.md pour le circuit de panne, la récupération, le cache et l’étude TCP. TCP non intégré; publication interdite avant validation. 130 assertions Java réussies, 200 000 entrées aléatoires/mutées.

## Changements 1.3.2
Voir AUDIT-1.3.2.md et experimental/smoltcp/README.md. Le prototype TCP est isolé du VPN et ne doit pas être publié comme une prise en charge TCP opérationnelle.

**Verrou 1.3.2 :** le job release est désactivé explicitement, même si BP_RELEASE_APPROVED est vrai. Les instructions de publication historiques ci-dessus ne s’appliquent qu’après validation et retrait contrôlé du verrou.

## Changements 1.3.3
Voir AUDIT-1.3.3.md. Le transport expérimental JNI expose une interface de paquets IP et de flux TCP smoltcp, à une seule connexion par instance/thread. Le gestionnaire Java de sessions (8 maximum) est testé indépendamment; il ne pilote pas encore les sockets Rust. Aucun code natif dans l’APK. CI Rust hôte et compilation croisée Android séparées, non exécutées ici. Verrou de publication toujours absolu.

## 1.3.4 — Adaptation de transport expérimentale
Le projet contient `TcpTransportAdapter` et `NativeTransport`, avec contrôle des écritures partielles et des identifiants de requêtes. Le transport natif reste isolé, mono-connexion et non validé. Voir `AUDIT-1.3.4.md` et `TESTS.txt`. La priorité suivante est l'exécution réelle de la CI, pas la diffusion d'un APK non testé.

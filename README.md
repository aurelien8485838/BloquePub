# BloquePub 1.3.5 — développement expérimental, non diffusable

Bloqueur DNS Android gratuit, sans root ni compte. Projet Java 17, Android API 26 minimum, compileSdk et targetSdk 35. Le VPN local route seulement les adresses DNS virtuelles; le trafic restant passe normalement par le réseau. Les requêtes DNS autorisées sont transmises via HTTPS à Cloudflare, puis Google en secours; ces fournisseurs voient les requêtes. GitHub reçoit les requêtes de mise à jour et AdGuard les requêtes de téléchargement des filtres. BloquePub n'intègre aucune télémétrie ni journal de domaines.

## Nouvelle version 1.3.5
Deux builds indépendants :
- `BloquePub-test` : APK Debug normal, moteur UDP IPv4/IPv6, sans bibliothèque native; identifiant `fr.bloquepub.app`.
- `BloquePub-TCP-test` : APK Debug expérimental avec quatre ABI et DNS TCP intégré au VPN en plus d'UDP; identifiant `fr.bloquepub.app.tcp`, auto-mises à jour APK désactivées. Ce code doit encore compiler et être testé. Ne pas confondre avec une version stable.

Voir `AUDIT-1.3.5.md`, `TESTS.txt`, `VALIDATION.md`, `docs/TEST-TCP-ANDROID.md`. La publication officielle est verrouillée.

## Actualiser le dépôt GitHub existant depuis Windows
Ne pas réinitialiser Git et ne pas forcer de push. Base de cette version : `b0ed469d60964618be8cbad484dda66f5c35b0e5`. Utiliser le correctif `BloquePub-1.3.5.patch` fourni séparément depuis le dossier de travail existant. Vérifier que `git status --short` ne montre pas de modifications et que `git rev-parse HEAD` correspond à la base. `git apply --check chemin-du-correctif`, puis `git apply chemin-du-correctif`. Vérifier `git status`, `git diff --stat`, puis `git add .`, `git commit -m "BloquePub 1.3.5 experimental TCP integration"`, `git push`. Si le correctif ne s'applique pas, ne pas forcer : vérifier le dernier commit. Alternative : copier les fichiers du ZIP décompressé dans le dossier du dépôt existant sans toucher à `.git`, après vérification de la base.

## GitHub Actions
Ouvrir https://github.com/aurelien8485838/BloquePub/actions. Après le push, Android CI et TCP experimental doivent s'exécuter automatiquement. Vérifier les rapports Lint et les résultats de tous les jobs. Le premier workflow doit produire `BloquePub-test` et `BloquePub-Lint`. Le second doit exécuter les tests Rust et JNI, compiler les 4 ABI, contrôler l'alignement 16 Kio et produire `BloquePub-TCP-test` et `BloquePub-TCP-Lint`. Télécharger l'artefact correspondant seulement si le workflow est vert. Le job release reste ignoré.

## Compilation Windows locale
JDK 17, SDK Android 35 et build-tools 35.0.0, Gradle 8.9, JAVA_HOME et ANDROID_HOME/PATH. Lancer `scripts/build-windows.bat` ou `powershell -File scripts/build-windows.ps1` pour le build normal. Pas de Gradle Wrapper binaire inclus. L'APK TCP requiert Rust 1.85.1, NDK 27.2 et les 4 bibliothèques natives compilées et placées sous `app/src/tcpExperimental/jniLibs/<ABI>/libbloquepub_tcp_spike.so`, puis `gradle -PexperimentalTcp=true :app:lintDebug :app:assembleDebug`. La CI automatise cette étape.

## Mises à jour et sécurité
Filtres toutes les 6 h (JobScheduler; périodicité indicative); APK normal toutes les 24 h sur réseau non facturé; vérification manuelle possible. Les tâches peuvent être différées par Android. Téléchargement HTTPS de la dernière release stable. Contrôles de taille, empreinte SHA-256 obligatoire (digest GitHub ou fichier BloquePub.apk.sha256), identifiant de paquet, certificat identique et versionCode supérieur. Android vérifie encore la signature lors de l'installation. Notification puis installation via l'interface Android après consentement et autorisation d'installer depuis BloquePub. Aucun contournement de la sécurité Android. Le téléchargement est automatique, l'installation ne l'est pas. Les anciennes règles restent si la mise à jour est rejetée. Source de filtres distante : https://github.com/AdguardTeam/AdGuardSDNSFilter (GPL-3.0); les données tierces ne sont pas incluses dans ce ZIP et restent soumises à leurs licences. Le filtre ne comprend qu'un sous-ensemble des règles DNS simples et exceptions sans modificateurs.

Ne jamais communiquer la clé de signature officielle ni la publier sur GitHub. `scripts/create-key.ps1` sera utilisé seulement après validation; une clé privée durable et sauvegardée hors ligne sera nécessaire. La signature debug ne garantit pas la continuité avec les futures versions officielles. Aucun secret de signature n'est inclus.

## Limites
Un seul VPN à la fois. Pas de filtrage universel des annonces intégrées aux mêmes domaines que le contenu, ni de blocage YouTube garanti. DNS privé/DoH intégré aux applications, fragmentation IP, certaines extensions IPv6 et portails captifs restent à tester ou non pris en charge. Le moteur normal ne gère pas TCP. Le moteur TCP expérimental accepte quatre connexions par famille, une requête DNS en traitement par connexion; pipelining, retransmissions et cas limites doivent être validés. Ne pas activer le blocage des connexions hors VPN. HyperOS peut restreindre le fonctionnement de fond. Les compteurs mesurent les requêtes, pas les publicités visibles. Les mises à jour des filtres sont autonomes; de nouvelles versions du logiciel nécessitent intervention de développement.

## Tests et sortie
`bash scripts/test.sh` exécute les tests Java; `python3 scripts/test-ci-checks.py` teste les contrôles d'APK/ELF. `TESTS.txt` contient les résultats réellement exécutés localement. Les archives de rapports d'audit antérieurs sont conservées à titre historique. Aucune mesure RAM/batterie, aucun test Android physique et aucun APK 1.3.5 validé à la création de cette archive. Ne pas publier avant les critères de `VALIDATION.md`.

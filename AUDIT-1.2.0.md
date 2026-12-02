# Audit technique — 1.2.0

Statut : développement, non publiable. Audit ciblé de l'ensemble des classes Java et de la configuration du projet 1.1.0. Ce document ne constitue pas un audit de sécurité indépendant.

## Corrections
- DNS : accepte la racine et les noms de longueur maximale légale ; entrées nulles rejetées.
- IP/UDP : contrôle exact de longueur, port source non nul ; entrées nulles rejetées.
- Règles : lecture par AtomicFile pour restauration du fichier sauvegardé ; publication des ensembles sur copies défensives ; actualisations sérialisées ; chargement des deux ensembles avant incorporation.
- Réseau : HTTPS obligatoire, fermeture des connexions en cas d'erreur HTTP, téléchargement interruptible entre lectures, contrôle de taille avant addition.
- VPN : rejet des tâches d'anciennes générations avant résolution, vérification après chargement des règles, file d'attente bornée à 32.
- CI : compilation debug et release, publication désactivée par défaut (variable BP_RELEASE_APPROVED), tests Java élargis.

## Dette et risques encore ouverts
- P0 potentiel : DNS TCP non pris en charge ; réponses tronquées ou requêtes TCP peuvent échouer. À traiter en 1.3 avant diffusion.
- P1 : reconnexion lors de changements réseau, DNS privé et portails captifs non validés ; délais de secours DNS et saturation à tester. Fermeture TUN bloquante et concurrence à tester sur Android.
- P1 : état actif affiché avant chargement complet des filtres ; stratégie de démarrage et gestion du cycle de vie à renforcer.
- P1 : installation et mises à jour signées non testées sur Android ; contrôle cryptographique final assuré par l'installateur Android, à valider.
- P2 : cache TTL et mesure des performances non réalisés. Copie défensive des règles augmente temporairement la RAM ; mesurer.
- P2 : Gradle Wrapper binaire non disponible ; CI et Windows utilisent Gradle 8.9, AGP 8.7.3. Ajouter le wrapper officiel vérifié après accès à Gradle. Actions référencées par version majeure, à épingler par SHA lors de l'audit supply chain.
- P2 : analyse Lint, compilation SDK, tests instrumentés et validation multimarque non exécutés ici.

## Validation
Exécuter scripts/test.sh avec JDK 17. Le fichier TESTS.txt contient la sortie réelle. Les tests autonomes ne couvrent pas les API Android. Aucun APK produit. Ne pas activer BP_RELEASE_APPROVED avant validation de la version candidate.

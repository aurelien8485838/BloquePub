# Recette comparative 1.9.5 / 1.9.6 — A-006 et A-019

Protocole complémentaire aux recettes TEST-PERF-1.5.3 et TEST-ENDURANCE-1.5.6, sans modification de l'application. Comparer les APK des CI exactes (1.9.5 cdec058, 1.9.6 commit final validé), noter les SHA-256 et certificats. Les APK debug de CI peuvent avoir des certificats différents : ne pas désinstaller sans sauvegarde des réglages et consentement explicite. Ne jamais contourner la vérification de signature. Si comparaison impossible, mesurer la candidate seule.

## Conditions
Même appareil, version Android, réseau, luminosité, réglages d'économie d'énergie, température approximative, liste et exceptions (noter nombre de règles/date), usage comparable. Aucun compte ou donnée personnelle dans les rapports. Exporter chaque rapport avant la campagne suivante. Ne pas désactiver de protection nécessaire. Alterner A/B/B/A si installations compatibles, sinon noter l'ordre et ses biais.

## Campagnes
- Repos : 30 min VPN actif TCP READY, écran éteint dans les mêmes conditions ; répéter au moins trois fois par version. Mesure comparative intégrée avant/arrière-plan selon TEST-PERF-1.5.3.
- Activité : 30 min de charge comparable, écran et navigation contrôlés ; noter le scénario et les anomalies. Répéter trois fois. PSS cible repos <50 Mio, activité <80 Mio ; comparer médianes et maxima échantillonnés, pas des pics absolus.
- Reconstruction : actualiser les listes avec même contenu de référence si possible, mesurer avant/après, noter durée et compteurs. L'échantillonnage endurance ne suffit pas à capturer le pic de reconstruction. Un relevé ADB plus fréquent peut modifier la charge ; documenter sa cadence et ses limites.
- DNS réel : utiliser les quatre commandes Termux de TEST-PERF-1.5.3, domaine autorisé et domaine réellement bloqué, avec consentement. Répéter après cinq minutes sans trafic TCP, puis transitions réseau. Le centre de tests ne traverse pas son propre VPN. Mesurer le surcoût médian par rapport à une référence réseau comparable ; ne pas assimiler le temps total DNS au surcoût. Cible <50 ms. Reprise cible <10 s, chronométrer de l'incident contrôlé au premier succès ; ne pas généraliser à une panne amont durable.
- Batterie : 24 h par version VPN actif et usages comparables, sans charge ni USB ; noter toute exception. Pour estimer le surcoût VPN, campagne inactive distincte seulement si acceptable. Plusieurs paires nécessaires ; cible historique <2 points/24 h, pas de verdict sur une campagne courte.
- Interface : rotation, clair/sombre, export copier/partager/enregistrer, retour arrière pendant génération, absence de partage tardif, répétitions rapides. Noter résultats et blocages.

## Comparaison hors ligne
`python scripts/compare-endurance.py reference.txt candidate.txt comparaison.json`
Le rapport recalcule PSS P50 (médiane conventionnelle, peut différer du percentile nearest-rank historique pour un effectif pair), P95 nearest-rank, maximum échantillonné, CPU/temps écoulé et baisse batterie en points. Code 0 : aucun signal sur les indicateurs enregistrés ; 1 : réserves ; 2 : entrée invalide ou erreur I/O. Jamais un verdict automatique de conformité. Les conditions manuelles restent nécessaires. Comparer des campagnes de même scénario séparément. Aucun transfert réseau. Les résultats synthétiques des tests ne sont pas des mesures Android.

Lot 14 : les métadonnées dupliquées et valeurs impossibles sont refusées. Les points simultanés, décroissances de compteurs au sein d'un tunnel, hausse de batterie sans charge observée et versions identiques entraînent une réserve. Une tolérance de 2 ms tient compte des lectures séparées des horloges ; les fractions éveillées sont bornées à 1. Les réserves ne sont pas des preuves de panne applicative.

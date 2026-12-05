# Qualification des sources DNS — lot 16b

Consultation documentaire le 4 décembre 2026. Aucune source approuvée ni téléchargée.

- HaGeZi TIF Mini : https://github.com/hagezi/dns-blocklists ; GPL-3.0 affichée au dépôt, conditions amont à contrôler. Le README affiche 137 609 entrées pour Mini, 352 464 pour Medium, 839 118 pour Full. Même Mini dépasse le plafond de 100 000 du lot 16a selon ce compteur publié (pas un comptage local). Ne pas tronquer ni relever le plafond sans mesures. Format domains annoncé ; syntaxe et volume exacts non vérifiés.
- Phishing Army : https://phishing.army/downloads/ ; format domaines et manifeste SHA-256 annoncés. https://phishing.army/blocking-policy/ décrit la limitation des dommages collatéraux. https://phishing.army/license/ distingue GPLv3 du générateur et conditions des sources tierces ; droits d'intégration et redistribution non établis. Priorité de qualification technique si droits confirmés.
- URLhaus : https://urlhaus.abuse.ch/api/ ; conditions d'accès et usage commercial à examiner, pas de clé intégrée ni de compte imposé. Intégration directe différée.

## Portes d'admission
Vérifier droits de données et attribution, provenance et URL HTTPS fixe, format réel, volume, fraîcheur et procédure de retrait. Contrôler domaines partagés, faux positifs et exceptions ; aucun blocage massif de TLD ou hébergeurs. Mesurer coût de construction et pic mémoire, mémoire en activité et latence avant activation. Vérifier maintien de l'index précédent en cas d'échec. Pas de données tierces embarquées avant décision. SHA-256 seul ne prouve pas l'authenticité.

## Outil de préqualification
`python3 scripts/qualify-security-feed.py chemin-local` : lecture bornée, syntaxe ASCII deny-only, comptage unique et doublons, empreinte. Aucun réseau ni affichage de domaine. Le résultat ne signifie jamais approbation. Préfiltre conservateur, le parseur Java demeure l'autorité ; pas de garantie d'équivalence exhaustive. Tests exclusivement synthétiques. Ne pas importer une source réelle sans droits établis.

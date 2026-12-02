# Audit 1.5.1 — index compact et diagnostic v2

Base distante vérifiée : 3161750dd20217a75cbf4595335583753d24d0c7 (1.4.3). L'archive locale 1.4.3 est utilisée, puis le correctif 1.5.0 précédemment fourni est appliqué et inclus dans le correctif cumulatif 1.5.1. Les 14 fichiers préexistants modifiés ont des empreintes blob identiques à GitHub; les autres fichiers ne sont pas individuellement certifiés. Aucun push ni APK généré localement.

Rapports Redmi Android API 36 : 198577 blocages et 11 exceptions; PSS 163705/164081/173951 Kio hors VPN, 181473 Kio avec tunnel, puis 174571/175348/176997 Kio VPN actif. 18 traitements UDP4, 2 blocages, 0 échec, 8 paquets invalides ou non pris en charge; autres canaux non observés. 48 échanges JNI synthétiques réussis; aucune preuve de fuite, ni de latence supplémentaire imputable au VPN.

Index : chaînes triées, octets ASCII ou caractères UTF-16 pour préserver exactement les entrées non ASCII, offsets int, recherche binaire par suffixe sans créer de sous-chaîne. Priorité aux exceptions, compaction et normalisation historiques conservées. Pas de Bloom filter ni collision probabiliste. Les HashSet temporaires de construction restent présents, donc le pic de chargement et le PSS Android ne sont pas mesurés. La recherche binaire peut être plus lente que la table de hachage.

Diagnostics : histogrammes bornés (16 classes par canal), percentiles nearest-rank exprimés comme bornes supérieures (valeurs plafonnées à 300000 ms), -1 si aucun échantillon. Compteurs de consultations cache hit/miss, pas de taux de réussite global DNS. Classification prudente des rejets, ne modifie pas les décisions réseau, ne conserve aucune adresse ni paquet. Les extensions IPv6 ne sont pas toutes analysées par ce classificateur; la catégorie UDP_REJECTED/TCP_REJECTED ne prétend pas identifier une cause précise. Rapport v2 inclut les catégories mémoire Android et la taille utile des tableaux, pas le coût total du processus. Aucun envoi automatique.

Benchmark synthétique : 198577 domaines trackerN.example.net, 11 exceptions. JVM OpenJDK 21, heap 128 Mio, trois processus par version, GC demandé avant/après, estimation de heap retenu (non PSS). Ancienne représentation HashSet immuable reproduite sur corpus sans entrées redondantes. Valeurs brutes :
old retained heap delta bytes=22819704
packed retained heap delta bytes=6090248
old retained heap delta bytes=22818680
packed retained heap delta bytes=6090248
old retained heap delta bytes=22795680
packed retained heap delta bytes=6089224
Médiane ancien 22818680 octets, compact 6090248 octets (−73,31 %). Tableaux utiles 5647951 octets. Mesures approximatives et spécifiques au corpus/JVM; pas d'extrapolation chiffrée au PSS Redmi. Chronométrage alterné de 100000 recherches dans CompactIndexTest : ancien HashSet de référence et nouveau index; échauffement/JIT non contrôlé rigoureusement, résultats indicatifs.

Android SDK/Gradle/Rust non disponibles localement. CI et mesures physiques obligatoires. APK universel, identité V2, publication verrouillée conservés.

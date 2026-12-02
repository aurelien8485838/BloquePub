# Comparaison Redmi 1.4.3 / 1.5.1

1. Installer le Debug CI après vérification de signature; conserver les mêmes filtres si possible (198577/11 dans les rapports de référence). Ne pas contourner le contrôle Android de signature.
2. À réseau et paramètres identiques, attendre cinq minutes après actualisation. Ouvrir le centre de tests, VPN arrêté, lancer et exporter un rapport v2. Noter le nombre de règles et les catégories mémoire.
3. Activer le VPN, naviguer cinq minutes, lancer les tests, exporter. Tester les quatre transports avec une application distincte non exclue (voir TEST-CENTER-1.4.3.md). Consentement facultatif pour les tests HTTPS.
4. Refaire trois mesures après 30 minutes et après une actualisation des filtres. Comparer PSS, catégories Android, taille des tableaux et latences par canal. Les percentiles sont des bornes d'histogramme, et le cache hit/miss compte les consultations, pas les blocages.
5. Observer batterie pendant 24 h avec et sans VPN sous charge comparable. Les tests internes ne traversent pas le TUN. Une baisse de PSS n'est pas garantie par le benchmark JVM.

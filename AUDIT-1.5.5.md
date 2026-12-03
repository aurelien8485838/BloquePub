# Audit 1.5.5

Base : commit 4af6dcd1b4384d48902c3432e75d279fb02f7004, archive locale 1.5.4. Les empreintes des fichiers préexistants modifiés ont été confrontées à GitHub. Les autres fichiers n'ont pas tous été comparés.

Rapport physique 1.5.1 : quatre paquets rejetés classés IPV6_EXTENSION, six OTHER_PROTOCOL. Impossible de déterminer si les quatre extensions sont compatibles avec la nouvelle politique à partir des seuls compteurs. UDP acceptait déjà certaines extensions; la nouveauté principale est TCP, avec un parseur commun plus strict (ordre/doublons). La classification existante des rejets reste inchangée.

Le pseudo-en-tête du checksum TCP utilise la longueur du segment sans extensions. La normalisation conserve les adresses, le segment, la classe de trafic, le flow label et le hop limit; elle modifie uniquement le next header et la longueur, et retire les extensions validées. Les vrais fragments restent refusés. Aucun élargissement des destinations ou ports TCP. Aucun changement de filtre, cache, UI, Rust, JNI ou publication.

Tests : chaînes valides et invalides, checksum altéré, mauvais protocole/famille, limites, options inconnues, fragments, normalisation exacte, injection dans un vrai worker Java avec faux moteur natif, 10 000 mutations. Les contrôles sont synthétiques; aucun essai de traversée du TUN ou de normalisation avec moteur natif réel n'a été exécuté localement. Pas de benchmark de performance ni mesure physique supplémentaire. Le SDK Android, Gradle et Cargo ne sont pas disponibles ici. Publication officielle toujours verrouillée.

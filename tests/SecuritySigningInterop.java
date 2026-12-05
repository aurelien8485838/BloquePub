package fr.bloquepub.app;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.spec.X509EncodedKeySpec;

/** Host-only interoperability check using ephemeral synthetic fixtures. */
public final class SecuritySigningInterop {
    public static void main(String[] args) throws Exception {
        PublicKey key = KeyFactory.getInstance("RSA").generatePublic(
                new X509EncodedKeySpec(Files.readAllBytes(Path.of(args[0]))));
        byte[] wire = Files.readAllBytes(Path.of(args[1]));
        byte[] body = Files.readAllBytes(Path.of(args[2]));
        var d = SecurityManifestWire.decode(wire);
        var m = SecurityFeedManifest.verify("synthetic", key, 1, 100,
                d.source, d.sequence, d.expires, d.length, d.digest(), d.signature());
        if (m.sequence() != 2 || m.expires() != 200 || m.length() != body.length ||
                !MessageDigest.isEqual(m.digest(), MessageDigest.getInstance("SHA-256").digest(body)) ||
                !SecurityDomainFeed.read(new ByteArrayInputStream(body)).contains("example.test")) {
            throw new AssertionError("Unexpected signed fixture");
        }
        byte[] bad = d.signature();
        bad[0] ^= 1;
        try {
            SecurityFeedManifest.verify("synthetic", key, 1, 100,
                    d.source, d.sequence, d.expires, d.length, d.digest(), bad);
            throw new AssertionError("Tampered signature accepted");
        } catch (IOException expected) {
            // Authentication failure is required.
        }
        System.out.println("OpenSSL -> Java: signed envelope and tamper rejection verified");
    }
}

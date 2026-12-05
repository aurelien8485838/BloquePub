package fr.bloquepub.app;

import java.io.*;
import java.nio.file.*;
import java.nio.channels.*;
import java.security.PublicKey;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.function.LongSupplier;

/** Experimental orchestration. Disk is authoritative; no VPN publication here. */
final class SecurityFeedCoordinator {
    interface Download { byte[] fetch(String endpoint, SecurityFeedManifest manifest) throws IOException; }
    private final String source, endpoint;
    private final PublicKey key;
    private final SecurityFeedStore store;
    private final Path operationLock;
    private final LongSupplier clock;
    private final Download download;
    private final Set<String> base, exceptions;

    SecurityFeedCoordinator(Path directory, String source, String endpoint, PublicKey key,
                            Set<String> base, Set<String> exceptions, LongSupplier clock) throws IOException {
        this(directory, source, endpoint, key, base, exceptions, clock,
                (url, manifest) -> SecurityFeedTransport.download(url, url, manifest));
    }

    // Test seam; only the constructor above is intended for future production wiring.
    SecurityFeedCoordinator(Path directory, String source, String endpoint, PublicKey key,
                            Set<String> base, Set<String> exceptions, LongSupplier clock, Download download) throws IOException {
        SecurityFeedTransport.authorized(endpoint, endpoint);
        this.source = source; this.endpoint = endpoint; this.key = key;
        this.clock = Objects.requireNonNull(clock); this.download = Objects.requireNonNull(download);
        this.base = Collections.unmodifiableSet(new HashSet<>(base));
        this.exceptions = Collections.unmodifiableSet(new HashSet<>(exceptions));
        this.store = new SecurityFeedStore(directory, source, key);
        this.operationLock = directory.toRealPath().resolve("security-refresh.lock");
    }

    /** On any error, do not publish; recover explicitly from the authenticated disk record. */
    synchronized void update(String declaredSource, long sequence, long expires, int length,
                             byte[] digest, byte[] signature) throws IOException {
        RuleParser.checkInterrupted();
        try (FileChannel channel = openOperationLock(); FileLock lock = SecurityFeedStore.acquire(channel)) {
            updateLocked(declaredSource, sequence, expires, length, digest, signature);
        }
    }

    private FileChannel openOperationLock() throws IOException {
        return FileChannel.open(operationLock, StandardOpenOption.CREATE, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS);
    }

    private void updateLocked(String declaredSource, long sequence, long expires, int length,
                              byte[] digest, byte[] signature) throws IOException {
        RuleParser.checkInterrupted();
        byte[] hash = digest == null ? null : digest.clone();
        byte[] sig = signature == null ? null : signature.clone();
        SecurityFeedManifest m = SecurityFeedManifest.verify(source, key, store.floor(), clock.getAsLong(),
                declaredSource, sequence, expires, length, hash, sig);
        byte[] body = download.fetch(endpoint, m);
        if (body == null || body.length != length) throw new IOException("Invalid security download length");
        body = body.clone();
        try {
            if (!MessageDigest.isEqual(m.digest(), MessageDigest.getInstance("SHA-256").digest(body)))
                throw new IOException("Invalid security download digest");
        } catch (NoSuchAlgorithmException e) { throw new IOException(e); }
        // Preflight merged capacity before committing. Store independently revalidates signature and body.
        SecurityDomainFeed.candidate(base, exceptions, SecurityDomainFeed.read(new ByteArrayInputStream(body)));
        RuleParser.checkInterrupted();
        store.commit(clock.getAsLong(), sequence, expires, hash, sig, body);
    }

    /** A candidate and its provenance come from the same authenticated record. */
    static final class Candidate {
        final FilterIndex index;
        final SecurityFeedManifest manifest;
        final SecurityRulePublication.Inputs inputs;
        private Candidate(FilterIndex index, SecurityFeedManifest manifest, SecurityRulePublication.Inputs inputs) {
            this.index = index; this.manifest = manifest; this.inputs = inputs;
        }
    }

    /** Rebuild from disk after success or ambiguous failure; never silently fall back to stale data. */
    synchronized Candidate recoverCandidate() throws IOException {
        return recoverCandidate(null);
    }

    private Candidate recoverCandidate(SecurityRulePublication.Inputs inputs) throws IOException {
        RuleParser.checkInterrupted();
        SecurityFeedStore.Snapshot snapshot = store.snapshot(clock.getAsLong());
        FilterIndex result = SecurityDomainFeed.candidate(inputs == null ? base : inputs.deny,
                inputs == null ? exceptions : inputs.allow, snapshot.domains);
        RuleParser.checkInterrupted();
        long currentSequence = store.floor();
        long now = clock.getAsLong();
        if (now < 0 || snapshot.manifest.expires() <= now || currentSequence != snapshot.manifest.sequence())
            throw new IOException("Security candidate expired or superseded");
        RuleParser.checkInterrupted();
        return new Candidate(result, snapshot.manifest, inputs);
    }

    /** Publication contract for cooperating coordinators. Callback must be short, atomic,
     * non-reentrant and must not perform I/O. Caller owns rules/cache synchronization.
     * All production writers must use this coordinator; direct store commits are not covered. */
    interface Publisher { void publish(Candidate candidate) throws IOException; }
    synchronized void publishCurrent(Publisher publisher) throws IOException {
        Objects.requireNonNull(publisher);
        RuleParser.checkInterrupted();
        try (FileChannel channel = openOperationLock(); FileLock lock = SecurityFeedStore.acquire(channel)) {
            Candidate candidate = recoverCandidate();
            RuleParser.checkInterrupted();
            long now = clock.getAsLong();
            if (now < 0 || candidate.manifest.expires() <= now)
                throw new IOException("Security candidate expired before publication");
            publisher.publish(candidate);
        }
    }

    /** Generation-bound publication: build from the exact inputs of the installed baseline,
     * not the possibly stale sets captured when this coordinator was created. */
    synchronized void publishCurrent(SecurityRulePublication gate, SecurityRulePublication.Inputs inputs) throws IOException {
        Objects.requireNonNull(gate); Objects.requireNonNull(inputs);
        RuleParser.checkInterrupted();
        try (FileChannel channel = openOperationLock(); FileLock lock = SecurityFeedStore.acquire(channel)) {
            Candidate candidate = recoverCandidate(inputs);
            gate.publish(inputs, candidate, clock.getAsLong());
        }
    }

    // Existing host tests use this convenience method; future VPN publication must use provenance.
    synchronized FilterIndex recover() throws IOException {
        return recoverCandidate().index;
    }
}

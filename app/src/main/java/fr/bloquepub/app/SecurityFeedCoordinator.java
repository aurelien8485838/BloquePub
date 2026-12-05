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
    private final Trust trust;
    private final PublicKey key;
    private final SecurityFeedStore store;
    private final Path operationLock;
    private final LongSupplier clock;
    private final Download download;
    private final Set<String> base, exceptions;

    /** Local trust configuration, not metadata supplied by the feed. */
    static final class Trust {
        final String source, endpoint;
        private final java.math.BigInteger modulus, exponent;
        Trust(String source, String endpoint, PublicKey key) throws IOException {
            SecurityFeedTransport.authorized(endpoint, endpoint);
            if (source == null || !source.matches("[a-z0-9][a-z0-9-]{0,63}") ||
                    !(key instanceof java.security.interfaces.RSAPublicKey))
                throw new IOException("Invalid security trust configuration");
            java.security.interfaces.RSAPublicKey rsa = (java.security.interfaces.RSAPublicKey) key;
            this.modulus = rsa.getModulus(); this.exponent = rsa.getPublicExponent();
            if (modulus.bitLength() < 2048 || modulus.bitLength() > 4096 || exponent.signum() <= 0)
                throw new IOException("Invalid security trust key");
            this.source = source; this.endpoint = endpoint;
        }
        boolean matches(Trust other) {
            return other != null && source.equals(other.source) && endpoint.equals(other.endpoint)
                    && modulus.equals(other.modulus) && exponent.equals(other.exponent);
        }
    }

    SecurityFeedCoordinator(Path directory, String source, String endpoint, PublicKey key,
                            Set<String> base, Set<String> exceptions, LongSupplier clock) throws IOException {
        this(directory, source, endpoint, key, base, exceptions, clock,
                (url, manifest) -> SecurityFeedTransport.download(url, url, manifest));
    }

    // Test seam; only the constructor above is intended for future production wiring.
    SecurityFeedCoordinator(Path directory, String source, String endpoint, PublicKey key,
                            Set<String> base, Set<String> exceptions, LongSupplier clock, Download download) throws IOException {
        this.trust = new Trust(source, endpoint, key);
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
            updateLocked(declaredSource, sequence, expires, length, digest, signature, null);
        }
    }

    private FileChannel openOperationLock() throws IOException {
        return FileChannel.open(operationLock, StandardOpenOption.CREATE, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS);
    }

    private void updateLocked(String declaredSource, long sequence, long expires, int length,
                              byte[] digest, byte[] signature, SecurityRulePublication.Inputs inputs) throws IOException {
        RuleParser.checkInterrupted();
        byte[] hash = digest == null ? null : digest.clone();
        byte[] sig = signature == null ? null : signature.clone();
        long now = clock.getAsLong();
        SecurityFeedManifest.requireFresh(expires, now);
        SecurityFeedManifest m = SecurityFeedManifest.verify(source, key, store.floor(), now,
                declaredSource, sequence, expires, length, hash, sig);
        // Authentication and rollback-floor parsing can take time; recheck before opening the connection.
        SecurityFeedManifest.requireFresh(m.expires(),clock.getAsLong());
        RuleParser.checkInterrupted();
        byte[] body = download.fetch(endpoint, m);
        if (body == null || body.length != length) throw new IOException("Invalid security download length");
        body = body.clone();
        try {
            if (!MessageDigest.isEqual(m.digest(), MessageDigest.getInstance("SHA-256").digest(body)))
                throw new IOException("Invalid security download digest");
        } catch (NoSuchAlgorithmException e) { throw new IOException(e); }
        // Preflight exact union capacity without building a disposable packed index.
        // Store independently revalidates signature and body.
        SecurityDomainFeed.validateCapacity(inputs == null ? base : inputs.deny, inputs == null ? exceptions : inputs.allow, SecurityDomainFeed.read(new ByteArrayInputStream(body)));
        RuleParser.checkInterrupted();
        store.commit(clock.getAsLong(), sequence, expires, hash, sig, body);
    }

    /** Update and publish against the installed baseline under one operation lock. */
    synchronized void updateCurrent(SecurityRulePublication gate, SecurityRulePublication.Inputs inputs,
                                    String declaredSource,long sequence,long expires,int length,
                                    byte[] digest,byte[] signature)throws IOException {
        gate.requireTrust(trust);
        RuleParser.checkInterrupted();
        try(FileChannel channel=openOperationLock();FileLock lock=SecurityFeedStore.acquire(channel)) {
            gate.requireInstalled(inputs);
            updateLocked(declaredSource,sequence,expires,length,digest,signature,inputs);
            gate.publish(inputs,recoverCandidate(inputs),clock);
        }
    }

    /** A candidate and its provenance come from the same authenticated record. */
    static final class Candidate {
        final FilterIndex index;
        final SecurityFeedManifest manifest;
        final SecurityRulePublication.Inputs inputs;
        final Trust trust;
        private Candidate(FilterIndex index, SecurityFeedManifest manifest, SecurityRulePublication.Inputs inputs, Trust trust) {
            this.index = index; this.manifest = manifest; this.inputs = inputs; this.trust = trust;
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
        SecurityFeedManifest.requireFresh(snapshot.manifest.expires(),now);
        if (currentSequence != snapshot.manifest.sequence())
            throw new IOException("Security candidate expired or superseded");
        RuleParser.checkInterrupted();
        return new Candidate(result, snapshot.manifest, inputs, trust);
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
            SecurityFeedManifest.requireFresh(candidate.manifest.expires(),now);
            publisher.publish(candidate);
        }
    }

    /** Generation-bound publication: build from the exact inputs of the installed baseline,
     * not the possibly stale sets captured when this coordinator was created. */
    synchronized void publishCurrent(SecurityRulePublication gate, SecurityRulePublication.Inputs inputs) throws IOException {
        Objects.requireNonNull(gate); Objects.requireNonNull(inputs);
        gate.requireTrust(trust);
        RuleParser.checkInterrupted();
        try (FileChannel channel = openOperationLock(); FileLock lock = SecurityFeedStore.acquire(channel)) {
            Candidate candidate = recoverCandidate(inputs);
            gate.publish(inputs, candidate, clock);
        }
    }

    /** Replace a baseline and its protection together, under the operation lock. */
    synchronized void installProtectedBase(SecurityRulePublication gate, SecurityRulePublication.Inputs inputs) throws IOException {
        Objects.requireNonNull(gate); Objects.requireNonNull(inputs);
        gate.requireTrust(trust);
        RuleParser.checkInterrupted();
        try (FileChannel channel = openOperationLock(); FileLock lock = SecurityFeedStore.acquire(channel)) {
            Candidate candidate = recoverCandidate(inputs);
            gate.installProtectedBase(inputs, candidate, clock);
        }
    }

    /** Runtime baseline replacement: prepare under the security operation lock, then persist the
     * ordinary filters, then recheck freshness and publish. The persistence callback is invoked
     * at most once. Failure after persistence is reported, not silently published or retried. */
    synchronized void installProtectedBase(SecurityRulePublication gate, SecurityRulePublication.Inputs inputs,
                                           RuleRuntime.Persist persist) throws IOException {
        Objects.requireNonNull(gate);Objects.requireNonNull(inputs);Objects.requireNonNull(persist);
        gate.requireTrust(trust);RuleParser.checkInterrupted();
        try (FileChannel channel=openOperationLock();FileLock lock=SecurityFeedStore.acquire(channel)) {
            Candidate candidate=recoverCandidate(inputs);
            gate.validateProtectedBase(inputs,candidate,clock);
            RuleParser.checkInterrupted();
            persist.commit();
            gate.installProtectedBase(inputs,candidate,clock);
        }
    }

    // Existing host tests use this convenience method; future VPN publication must use provenance.
    synchronized FilterIndex recover() throws IOException {
        return recoverCandidate().index;
    }
}

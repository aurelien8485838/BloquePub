package fr.bloquepub.app;

import java.io.IOException;
import java.util.*;

/** Experimental generation gate for the future DNS integration. No Android I/O.
 * All baseline/exception changes must use this gate before building new rules. */
final class SecurityRulePublication {
    static final class State {
        final FilterIndex index;
        final SecurityFeedManifest manifest;
        private State(FilterIndex index, SecurityFeedManifest manifest) {
            this.index = index; this.manifest = manifest;
        }
    }
    // The generation identity does not retain large rule sets or the previous index.
    static final class Generation {
        private Generation() {}
    }
    /** Temporary, immutable inputs bound to a successfully installed baseline. */
    static final class Inputs {
        private final Generation generation;
        final Set<String> deny, allow;
        private Inputs(Generation generation, Set<String> deny, Set<String> allow) {
            this.generation = generation; this.deny = deny; this.allow = allow;
        }
    }
    private final String source;
    private SecurityFeedManifest accepted;
    private Generation generation = new Generation();
    private boolean ready;
    private volatile State state = new State(new FilterIndex(Collections.emptySet(), Collections.emptySet()), null);

    SecurityRulePublication(String source) {
        if (source == null || !source.matches("[a-z0-9][a-z0-9-]{0,63}"))
            throw new IllegalArgumentException("Invalid security source");
        this.source = source;
    }

    State current() { return state; }

    /** Invalidate pending candidates before an advertising/exception change is prepared.
     * Keep serving the last complete state until its replacement is available. */
    synchronized Generation beginBaseChange() {
        generation = new Generation(); ready = false; return generation;
    }

    /** Build outside the publication monitor; reject a superseded baseline on commit.
     * Caller supplies exclusive, normalized parsed rules including all exceptions. */
    Inputs installBase(Generation expected, Set<String> deny, Set<String> allow) throws IOException {
        RuleParser.checkInterrupted();
        if (deny.size() > RuleParser.MAX_RULES || allow.size() > RuleParser.MAX_RULES)
            throw new IOException("Baseline too large");
        Set<String> d = Collections.unmodifiableSet(new HashSet<>(deny));
        Set<String> a = Collections.unmodifiableSet(new HashSet<>(allow));
        FilterIndex index = new FilterIndex(d, a);
        RuleParser.checkInterrupted();
        synchronized (this) {
            if (expected != generation || ready) throw new IOException("Baseline superseded or already installed");
            RuleParser.checkInterrupted();
            state = new State(index, null); ready = true;
            return new Inputs(generation, d, a);
        }
    }

    /** Only the coordinator can construct a candidate bound to these exact inputs.
     * Called under its operation lock. No I/O or large allocation under this monitor. */
    synchronized void publish(Inputs inputs, SecurityFeedCoordinator.Candidate candidate, long now) throws IOException {
        RuleParser.checkInterrupted();
        if (!ready || inputs == null || inputs.generation != generation || candidate == null || candidate.inputs != inputs)
            throw new IOException("Security candidate baseline superseded");
        SecurityFeedManifest m = candidate.manifest;
        if (now < 0 || m.expires() <= now) throw new IOException("Security candidate expired");
        if (!source.equals(m.source()) || (accepted != null && (m.sequence() < accepted.sequence() ||
                (m.sequence() == accepted.sequence() && (m.expires() != accepted.expires() ||
                        m.length() != accepted.length() || !java.security.MessageDigest.isEqual(m.digest(), accepted.digest()))))))
            throw new IOException("Security candidate superseded or wrong source");
        state = new State(candidate.index, m);
        accepted = m;
    }
}

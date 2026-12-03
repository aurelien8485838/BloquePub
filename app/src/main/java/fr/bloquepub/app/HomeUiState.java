package fr.bloquepub.app;

/** Presentation only: never starts, stops or changes the VPN. */
enum HomeUiState {
    ACTIVE, PAUSED, STARTING, RECONNECTING, DEGRADED, DNS_OUTAGE, DNS_OUTAGE_UDP_ONLY, INCIDENT, TRANSITION;

    static HomeUiState resolve(boolean active, boolean recovering, TcpHealth.State tcp, boolean hasError, boolean dnsOutage) {
        if (recovering) return RECONNECTING;
        if (!active) return hasError ? INCIDENT : PAUSED;
        if (dnsOutage) return tcp==TcpHealth.State.DEGRADED ? DNS_OUTAGE_UDP_ONLY : DNS_OUTAGE;
        switch (tcp) {
            case READY: return ACTIVE;
            case STARTING: return STARTING;
            case DEGRADED: return DEGRADED;
            default: return TRANSITION;
        }
    }

    boolean full() { return this == ACTIVE; }
    boolean warning() { return this == DNS_OUTAGE || this == DNS_OUTAGE_UDP_ONLY || this == DEGRADED || this == INCIDENT; }
}

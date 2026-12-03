package fr.bloquepub.app;

/** Presentation only: never starts, stops or changes the VPN. */
enum HomeUiState {
    ACTIVE, PAUSED, STARTING, RECONNECTING, DEGRADED, INCIDENT, TRANSITION;

    static HomeUiState resolve(boolean active, boolean recovering, TcpHealth.State tcp, boolean hasError) {
        if (recovering) return RECONNECTING;
        if (!active) return hasError ? INCIDENT : PAUSED;
        switch (tcp) {
            case READY: return ACTIVE;
            case STARTING: return STARTING;
            case DEGRADED: return DEGRADED;
            default: return TRANSITION;
        }
    }

    boolean full() { return this == ACTIVE; }
    boolean warning() { return this == DEGRADED || this == INCIDENT; }
}

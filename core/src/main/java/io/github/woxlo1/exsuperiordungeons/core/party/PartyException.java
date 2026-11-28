package io.github.woxlo1.exsuperiordungeons.core.party;

/** Thrown when a party operation is rejected. Carries a stable machine code. */
public final class PartyException extends RuntimeException {

    private final PartyError error;

    public PartyException(PartyError error) {
        super("Party operation rejected: " + error);
        this.error = error;
    }

    /** Returns the stable rejection code. */
    public PartyError error() {
        return error;
    }
}

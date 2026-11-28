package io.github.woxlo1.exsuperiordungeons.core.party;

import java.util.Locale;

/** Machine-readable party rejections. The host maps these to i18n keys. */
public enum PartyError {

    NOT_MEMBER,
    ALREADY_MEMBER,
    PARTY_FULL,
    NOT_LEADER,
    NOT_READY,
    RUN_ALREADY_STARTED,
    CLOSED;

    /** Returns the catalog suffix for this error, for example {@code not-member}. */
    public String key() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }
}

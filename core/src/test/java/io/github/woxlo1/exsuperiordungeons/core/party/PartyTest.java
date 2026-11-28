package io.github.woxlo1.exsuperiordungeons.core.party;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import io.github.woxlo1.exsuperiordungeons.core.dungeon.PartyLimits;

/** Covers party membership, size rules, leader transfer and the ready gate. */
class PartyTest {

    private static final UUID LEADER = UUID.randomUUID();
    private static final UUID MEMBER = UUID.randomUUID();

    @Test
    void joinsWithinLimitsAndRejectsDuplicateOrFullParties() {
        Party party = Party.create("example", "ABC234", new PartyLimits(1, 2), member(LEADER, "Leader"));

        party.join(member(MEMBER, "Member"));
        assertEquals(2, party.size());
        assertThrows(PartyException.class, () -> party.join(member(MEMBER, "Member")));
        assertThrows(PartyException.class, () -> party.join(member(UUID.randomUUID(), "Third")));
        assertEquals(PartyError.PARTY_FULL,
                assertThrows(PartyException.class,
                        () -> party.join(member(UUID.randomUUID(), "Third"))).error());
    }

    @Test
    void transfersLeadershipWhenLeaderLeavesAndClosesWhenEmpty() {
        Party party = Party.create("example", "ABC234", PartyLimits.unlimited(), member(LEADER, "Leader"));
        party.join(member(MEMBER, "Member"));

        party.leave(LEADER);
        assertEquals(MEMBER, party.leaderId());
        assertFalse(party.isClosed());

        party.leave(MEMBER);
        assertNull(party.leaderId());
        assertTrue(party.isClosed());
        assertThrows(PartyException.class,
                () -> party.join(member(UUID.randomUUID(), "Late")));
    }

    @Test
    void requiresEveryMemberReadyAndMinSizeBeforeStart() {
        Party party = Party.create("example", "ABC234", new PartyLimits(2, 4), member(LEADER, "Leader"));

        party.setReady(LEADER, true);
        assertFalse(party.allReady());
        assertThrows(PartyException.class, () -> party.markStarted(LEADER));

        party.join(member(MEMBER, "Member"));
        assertFalse(party.allReady());
        party.setReady(MEMBER, true);
        assertTrue(party.allReady());

        assertThrows(PartyException.class, () -> party.markStarted(MEMBER));
        assertEquals(PartyError.NOT_LEADER,
                assertThrows(PartyException.class, () -> party.markStarted(MEMBER)).error());
        party.markStarted(LEADER);
        assertTrue(party.isStarted());
        assertThrows(PartyException.class, () -> party.join(member(UUID.randomUUID(), "Late")));
    }

    @Test
    void rejectsReadyChangesFromNonMembersAndOtherMembersCopy() {
        Party party = Party.create("example", "ABC234", PartyLimits.unlimited(), member(LEADER, "Leader"));

        assertThrows(PartyException.class, () -> party.setReady(MEMBER, true));
        party.setReady(LEADER, true);
        party.setReady(LEADER, false);
        assertFalse(party.allReady());
        party.setReady(LEADER, true);

        Party.Snapshot snapshot = party.snapshot();
        assertTrue(snapshot.ready().contains(LEADER));
        assertEquals(1, snapshot.members().size());
        assertEquals(LEADER, snapshot.members().get(0).uuid());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.members().clear());
    }

    private static Party.Member member(UUID uuid, String name) {
        return new Party.Member(uuid, name);
    }
}

package io.github.woxlo1.exsuperiordungeons.core.party;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import io.github.woxlo1.exsuperiordungeons.core.dungeon.PartyLimits;

/** Thread-safe party membership, leader transfer and ready-check state. */
public final class Party {

    /** One party member. The name is only for display; the UUID is the identity. */
    public record Member(UUID uuid, String name) {
        public Member {
            Objects.requireNonNull(uuid, "uuid");
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("Member name must not be blank");
            }
        }
    }

    /** Immutable view of a party. */
    public record Snapshot(List<Member> members, Set<UUID> ready, UUID leaderId, String joinCode,
            String dungeonId, PartyLimits limits, boolean started, boolean closed) {
    }

    private final Object lock = new Object();
    private final String dungeonId;
    private final String joinCode;
    private final PartyLimits limits;
    private final Map<UUID, Member> members = new LinkedHashMap<>();
    private final Set<UUID> ready = new HashSet<>();
    private UUID leaderId;
    private boolean started;
    private boolean closed;

    private Party(String dungeonId, String joinCode, PartyLimits limits, Member leader) {
        this.dungeonId = dungeonId;
        this.joinCode = joinCode;
        this.limits = limits;
        this.members.put(leader.uuid(), leader);
        this.leaderId = leader.uuid();
    }

    /** Creates a party with the given leader already joined. */
    public static Party create(String dungeonId, String joinCode, PartyLimits limits, Member leader) {
        if (dungeonId == null || dungeonId.isBlank()) {
            throw new IllegalArgumentException("Missing dungeon id");
        }
        if (joinCode == null || joinCode.isBlank()) {
            throw new IllegalArgumentException("Missing join code");
        }
        if (limits == null) {
            throw new IllegalArgumentException("Missing party limits");
        }
        return new Party(dungeonId, joinCode, limits, leader);
    }

    /** Returns an immutable snapshot of the current party state. */
    public Snapshot snapshot() {
        synchronized (lock) {
            return new Snapshot(List.copyOf(new ArrayList<>(members.values())),
                    Set.copyOf(ready), leaderId, joinCode, dungeonId, limits, started, closed);
        }
    }

    /** Adds a member, enforcing the dungeon's party-size bounds. */
    public void join(Member member) {
        synchronized (lock) {
            rejectUnjoinable();
            if (members.containsKey(member.uuid())) {
                throw new PartyException(PartyError.ALREADY_MEMBER);
            }
            if (members.size() >= limits.maxSize()) {
                throw new PartyException(PartyError.PARTY_FULL);
            }
            members.put(member.uuid(), member);
        }
    }

    /** Removes a member and transfers leadership to the earliest remaining member. */
    public void leave(UUID playerId) {
        synchronized (lock) {
            if (!members.containsKey(playerId)) {
                throw new PartyException(PartyError.NOT_MEMBER);
            }
            members.remove(playerId);
            ready.remove(playerId);
            if (playerId.equals(leaderId)) {
                leaderId = members.keySet().stream().findFirst().orElse(null);
            }
            if (members.isEmpty()) {
                closed = true;
            }
        }
    }

    /** Sets or clears a member's ready flag. */
    public void setReady(UUID playerId, boolean value) {
        synchronized (lock) {
            if (started) {
                throw new PartyException(PartyError.RUN_ALREADY_STARTED);
            }
            if (closed) {
                throw new PartyException(PartyError.CLOSED);
            }
            if (!members.containsKey(playerId)) {
                throw new PartyException(PartyError.NOT_MEMBER);
            }
            if (value) {
                ready.add(playerId);
            } else {
                ready.remove(playerId);
            }
        }
    }

    /** Returns whether the party meets the minimum size and every member is ready. */
    public boolean allReady() {
        synchronized (lock) {
            if (closed || started || !limits.accepts(members.size())) {
                return false;
            }
            return members.keySet().stream().allMatch(ready::contains);
        }
    }

    /** Marks the run as started. Only the leader may do this and everyone must be ready. */
    public void markStarted(UUID playerId) {
        synchronized (lock) {
            rejectUnjoinable();
            Objects.requireNonNull(playerId, "playerId");
            if (!playerId.equals(leaderId)) {
                throw new PartyException(PartyError.NOT_LEADER);
            }
            if (!allReady()) {
                throw new PartyException(PartyError.NOT_READY);
            }
            started = true;
        }
    }

    /** Closes the party so no further joins or ready changes are accepted. */
    public void close() {
        synchronized (lock) {
            closed = true;
        }
    }

    public String joinCode() {
        return joinCode;
    }

    public String dungeonId() {
        return dungeonId;
    }

    public PartyLimits limits() {
        return limits;
    }

    public int size() {
        synchronized (lock) {
            return members.size();
        }
    }

    public boolean isEmpty() {
        return size() == 0;
    }

    public boolean isStarted() {
        synchronized (lock) {
            return started;
        }
    }

    public boolean isClosed() {
        synchronized (lock) {
            return closed;
        }
    }

    public boolean isMember(UUID playerId) {
        synchronized (lock) {
            return members.containsKey(playerId);
        }
    }

    public UUID leaderId() {
        synchronized (lock) {
            return leaderId;
        }
    }

    private void rejectUnjoinable() {
        if (closed) {
            throw new PartyException(PartyError.CLOSED);
        }
        if (started) {
            throw new PartyException(PartyError.RUN_ALREADY_STARTED);
        }
    }
}

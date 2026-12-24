package com.red_escuela.backend.shared.permission;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class PersonPermissionSnapshotCache {

    private static final Duration TTL = Duration.ofSeconds(30);
    private static final int MAX_ENTRIES = 5000;

    private final PersonPermissionExtensionSource source;
    private final Clock clock;
    private final boolean enabled;
    private final AtomicLong generation = new AtomicLong();
    private final Map<Key, Entry> entries = new ConcurrentHashMap<>();

    public PersonPermissionSnapshotCache(PersonPermissionExtensionSource source, Clock clock,
                                         @Value("${app.person-permissions.enabled:true}") boolean enabled) {
        this.source = source;
        this.clock = clock;
        this.enabled = enabled;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public PersonPermissionSnapshot current(Long personId, String roleName) {
        if (!enabled || personId == null) {
            return PersonPermissionSnapshot.EMPTY;
        }
        Instant now = clock.instant();
        Key key = new Key(personId, roleName);
        Entry held = entries.get(key);
        if (held == null || !now.isBefore(held.expiresAt())) {
            held = load(key, now);
        }
        return held.snapshot().inForceAt(LocalDateTime.now(clock));
    }

    public void invalidate(Long personId) {
        generation.incrementAndGet();
        entries.keySet().removeIf(key -> key.personId().equals(personId));
    }

    public void invalidateAll() {
        generation.incrementAndGet();
        entries.clear();
    }

    private Entry load(Key key, Instant now) {
        long loadedAt = generation.get();
        PersonPermissionSnapshot snapshot = source.load(key.personId(), key.roleName(), LocalDateTime.now(clock));
        Entry fresh = new Entry(snapshot, now.plus(TTL));
        if (generation.get() == loadedAt) {
            if (entries.size() >= MAX_ENTRIES) {
                entries.clear();
            }
            entries.put(key, fresh);
        }
        return fresh;
    }

    private record Key(Long personId, String roleName) {
    }

    private record Entry(PersonPermissionSnapshot snapshot, Instant expiresAt) {
    }
}

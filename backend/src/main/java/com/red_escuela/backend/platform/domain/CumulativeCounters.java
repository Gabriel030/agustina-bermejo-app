package com.red_escuela.backend.platform.domain;

import java.util.HashMap;
import java.util.Map;

public record CumulativeCounters<K>(Map<K, Long> values) {

    public CumulativeCounters {
        values = Map.copyOf(values);
    }

    public boolean droppedSince(CumulativeCounters<K> previous) {
        return previous.values.entrySet().stream()
                .anyMatch(entry -> values.getOrDefault(entry.getKey(), 0L) < entry.getValue());
    }

    public Map<K, Long> deltaSince(CumulativeCounters<K> previous) {
        Map<K, Long> delta = new HashMap<>();
        values.forEach((key, current) -> delta.put(key, current - previous.values.getOrDefault(key, 0L)));
        return delta;
    }
}

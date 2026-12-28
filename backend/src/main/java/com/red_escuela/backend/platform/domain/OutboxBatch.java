package com.red_escuela.backend.platform.domain;

import java.util.ArrayList;
import java.util.List;

public final class OutboxBatch {

    public static final int MAX_MESSAGES = 20;
    public static final int MAX_BYTES = 512 * 1024;

    private final List<OutboundMessage> messages;

    private OutboxBatch(List<OutboundMessage> messages) {
        this.messages = messages;
    }

    public static OutboxBatch takingFrom(List<OutboundMessage> candidates) {
        List<OutboundMessage> chosen = new ArrayList<>();
        int bytes = 0;
        for (OutboundMessage candidate : candidates) {
            int bytesWithCandidate = bytes + candidate.sizeInBytes();
            boolean full = chosen.size() >= MAX_MESSAGES;
            boolean tooHeavy = !chosen.isEmpty() && bytesWithCandidate > MAX_BYTES;
            if (full || tooHeavy) {
                break;
            }
            chosen.add(candidate);
            bytes = bytesWithCandidate;
        }
        return new OutboxBatch(List.copyOf(chosen));
    }

    public List<OutboundMessage> messages() {
        return messages;
    }

    public boolean isEmpty() {
        return messages.isEmpty();
    }
}

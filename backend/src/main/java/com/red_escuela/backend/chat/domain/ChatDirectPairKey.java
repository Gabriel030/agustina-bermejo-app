package com.red_escuela.backend.chat.domain;

public final class ChatDirectPairKey {

    private ChatDirectPairKey() {
    }

    public static String of(Long firstPersonId, Long secondPersonId) {
        long lower = Math.min(firstPersonId, secondPersonId);
        long higher = Math.max(firstPersonId, secondPersonId);
        return lower + ":" + higher;
    }
}

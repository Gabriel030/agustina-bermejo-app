package com.red_escuela.backend.chat.domain;

public record ChatReachFacts(
        boolean sameParticipant,
        boolean initiatorIsStudent,
        boolean targetIsStudent,
        boolean initiatorMayMessageAnyStudent,
        boolean initiatorServesTarget,
        boolean targetServesInitiator,
        boolean studentsMayStartConversations) {
}

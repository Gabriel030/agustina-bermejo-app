package com.red_escuela.backend.chat.policy;

import com.red_escuela.backend.chat.domain.ChatReachFacts;
import com.red_escuela.backend.chat.exception.ChatParticipantNotAllowedException;

public final class ChatReachPolicy {

    private ChatReachPolicy() {
    }

    public static void requireCanStartConversation(ChatReachFacts facts) {
        if (!canStartConversation(facts)) {
            throw new ChatParticipantNotAllowedException();
        }
    }

    public static boolean canStartConversation(ChatReachFacts facts) {
        if (facts.sameParticipant()) {
            return false;
        }
        return staffMayWriteToStudent(facts) || studentMayWriteToStaff(facts);
    }

    private static boolean staffMayWriteToStudent(ChatReachFacts facts) {
        return facts.targetIsStudent() && (facts.initiatorMayMessageAnyStudent() || facts.initiatorServesTarget());
    }

    private static boolean studentMayWriteToStaff(ChatReachFacts facts) {
        return facts.initiatorIsStudent() && facts.studentsMayStartConversations() && facts.targetServesInitiator();
    }
}

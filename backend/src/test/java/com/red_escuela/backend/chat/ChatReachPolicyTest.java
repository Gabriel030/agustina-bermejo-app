package com.red_escuela.backend.chat;

import com.red_escuela.backend.chat.domain.ChatReachFacts;
import com.red_escuela.backend.chat.exception.ChatParticipantNotAllowedException;
import com.red_escuela.backend.chat.policy.ChatReachPolicy;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ChatReachPolicyTest {

    private static ChatReachFacts facts(boolean sameParticipant, boolean initiatorIsStudent, boolean targetIsStudent,
                                        boolean mayMessageAnyStudent, boolean initiatorServesTarget, boolean targetServesInitiator,
                                        boolean studentsMayStart) {
        return new ChatReachFacts(sameParticipant, initiatorIsStudent, targetIsStudent, mayMessageAnyStudent, initiatorServesTarget,
                targetServesInitiator, studentsMayStart);
    }

    @Test
    void staffWithTheAnyStudentPermissionCanWriteToAnyStudent() {
        assertThat(ChatReachPolicy.canStartConversation(facts(false, false, true, true, false, false, true))).isTrue();
    }

    @Test
    void teacherCanWriteOnlyToStudentsOfTheirOwnSections() {
        assertThat(ChatReachPolicy.canStartConversation(facts(false, false, true, false, true, false, true))).isTrue();
        assertThat(ChatReachPolicy.canStartConversation(facts(false, false, true, false, false, false, true))).isFalse();
    }

    @Test
    void staffCannotWriteToSomeoneWhoIsNotAStudent() {
        assertThat(ChatReachPolicy.canStartConversation(facts(false, false, false, true, true, false, true))).isFalse();
    }

    @Test
    void studentCanWriteToTheirTeacherWhileStudentsMayStartConversations() {
        assertThat(ChatReachPolicy.canStartConversation(facts(false, true, false, false, false, true, true))).isTrue();
    }

    @Test
    void studentCannotStartAConversationInRepliesOnlyMode() {
        assertThat(ChatReachPolicy.canStartConversation(facts(false, true, false, false, false, true, false))).isFalse();
    }

    @Test
    void studentCannotWriteToStaffWhoDoesNotServeThem() {
        assertThat(ChatReachPolicy.canStartConversation(facts(false, true, false, false, false, false, true))).isFalse();
    }

    @Test
    void studentCannotWriteToAnotherStudent() {
        assertThat(ChatReachPolicy.canStartConversation(facts(false, true, true, false, false, false, true))).isFalse();
    }

    @Test
    void nobodyCanStartAConversationWithThemselves() {
        assertThat(ChatReachPolicy.canStartConversation(facts(true, true, true, true, true, true, true))).isFalse();
    }

    @Test
    void requiringAForbiddenConversationThrows() {
        assertThatThrownBy(() -> ChatReachPolicy.requireCanStartConversation(facts(false, true, true, false, false, false, true)))
                .isInstanceOf(ChatParticipantNotAllowedException.class);
    }
}

package com.red_escuela.backend.chat.specialist;

import com.red_escuela.backend.chat.domain.ChatReachFacts;
import com.red_escuela.backend.shared.permission.PermissionGate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class ChatReachFactsFinder {

    static final String MESSAGE_ANY_STUDENT_PERMISSION = "chat.message_any_student";

    private final StaffStudentRelationFinder staffStudentRelationFinder;
    private final ChatSettingsReader chatSettingsReader;
    private final PermissionGate permissionGate;

    public ChatReachFactsFinder(StaffStudentRelationFinder staffStudentRelationFinder, ChatSettingsReader chatSettingsReader,
                                PermissionGate permissionGate) {
        this.staffStudentRelationFinder = staffStudentRelationFinder;
        this.chatSettingsReader = chatSettingsReader;
        this.permissionGate = permissionGate;
    }

    public ChatReachFacts findFacts(Long initiatorPersonId, Long targetPersonId) {
        if (initiatorPersonId.equals(targetPersonId)) {
            return new ChatReachFacts(true, false, false, false, false, false, false);
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean mayMessageAnyStudent = permissionGate.allows(authentication, MESSAGE_ANY_STUDENT_PERMISSION);
        return new ChatReachFacts(false,
                staffStudentRelationFinder.isStudent(initiatorPersonId),
                staffStudentRelationFinder.isStudent(targetPersonId),
                mayMessageAnyStudent,
                staffStudentRelationFinder.staffServesStudent(initiatorPersonId, targetPersonId),
                staffStudentRelationFinder.staffServesStudent(targetPersonId, initiatorPersonId),
                chatSettingsReader.studentsMayStartConversations());
    }
}

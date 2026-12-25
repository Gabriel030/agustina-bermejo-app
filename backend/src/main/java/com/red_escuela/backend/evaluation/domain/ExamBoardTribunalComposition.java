package com.red_escuela.backend.evaluation.domain;

import com.red_escuela.backend.evaluation.exception.ExamBoardTribunalDuplicateInstructorException;
import com.red_escuela.backend.evaluation.exception.ExamBoardTribunalPresidentRequiredException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public record ExamBoardTribunalComposition(Long presidentInstructorId, List<Long> memberInstructorIds) {

    public static ExamBoardTribunalComposition of(Long presidentInstructorId, List<Long> memberInstructorIds) {
        if (presidentInstructorId == null) {
            throw new ExamBoardTribunalPresidentRequiredException();
        }
        ExamBoardTribunalComposition composition = existing(presidentInstructorId, memberInstructorIds);
        composition.requireNoRepeatedInstructor();
        return composition;
    }

    public static ExamBoardTribunalComposition existing(Long presidentInstructorId, List<Long> memberInstructorIds) {
        List<Long> members = memberInstructorIds == null ? List.of() : List.copyOf(memberInstructorIds);
        return new ExamBoardTribunalComposition(presidentInstructorId, members);
    }

    public List<Long> allInstructorIds() {
        List<Long> all = new ArrayList<>();
        if (presidentInstructorId != null) {
            all.add(presidentInstructorId);
        }
        all.addAll(memberInstructorIds);
        return List.copyOf(all);
    }

    public List<ExamBoardTribunalPlannedChange> changesTo(ExamBoardTribunalComposition target) {
        List<ExamBoardTribunalPlannedChange> changes = new ArrayList<>();
        if (!Objects.equals(presidentInstructorId, target.presidentInstructorId())) {
            ExamBoardTribunalChangeType type = presidentInstructorId == null
                    ? ExamBoardTribunalChangeType.PRESIDENT_ASSIGNED
                    : ExamBoardTribunalChangeType.PRESIDENT_REPLACED;
            changes.add(new ExamBoardTribunalPlannedChange(type, target.presidentInstructorId(), presidentInstructorId));
        }
        List<Long> currentIds = allInstructorIds();
        List<Long> targetIds = target.allInstructorIds();
        target.memberInstructorIds().stream()
                .filter(instructorId -> !currentIds.contains(instructorId))
                .forEach(instructorId -> changes.add(
                        new ExamBoardTribunalPlannedChange(ExamBoardTribunalChangeType.MEMBER_ADDED, instructorId, null)));
        memberInstructorIds.stream()
                .filter(instructorId -> !targetIds.contains(instructorId))
                .forEach(instructorId -> changes.add(
                        new ExamBoardTribunalPlannedChange(ExamBoardTribunalChangeType.MEMBER_REMOVED, instructorId, null)));
        return List.copyOf(changes);
    }

    private void requireNoRepeatedInstructor() {
        Set<Long> seen = new HashSet<>();
        for (Long instructorId : allInstructorIds()) {
            if (!seen.add(instructorId)) {
                throw new ExamBoardTribunalDuplicateInstructorException(instructorId);
            }
        }
    }
}

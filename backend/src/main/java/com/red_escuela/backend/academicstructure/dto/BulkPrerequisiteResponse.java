package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.domain.prerequisite.PrerequisiteRejectionReason;
import java.util.List;

public record BulkPrerequisiteResponse(
        List<PrerequisiteResponse> created, List<SkippedPrerequisite> skipped, List<RejectedPrerequisite> rejected) {

    public record SkippedPrerequisite(Long prerequisiteProgramSubjectId, String prerequisiteSubjectName) {
    }

    public record RejectedPrerequisite(
            Long prerequisiteProgramSubjectId, String prerequisiteSubjectName, PrerequisiteRejectionReason reason) {
    }
}

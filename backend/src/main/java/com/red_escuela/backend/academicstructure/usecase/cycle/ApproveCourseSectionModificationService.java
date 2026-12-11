package com.red_escuela.backend.academicstructure.usecase.cycle;

import com.red_escuela.backend.academicstructure.service.CourseSectionModificationApprover;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ApproveCourseSectionModificationService implements ApproveCourseSectionModificationUseCase {

    private final CourseSectionModificationApprover approver;

    public ApproveCourseSectionModificationService(CourseSectionModificationApprover approver) {
        this.approver = approver;
    }

    @Override
    public void approveModification(Long sectionId) {
        approver.approveModification(sectionId);
    }
}

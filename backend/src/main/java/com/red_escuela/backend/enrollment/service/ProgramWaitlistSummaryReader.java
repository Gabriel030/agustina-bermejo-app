package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.dto.ProgramWaitlistSummaryResponse;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.repository.SubjectSectionEnrollmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ProgramWaitlistSummaryReader {

    private final SubjectSectionEnrollmentRepository repository;

    public ProgramWaitlistSummaryReader(SubjectSectionEnrollmentRepository repository) {
        this.repository = repository;
    }

    public ProgramWaitlistSummaryResponse read(Long programId) {
        List<Long> sectionIdPerEntry = repository.findWaitingSectionIdsByProgram(programId, EnrollmentStatus.WAITLISTED);
        return new ProgramWaitlistSummaryResponse(sectionIdPerEntry.size(), sectionIdPerEntry.stream().distinct().toList());
    }
}

package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.enrollment.api.EnrollmentOpenExamBoardPort;
import com.red_escuela.backend.evaluation.repository.ExamBoardRegistrationRepository;
import java.util.HashSet;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class EnrollmentOpenExamBoardPortAdapter implements EnrollmentOpenExamBoardPort {

    private final ExamBoardRegistrationRepository examBoardRegistrationRepository;

    public EnrollmentOpenExamBoardPortAdapter(ExamBoardRegistrationRepository examBoardRegistrationRepository) {
        this.examBoardRegistrationRepository = examBoardRegistrationRepository;
    }

    @Override
    public Set<Long> findSubjectIdsWithOpenExamBoard(Long programEnrollmentId) {
        return new HashSet<>(examBoardRegistrationRepository.findSubjectIdsWithOpenBoardOfProgramEnrollment(programEnrollmentId));
    }
}

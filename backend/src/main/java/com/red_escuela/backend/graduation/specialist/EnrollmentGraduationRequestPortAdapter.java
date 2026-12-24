package com.red_escuela.backend.graduation.specialist;

import com.red_escuela.backend.enrollment.api.EnrollmentGraduationRequestPort;
import com.red_escuela.backend.graduation.entity.GraduationRequestStatus;
import com.red_escuela.backend.graduation.repository.GraduationRequestRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class EnrollmentGraduationRequestPortAdapter implements EnrollmentGraduationRequestPort {

    private static final List<GraduationRequestStatus> OPEN_STATUSES =
            List.of(GraduationRequestStatus.REQUESTED, GraduationRequestStatus.ADMIN_VERIFIED);

    private final GraduationRequestRepository graduationRequestRepository;

    public EnrollmentGraduationRequestPortAdapter(GraduationRequestRepository graduationRequestRepository) {
        this.graduationRequestRepository = graduationRequestRepository;
    }

    @Override
    public boolean hasOpenGraduationRequest(Long programEnrollmentId) {
        return !graduationRequestRepository
                .findByProgramEnrollmentIdAndStatusIn(programEnrollmentId, OPEN_STATUSES).isEmpty();
    }
}

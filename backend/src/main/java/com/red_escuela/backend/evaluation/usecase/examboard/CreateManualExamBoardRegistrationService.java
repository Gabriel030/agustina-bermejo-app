package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.CreateManualExamBoardRegistrationRequest;
import com.red_escuela.backend.evaluation.dto.ExamBoardRegistrationResponse;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistration;
import com.red_escuela.backend.evaluation.specialist.ExamBoardManualRegistrar;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class CreateManualExamBoardRegistrationService implements CreateManualExamBoardRegistrationUseCase {

    private final ExamBoardManualRegistrar manualRegistrar;

    public CreateManualExamBoardRegistrationService(ExamBoardManualRegistrar manualRegistrar) {
        this.manualRegistrar = manualRegistrar;
    }

    @Override
    public ExamBoardRegistrationResponse create(CreateManualExamBoardRegistrationCommand command) {
        CreateManualExamBoardRegistrationRequest request = command.request();
        boolean hasProgram = request.programSectionEnrollmentId() != null;
        boolean hasCourse = request.courseSectionEnrollmentId() != null;
        if (hasProgram == hasCourse) {
            throw new IllegalArgumentException(
                    "La inscripción tiene que referenciar exactamente una cursada: programSectionEnrollmentId O courseSectionEnrollmentId");
        }
        ExamBoardRegistration registration = hasProgram
                ? manualRegistrar.registerProgramEnrollment(command.examBoardId(), request.programSectionEnrollmentId(),
                        request.reason(), request.skippedChecksOrEmpty())
                : manualRegistrar.registerCourseEnrollment(command.examBoardId(), request.courseSectionEnrollmentId(),
                        request.reason(), request.skippedChecksOrEmpty());
        return ExamBoardRegistrationResponse.from(registration);
    }
}

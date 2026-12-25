package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.entity.GradePublicationCircuit;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import org.springframework.stereotype.Service;

@Service
public class ExamBoardGradeCircuitResolver {

    private final GradePublicationAuthorityChecker authorityChecker;

    public ExamBoardGradeCircuitResolver(GradePublicationAuthorityChecker authorityChecker) {
        this.authorityChecker = authorityChecker;
    }

    public boolean requiresAuthorization(ExamBoard examBoard) {
        return circuitOf(examBoard) == GradePublicationCircuit.SECRETARIAT_AUTHORIZATION
                && !authorityChecker.currentActorCanAuthorize();
    }

    private GradePublicationCircuit circuitOf(ExamBoard examBoard) {
        if (examBoard.getSubject() != null) {
            return examBoard.getSubject().getGradePublicationCircuit();
        }
        return examBoard.getCourseSubject().getGradePublicationCircuit();
    }
}

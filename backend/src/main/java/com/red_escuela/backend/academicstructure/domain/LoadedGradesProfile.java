package com.red_escuela.backend.academicstructure.domain;

import org.springframework.modulith.NamedInterface;

@NamedInterface("model")
public record LoadedGradesProfile(int highestExamNumber, int highestCourseworkNumber, boolean finalGradeLoaded) {

    public static LoadedGradesProfile none() {
        return new LoadedGradesProfile(0, 0, false);
    }

    public boolean hasLoadedGrades() {
        return highestExamNumber > 0 || highestCourseworkNumber > 0 || finalGradeLoaded;
    }

    public boolean admittedBy(EvaluationSchemeShape shape) {
        boolean examsFit = highestExamNumber <= shape.examCount();
        boolean courseworkFits = highestCourseworkNumber <= shape.courseworkCount();
        boolean finalFits = !finalGradeLoaded || shape.hasFinal();
        return examsFit && courseworkFits && finalFits;
    }
}

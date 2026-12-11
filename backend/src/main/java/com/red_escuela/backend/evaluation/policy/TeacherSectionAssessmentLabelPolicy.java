package com.red_escuela.backend.evaluation.policy;

public final class TeacherSectionAssessmentLabelPolicy {

    private TeacherSectionAssessmentLabelPolicy() {
    }

    public static String examLabel(int number) {
        return number == 1 ? "1er parcial" : number + "º parcial";
    }

    public static String practicalWorkLabel(int number) {
        return "TP " + number;
    }

    public static String finalLabel() {
        return "Final";
    }

    public static String gradeLabel(String gradeType, Integer sequenceNumber) {
        return switch (gradeType) {
            case "EXAM" -> sequenceNumber == null ? "Parcial" : examLabel(sequenceNumber);
            case "TP" -> sequenceNumber == null ? "TP" : practicalWorkLabel(sequenceNumber);
            default -> gradeType;
        };
    }
}

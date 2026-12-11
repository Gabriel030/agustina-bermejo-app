package com.red_escuela.backend.evaluation.policy;

public final class TeachingSectionAssessmentLabelPolicy {

    private TeachingSectionAssessmentLabelPolicy() {
    }

    public static String gradeLabel(String gradeType, Integer sequenceNumber) {
        return switch (gradeType) {
            case "EXAM" -> sequenceNumber == null ? "Parcial" : sequenceNumber == 1 ? "1er parcial" : sequenceNumber + "º parcial";
            case "TP" -> sequenceNumber == null ? "TP" : "TP " + sequenceNumber;
            default -> gradeType;
        };
    }
}

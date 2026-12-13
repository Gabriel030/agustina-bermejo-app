package com.red_escuela.backend.evaluation.dto;

import java.time.LocalDateTime;

public record GradePublicationInboxRow(
        String sectionKind,
        Long sectionId,
        String subjectName,
        String sectionName,
        String code,
        Long termId,
        String termLabel,
        String gradeType,
        Integer sequenceNumber,
        Long gradeCount,
        Long submittedById,
        String submittedByName,
        LocalDateTime submittedAt) {
}

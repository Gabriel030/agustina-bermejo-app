package com.red_escuela.backend.evaluation.repository;

import com.red_escuela.backend.evaluation.entity.GradeItemType;

public record GradeItemSlot(Long sectionId, GradeItemType type, Integer sequenceNumber) {
}

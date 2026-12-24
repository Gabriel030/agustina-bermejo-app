package com.red_escuela.backend.graduation.certificate.intermediatetitle.snapshot;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PartialTranscriptLine(String subjectName, Integer curricularYear, BigDecimal grade, LocalDate approvedOn,
                                    PartialTranscriptCondition condition) {
}

package com.red_escuela.backend.attendance.usecase.cover;

import com.red_escuela.backend.attendance.domain.CoveringSectionKind;
import java.time.LocalDate;

public record GetCoveringAttendanceCommand(CoveringSectionKind kind, Long sectionId, LocalDate classDate) {
}

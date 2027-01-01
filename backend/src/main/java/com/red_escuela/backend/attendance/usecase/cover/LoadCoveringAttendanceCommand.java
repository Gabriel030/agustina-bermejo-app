package com.red_escuela.backend.attendance.usecase.cover;

import com.red_escuela.backend.attendance.domain.CoveringSectionKind;
import com.red_escuela.backend.attendance.dto.CoveringAttendanceRequest;
import java.util.List;

public record LoadCoveringAttendanceCommand(CoveringSectionKind kind, Long sectionId, CoveringAttendanceRequest request) {
}

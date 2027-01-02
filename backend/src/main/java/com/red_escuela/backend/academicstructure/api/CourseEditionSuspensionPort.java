package com.red_escuela.backend.academicstructure.api;

import java.time.YearMonth;

public interface CourseEditionSuspensionPort {

    CourseEditionSuspensionImpact previewSuspension(Long editionId, YearMonth lastDictatedMonth);

    void withdrawEveryStudent(Long editionId, YearMonth lastDictatedMonth, String reason);
}

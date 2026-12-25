package com.red_escuela.backend.evaluation.controller;

import com.red_escuela.backend.evaluation.dto.ChangeGradeRoundingRequest;
import com.red_escuela.backend.evaluation.dto.GradeRoundingOverviewResponse;
import com.red_escuela.backend.evaluation.dto.GradeRoundingSettingResponse;
import com.red_escuela.backend.evaluation.usecase.graderounding.ChangeInstituteGradeRoundingUseCase;
import com.red_escuela.backend.evaluation.usecase.graderounding.ChangeSubjectGradeRoundingUseCase;
import com.red_escuela.backend.evaluation.usecase.graderounding.GetInstituteGradeRoundingUseCase;
import com.red_escuela.backend.evaluation.usecase.graderounding.GetSubjectGradeRoundingUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class GradeRoundingController {

    private final GetInstituteGradeRoundingUseCase getInstituteGradeRounding;
    private final ChangeInstituteGradeRoundingUseCase changeInstituteGradeRounding;
    private final GetSubjectGradeRoundingUseCase getSubjectGradeRounding;
    private final ChangeSubjectGradeRoundingUseCase changeSubjectGradeRounding;

    public GradeRoundingController(GetInstituteGradeRoundingUseCase getInstituteGradeRounding,
                                   ChangeInstituteGradeRoundingUseCase changeInstituteGradeRounding,
                                   GetSubjectGradeRoundingUseCase getSubjectGradeRounding,
                                   ChangeSubjectGradeRoundingUseCase changeSubjectGradeRounding) {
        this.getInstituteGradeRounding = getInstituteGradeRounding;
        this.changeInstituteGradeRounding = changeInstituteGradeRounding;
        this.getSubjectGradeRounding = getSubjectGradeRounding;
        this.changeSubjectGradeRounding = changeSubjectGradeRounding;
    }

    @GetMapping("/grade-rounding/institute")
    @RequiresPermission(code = "evaluation.configure_grade_rounding")
    public GradeRoundingOverviewResponse getInstitute(@RequestParam(required = false) Integer year) {
        return getInstituteGradeRounding.get(year);
    }

    @PutMapping("/grade-rounding/institute/{effectiveFromYear}")
    @RequiresPermission(code = "evaluation.configure_grade_rounding")
    public GradeRoundingSettingResponse changeInstitute(@PathVariable int effectiveFromYear,
                                                        @Valid @RequestBody ChangeGradeRoundingRequest request) {
        return changeInstituteGradeRounding.change(effectiveFromYear, request);
    }

    @GetMapping("/subjects/{subjectId}/grade-rounding")
    @RequiresPermission(code = "evaluation.configure_grade_rounding")
    public GradeRoundingOverviewResponse getSubject(@PathVariable Long subjectId,
                                                    @RequestParam(required = false) Integer year) {
        return getSubjectGradeRounding.get(subjectId, year);
    }

    @PutMapping("/subjects/{subjectId}/grade-rounding/{effectiveFromYear}")
    @RequiresPermission(code = "evaluation.configure_grade_rounding")
    public GradeRoundingSettingResponse changeSubject(@PathVariable Long subjectId, @PathVariable int effectiveFromYear,
                                                      @Valid @RequestBody ChangeGradeRoundingRequest request) {
        return changeSubjectGradeRounding.change(subjectId, effectiveFromYear, request);
    }
}

package com.red_escuela.backend.billing.courseupfront.controller;

import com.red_escuela.backend.billing.courseupfront.dto.AcceptCourseUpfrontTermsRequest;
import com.red_escuela.backend.billing.courseupfront.dto.CourseUpfrontTermsResponse;
import com.red_escuela.backend.billing.courseupfront.usecase.CourseUpfrontTermsUseCase;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.RequiresModule;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiresModule(RequiresModule.BILLING)
@RequestMapping("/me")
public class MeCourseUpfrontTermsController {

    private final CourseUpfrontTermsUseCase courseUpfrontTermsUseCase;
    private final CurrentActorFinder currentActorFinder;

    public MeCourseUpfrontTermsController(CourseUpfrontTermsUseCase courseUpfrontTermsUseCase, CurrentActorFinder currentActorFinder) {
        this.courseUpfrontTermsUseCase = courseUpfrontTermsUseCase;
        this.currentActorFinder = currentActorFinder;
    }

    @GetMapping("/invoices/{id}/course-upfront-terms")
    public CourseUpfrontTermsResponse courseUpfrontTerms(@PathVariable Long id) {
        Long studentId = currentActorFinder.currentStudentId();
        return courseUpfrontTermsUseCase.termsOfOwnInvoice(studentId, id);
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @PostMapping("/invoices/{id}/course-upfront-terms")
    @ApiResponses({
            @ApiResponse(responseCode = "404", description = "La factura no existe o no es del alumno"),
            @ApiResponse(responseCode = "409", description = "COURSE_UPFRONT_TERMS_NOT_ACCEPTED")})
    public CourseUpfrontTermsResponse acceptCourseUpfrontTerms(@PathVariable Long id, @Valid @RequestBody AcceptCourseUpfrontTermsRequest request) {
        Long studentId = currentActorFinder.currentStudentId();
        return courseUpfrontTermsUseCase.acceptTermsOfOwnInvoice(studentId, currentActorFinder.currentPersonId(), id, request);
    }
}

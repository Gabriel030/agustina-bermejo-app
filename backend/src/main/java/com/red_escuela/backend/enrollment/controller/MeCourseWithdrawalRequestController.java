package com.red_escuela.backend.enrollment.controller;

import com.red_escuela.backend.enrollment.dto.CreateCourseWithdrawalRequest;
import com.red_escuela.backend.enrollment.dto.MyCourseWithdrawalRequestResponse;
import com.red_escuela.backend.enrollment.usecase.coursewithdrawalrequest.CancelCourseWithdrawalRequestUseCase;
import com.red_escuela.backend.enrollment.usecase.coursewithdrawalrequest.ListOwnCourseWithdrawalRequestsUseCase;
import com.red_escuela.backend.enrollment.usecase.coursewithdrawalrequest.RequestCourseWithdrawalUseCase;
import com.red_escuela.backend.identity.specialist.CurrentStudentService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/me")
public class MeCourseWithdrawalRequestController {

    private final CurrentStudentService currentStudentService;
    private final ListOwnCourseWithdrawalRequestsUseCase listOwn;
    private final RequestCourseWithdrawalUseCase requestWithdrawal;
    private final CancelCourseWithdrawalRequestUseCase cancelRequest;

    public MeCourseWithdrawalRequestController(CurrentStudentService currentStudentService,
            ListOwnCourseWithdrawalRequestsUseCase listOwn, RequestCourseWithdrawalUseCase requestWithdrawal,
            CancelCourseWithdrawalRequestUseCase cancelRequest) {
        this.currentStudentService = currentStudentService;
        this.listOwn = listOwn;
        this.requestWithdrawal = requestWithdrawal;
        this.cancelRequest = cancelRequest;
    }

    @Operation(operationId = "CourseWithdrawalRequest_listOwn")
    @GetMapping("/course-enrollments/{id}/withdrawal-requests")
    public List<MyCourseWithdrawalRequestResponse> listOwn(@PathVariable Long id) {
        return listOwn.listOwnCourseWithdrawalRequests(currentStudentService.resolveCurrentStudent().getId(), id);
    }

    @Operation(operationId = "CourseWithdrawalRequest_create")
    @PostMapping("/course-enrollments/{id}/withdrawal-requests")
    @ResponseStatus(HttpStatus.CREATED)
    public MyCourseWithdrawalRequestResponse create(@PathVariable Long id, @Valid @RequestBody CreateCourseWithdrawalRequest request) {
        return requestWithdrawal.requestCourseWithdrawal(
                currentStudentService.resolveCurrentStudent().getId(), id, request.reason());
    }

    @Operation(operationId = "CourseWithdrawalRequest_cancel")
    @PostMapping("/course-withdrawal-requests/{id}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@PathVariable Long id) {
        cancelRequest.cancelCourseWithdrawalRequest(currentStudentService.resolveCurrentStudent().getId(), id);
    }
}

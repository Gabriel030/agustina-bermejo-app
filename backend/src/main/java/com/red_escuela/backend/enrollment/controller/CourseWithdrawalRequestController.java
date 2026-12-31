package com.red_escuela.backend.enrollment.controller;

import com.red_escuela.backend.enrollment.dto.CourseWithdrawalRequestResponse;
import com.red_escuela.backend.enrollment.dto.RejectCourseWithdrawalRequest;
import com.red_escuela.backend.enrollment.dto.WithdrawEnrollmentRequest;
import com.red_escuela.backend.enrollment.usecase.coursewithdrawalrequest.ConfirmCourseWithdrawalRequestUseCase;
import com.red_escuela.backend.enrollment.usecase.coursewithdrawalrequest.ListPendingCourseWithdrawalRequestsUseCase;
import com.red_escuela.backend.enrollment.usecase.coursewithdrawalrequest.ListResolvedCourseWithdrawalRequestsUseCase;
import com.red_escuela.backend.enrollment.usecase.coursewithdrawalrequest.RejectCourseWithdrawalRequestUseCase;
import com.red_escuela.backend.shared.pagination.PageResponse;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/course-withdrawal-requests")
public class CourseWithdrawalRequestController {

    private final ListPendingCourseWithdrawalRequestsUseCase listPending;
    private final ListResolvedCourseWithdrawalRequestsUseCase listResolved;
    private final ConfirmCourseWithdrawalRequestUseCase confirmRequest;
    private final RejectCourseWithdrawalRequestUseCase rejectRequest;

    public CourseWithdrawalRequestController(ListPendingCourseWithdrawalRequestsUseCase listPending,
            ListResolvedCourseWithdrawalRequestsUseCase listResolved,
            ConfirmCourseWithdrawalRequestUseCase confirmRequest, RejectCourseWithdrawalRequestUseCase rejectRequest) {
        this.listPending = listPending;
        this.listResolved = listResolved;
        this.confirmRequest = confirmRequest;
        this.rejectRequest = rejectRequest;
    }

    @Operation(operationId = "CourseWithdrawalRequest_listPending")
    @GetMapping
    @RequiresPermission(code = "enrollment.read_course_enrollments")
    public List<CourseWithdrawalRequestResponse> listPending(@RequestParam(required = false) Long courseId) {
        return listPending.listPendingCourseWithdrawalRequests(courseId);
    }

    @Operation(operationId = "CourseWithdrawalRequest_listResolved")
    @GetMapping("/history")
    @RequiresPermission(code = "enrollment.read_course_enrollments")
    public PageResponse<CourseWithdrawalRequestResponse> listResolved(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return listResolved.listResolvedCourseWithdrawalRequests(page, size);
    }

    @Operation(operationId = "CourseWithdrawalRequest_confirm")
    @PostMapping("/{id}/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(code = "enrollment.withdraw_enrollment")
    public void confirm(@PathVariable Long id, @Valid @RequestBody WithdrawEnrollmentRequest request) {
        confirmRequest.confirmCourseWithdrawalRequest(id, request);
    }

    @Operation(operationId = "CourseWithdrawalRequest_reject")
    @PostMapping("/{id}/reject")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(code = "enrollment.withdraw_enrollment")
    public void reject(@PathVariable Long id, @Valid @RequestBody RejectCourseWithdrawalRequest request) {
        rejectRequest.rejectCourseWithdrawalRequest(id, request.reason());
    }
}

package com.red_escuela.backend.billing.payment.controller;

import com.red_escuela.backend.shared.permission.RequiresPermission;
import com.red_escuela.backend.billing.payment.domain.RefundRequestResult;
import com.red_escuela.backend.billing.payment.dto.CompleteRefundRequest;
import com.red_escuela.backend.billing.payment.dto.FailRefundRequest;
import com.red_escuela.backend.billing.payment.dto.RefundRequestGroupResponse;
import com.red_escuela.backend.billing.payment.dto.RefundRequestResponse;
import com.red_escuela.backend.billing.payment.dto.RefundResponse;
import com.red_escuela.backend.billing.payment.dto.RequestRefundRequest;
import com.red_escuela.backend.billing.payment.service.RefundResponseAssembler;
import com.red_escuela.backend.billing.payment.usecase.CompleteRefundUseCase;
import com.red_escuela.backend.billing.payment.usecase.FailRefundUseCase;
import com.red_escuela.backend.billing.payment.usecase.ListStudentRefundsUseCase;
import com.red_escuela.backend.billing.payment.usecase.RequestRefundUseCase;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.RequiresModule;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiresModule(RequiresModule.BILLING)
public class RefundController {
    private final RequestRefundUseCase requestRefundUseCase;
    private final CompleteRefundUseCase completeRefundUseCase;
    private final FailRefundUseCase failRefundUseCase;
    private final ListStudentRefundsUseCase listStudentRefundsUseCase;
    private final CurrentActorFinder currentActorFinder;
    private final RefundResponseAssembler refundResponses;

    public RefundController(RequestRefundUseCase requestRefundUseCase, CompleteRefundUseCase completeRefundUseCase, FailRefundUseCase failRefundUseCase,
                            ListStudentRefundsUseCase listStudentRefundsUseCase, CurrentActorFinder currentActorFinder,
                            RefundResponseAssembler refundResponses) {
        this.requestRefundUseCase = requestRefundUseCase;
        this.completeRefundUseCase = completeRefundUseCase;
        this.failRefundUseCase = failRefundUseCase;
        this.listStudentRefundsUseCase = listStudentRefundsUseCase;
        this.currentActorFinder = currentActorFinder;
        this.refundResponses = refundResponses;
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @PostMapping("/me/refund-requests")
    @PreAuthorize("hasRole('ALUMNO')")
    @ApiResponses({
            @ApiResponse(responseCode = "202", description = "Pedido abierto en Aprobaciones; devuelve authorizationRequestId y las partes del reparto"),
            @ApiResponse(responseCode = "400", description = "REFUND_AMOUNT_INVALID, REFUND_DESTINATION_INVALID, REFUND_DESTINATION_REQUIRED, IDEMPOTENCY_KEY_INVALID"),
            @ApiResponse(responseCode = "409", description = "INSUFFICIENT_ACCOUNT_CREDIT, REFUND_BLOCKED_BY_OVERDUE_DEBT (D-264), REFUND_EXCEEDS_AVAILABLE_AMOUNT o IDEMPOTENCY_KEY_CONFLICT (misma clave con otro pedido)")})
    public ResponseEntity<RefundRequestResponse> requestOwnRefund(@RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
                                                              @Valid @RequestBody RequestRefundRequest request) {
        Long studentId = currentActorFinder.currentStudentId();
        return respondTo(requestRefundUseCase.requestOwnRefund(studentId, request, idempotencyKey));
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @PostMapping("/students/{studentId}/refund-requests")
    @RequiresPermission(code = "billing.request_refund")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Pedido cargado por el director: partes aprobadas directo (D-216)"),
            @ApiResponse(responseCode = "202", description = "Pedido del administrativo abierto en Aprobaciones"),
            @ApiResponse(responseCode = "400", description = "REFUND_AMOUNT_INVALID, REFUND_DESTINATION_INVALID, REFUND_DESTINATION_REQUIRED, IDEMPOTENCY_KEY_INVALID"),
            @ApiResponse(responseCode = "409", description = "INSUFFICIENT_ACCOUNT_CREDIT, REFUND_BLOCKED_BY_OVERDUE_DEBT (D-264), REFUND_EXCEEDS_AVAILABLE_AMOUNT o IDEMPOTENCY_KEY_CONFLICT (misma clave con otro pedido)")})
    public ResponseEntity<RefundRequestResponse> requestRefundOnBehalfOfStudent(@PathVariable Long studentId,
                                                                          @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
                                                                          @Valid @RequestBody RequestRefundRequest request) {
        return respondTo(requestRefundUseCase.requestRefundOnBehalfOfStudent(studentId, request, idempotencyKey));
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @PostMapping("/refunds/{refundId}/completion")
    @RequiresPermission(code = "billing.complete_refund")
    @ApiResponses({
            @ApiResponse(responseCode = "400", description = "REFUND_COMPLETION_INVALID"),
            @ApiResponse(responseCode = "404", description = "REFUND_NOT_FOUND"),
            @ApiResponse(responseCode = "409", description = "ILLEGAL_REFUND_STATUS_TRANSITION (la devolución no está aprobada), REFUND_METHOD_MISMATCH o INSUFFICIENT_ACCOUNT_CREDIT")})
    public RefundResponse completeRefund(@PathVariable Long refundId, @Valid @RequestBody CompleteRefundRequest request) {
        return refundResponses.toResponse(completeRefundUseCase.completeRefund(refundId, request));
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @PostMapping("/refunds/{refundId}/failure")
    @RequiresPermission(code = "billing.fail_refund")
    @ApiResponses({
            @ApiResponse(responseCode = "400", description = "REFUND_FAILURE_REASON_INVALID"),
            @ApiResponse(responseCode = "404", description = "REFUND_NOT_FOUND"),
            @ApiResponse(responseCode = "409", description = "ILLEGAL_REFUND_STATUS_TRANSITION (la devolución no está aprobada)")})
    public RefundResponse failRefund(@PathVariable Long refundId, @Valid @RequestBody FailRefundRequest request) {
        return refundResponses.toResponse(failRefundUseCase.failRefund(refundId, request));
    }

    @GetMapping("/students/{studentId}/refunds")
    @RequiresPermission(code = "billing.read_student_billing")
    @ApiResponses({@ApiResponse(responseCode = "404", description = "STUDENT_NOT_FOUND: el alumno no existe")})
    public List<RefundResponse> listRefundsOfStudent(@PathVariable Long studentId) {
        return refundResponses.toResponses(listStudentRefundsUseCase.listRefundsOfStudent(studentId));
    }

    @GetMapping("/me/refunds")
    @PreAuthorize("hasRole('ALUMNO')")
    public List<RefundResponse> listOwnRefunds() {
        return refundResponses.toResponses(listStudentRefundsUseCase.listRefundsOfCurrentStudent(currentActorFinder.currentStudentId()));
    }

    @GetMapping("/students/{studentId}/refund-requests")
    @RequiresPermission(code = "billing.read_student_billing")
    @ApiResponses({@ApiResponse(responseCode = "404", description = "STUDENT_NOT_FOUND: el alumno no existe")})
    public List<RefundRequestGroupResponse> listRefundRequestsOfStudent(@PathVariable Long studentId) {
        return refundResponses.toGroupResponses(listStudentRefundsUseCase.listRefundRequestsOfStudent(studentId));
    }

    @GetMapping("/me/refund-requests")
    @PreAuthorize("hasRole('ALUMNO')")
    public List<RefundRequestGroupResponse> listOwnRefundRequests() {
        return refundResponses.toGroupResponses(listStudentRefundsUseCase.listRefundRequestsOfCurrentStudent(currentActorFinder.currentStudentId()));
    }

    private ResponseEntity<RefundRequestResponse> respondTo(RefundRequestResult result) {
        HttpStatus status = result.isAwaitingAuthorization() ? HttpStatus.ACCEPTED : HttpStatus.CREATED;
        return ResponseEntity.status(status).body(refundResponses.toRequestResponse(result));
    }
}

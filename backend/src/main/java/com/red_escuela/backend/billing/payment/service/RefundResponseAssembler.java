package com.red_escuela.backend.billing.payment.service;

import com.red_escuela.backend.billing.payment.domain.Payment;
import com.red_escuela.backend.billing.payment.domain.PaymentMethodType;
import com.red_escuela.backend.billing.payment.domain.Refund;
import com.red_escuela.backend.billing.payment.domain.RefundRequestGroup;
import com.red_escuela.backend.billing.payment.domain.RefundRequestResult;
import com.red_escuela.backend.billing.payment.domain.RefundStatus;
import com.red_escuela.backend.billing.payment.dto.RefundRequestGroupResponse;
import com.red_escuela.backend.billing.payment.dto.RefundRequestResponse;
import com.red_escuela.backend.billing.payment.dto.RefundResponse;
import com.red_escuela.backend.billing.payment.gateway.PaymentGatewayRegistry;
import com.red_escuela.backend.billing.payment.repository.PaymentRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class RefundResponseAssembler {
    private final PaymentRepository payments;
    private final PaymentGatewayRegistry gatewayRegistry;

    public RefundResponseAssembler(PaymentRepository payments, PaymentGatewayRegistry gatewayRegistry) {
        this.payments = payments;
        this.gatewayRegistry = gatewayRegistry;
    }

    public RefundResponse toResponse(Refund refund) {
        return toResponses(List.of(refund)).getFirst();
    }

    public List<RefundResponse> toResponses(List<Refund> refunds) {
        Set<Long> paymentIdsWithoutGateway = paymentIdsWithUnavailableGateway(refunds);
        return refunds.stream()
                .map(refund -> RefundResponse.from(refund, paymentIdsWithoutGateway.contains(refund.getPaymentId())
                        ? PaymentMethodType.BANK_TRANSFER : refund.getMethodType()))
                .toList();
    }

    public RefundRequestResponse toRequestResponse(RefundRequestResult result) {
        return new RefundRequestResponse(result.authorizationRequestId(), toResponses(result.parts()));
    }

    public List<RefundRequestGroupResponse> toGroupResponses(List<RefundRequestGroup> groups) {
        return groups.stream().map(group -> RefundRequestGroupResponse.from(group, toResponses(group.parts()))).toList();
    }

    private Set<Long> paymentIdsWithUnavailableGateway(List<Refund> refunds) {
        Set<Long> pendingPaymentIds = refunds.stream()
                .filter(refund -> RefundStatus.PENDING.contains(refund.getStatus()))
                .map(Refund::getPaymentId)
                .collect(Collectors.toSet());
        return payments.findByIdIn(pendingPaymentIds).stream()
                .filter(payment -> gatewayRegistry.isOnlineButUnavailable(payment.getGateway()))
                .map(Payment::getId)
                .collect(Collectors.toSet());
    }
}

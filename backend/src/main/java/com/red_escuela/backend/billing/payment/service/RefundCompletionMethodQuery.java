package com.red_escuela.backend.billing.payment.service;

import com.red_escuela.backend.billing.payment.domain.Payment;
import com.red_escuela.backend.billing.payment.domain.PaymentMethodType;
import com.red_escuela.backend.billing.payment.domain.Refund;
import com.red_escuela.backend.billing.payment.domain.RefundStatus;
import com.red_escuela.backend.billing.payment.gateway.PaymentGatewayRegistry;
import com.red_escuela.backend.billing.payment.repository.PaymentRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class RefundCompletionMethodQuery {
    private final PaymentRepository payments;
    private final PaymentGatewayRegistry gatewayRegistry;

    public RefundCompletionMethodQuery(PaymentRepository payments, PaymentGatewayRegistry gatewayRegistry) {
        this.payments = payments;
        this.gatewayRegistry = gatewayRegistry;
    }

    public Map<Long, PaymentMethodType> completionMethodsByRefundId(List<Refund> refunds) {
        Set<Long> paymentIdsWithoutGateway = paymentIdsWithUnavailableGateway(refunds);
        return refunds.stream().collect(Collectors.toMap(Refund::getId, refund -> paymentIdsWithoutGateway.contains(refund.getPaymentId())
                ? PaymentMethodType.BANK_TRANSFER : refund.getMethodType()));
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

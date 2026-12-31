package com.red_escuela.backend.billing.payment.usecase;

import com.red_escuela.backend.billing.payment.domain.PaymentMethodType;
import com.red_escuela.backend.billing.payment.domain.Refund;
import com.red_escuela.backend.billing.payment.service.RefundCompletionMethodQuery;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;
import java.util.Map;

@UseCase
public class ResolveRefundCompletionMethodService implements ResolveRefundCompletionMethodUseCase {
    private final RefundCompletionMethodQuery query;

    public ResolveRefundCompletionMethodService(RefundCompletionMethodQuery query) {
        this.query = query;
    }

    @Override
    public Map<Long, PaymentMethodType> completionMethodsByRefundId(List<Refund> refunds) {
        return query.completionMethodsByRefundId(refunds);
    }
}

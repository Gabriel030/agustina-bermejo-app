package com.red_escuela.backend.billing.payment.usecase;

import com.red_escuela.backend.billing.payment.domain.PaymentMethodType;
import com.red_escuela.backend.billing.payment.domain.Refund;

import java.util.List;
import java.util.Map;

public interface ResolveRefundCompletionMethodUseCase {
    Map<Long, PaymentMethodType> completionMethodsByRefundId(List<Refund> refunds);
}

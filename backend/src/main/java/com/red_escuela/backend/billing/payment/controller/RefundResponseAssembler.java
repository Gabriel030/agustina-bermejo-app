package com.red_escuela.backend.billing.payment.controller;

import com.red_escuela.backend.billing.payment.domain.PaymentMethodType;
import com.red_escuela.backend.billing.payment.domain.Refund;
import com.red_escuela.backend.billing.payment.domain.RefundRequestGroup;
import com.red_escuela.backend.billing.payment.domain.RefundRequestResult;
import com.red_escuela.backend.billing.payment.dto.RefundRequestGroupResponse;
import com.red_escuela.backend.billing.payment.dto.RefundRequestResponse;
import com.red_escuela.backend.billing.payment.dto.RefundResponse;
import com.red_escuela.backend.billing.payment.usecase.ResolveRefundCompletionMethodUseCase;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class RefundResponseAssembler {
    private final ResolveRefundCompletionMethodUseCase completionMethods;

    public RefundResponseAssembler(ResolveRefundCompletionMethodUseCase completionMethods) {
        this.completionMethods = completionMethods;
    }

    public RefundResponse toResponse(Refund refund) {
        return toResponses(List.of(refund)).getFirst();
    }

    public List<RefundResponse> toResponses(List<Refund> refunds) {
        Map<Long, PaymentMethodType> methodsByRefundId = completionMethods.completionMethodsByRefundId(refunds);
        return refunds.stream().map(refund -> RefundResponse.from(refund, methodsByRefundId.get(refund.getId()))).toList();
    }

    public RefundRequestResponse toRequestResponse(RefundRequestResult result) {
        return new RefundRequestResponse(result.authorizationRequestId(), toResponses(result.parts()));
    }

    public List<RefundRequestGroupResponse> toGroupResponses(List<RefundRequestGroup> groups) {
        return groups.stream().map(group -> RefundRequestGroupResponse.from(group, toResponses(group.parts()))).toList();
    }
}

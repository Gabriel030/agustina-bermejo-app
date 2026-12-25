package com.red_escuela.backend.billing.payment.usecase;

import com.red_escuela.backend.billing.payment.dto.PaymentGatewayConfigChangeResponse;
import com.red_escuela.backend.shared.pagination.PageResponse;

public interface ListPaymentGatewayConfigChangesUseCase {

    PageResponse<PaymentGatewayConfigChangeResponse> listPaymentGatewayConfigChanges(int page, int size);
}

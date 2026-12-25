package com.red_escuela.backend.billing.payment.usecase;

import com.red_escuela.backend.billing.payment.dto.PaymentGatewayConfigChangeResponse;
import com.red_escuela.backend.billing.payment.service.PaymentGatewayConfigChangeReader;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.pagination.PageResponse;

@UseCase
public class ListPaymentGatewayConfigChangesService implements ListPaymentGatewayConfigChangesUseCase {

    private final PaymentGatewayConfigChangeReader changeReader;

    public ListPaymentGatewayConfigChangesService(PaymentGatewayConfigChangeReader changeReader) {
        this.changeReader = changeReader;
    }

    @Override
    public PageResponse<PaymentGatewayConfigChangeResponse> listPaymentGatewayConfigChanges(int page, int size) {
        return changeReader.list(page, size);
    }
}

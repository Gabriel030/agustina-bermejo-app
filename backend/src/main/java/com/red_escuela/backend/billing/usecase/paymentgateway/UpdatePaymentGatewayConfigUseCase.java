package com.red_escuela.backend.billing.usecase.paymentgateway;

import com.red_escuela.backend.billing.dto.PaymentGatewayConfigResponse;
import com.red_escuela.backend.billing.dto.UpdatePaymentGatewayConfigRequest;

public interface UpdatePaymentGatewayConfigUseCase {

    PaymentGatewayConfigResponse update(UpdatePaymentGatewayConfigRequest request, Long actorPersonId);
}

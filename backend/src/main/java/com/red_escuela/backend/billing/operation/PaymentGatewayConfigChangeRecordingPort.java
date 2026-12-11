package com.red_escuela.backend.billing.operation;

import com.red_escuela.backend.billing.entity.PaymentGatewayConfig;

import java.time.LocalDateTime;

public interface PaymentGatewayConfigChangeRecordingPort {

    PaymentGatewayConfigSnapshot captureSnapshot(PaymentGatewayConfig config);

    void recordChangeIfDifferent(PaymentGatewayConfigSnapshot before, PaymentGatewayConfigSnapshot after,
                                 Long actorPersonId, LocalDateTime changedAt);
}

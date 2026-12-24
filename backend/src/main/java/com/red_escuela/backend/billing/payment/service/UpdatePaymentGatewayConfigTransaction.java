package com.red_escuela.backend.billing.payment.service;

import com.red_escuela.backend.billing.dto.PaymentGatewayConfigResponse;
import com.red_escuela.backend.billing.dto.UpdatePaymentGatewayConfigRequest;
import com.red_escuela.backend.billing.entity.PaymentGatewayConfig;
import com.red_escuela.backend.billing.operation.PaymentGatewayConfigChangeRecordingPort;
import com.red_escuela.backend.billing.operation.PaymentGatewayConfigSnapshot;
import com.red_escuela.backend.billing.payment.domain.BankAlias;
import com.red_escuela.backend.billing.payment.domain.BankCbu;
import com.red_escuela.backend.billing.repository.PaymentGatewayConfigRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class UpdatePaymentGatewayConfigTransaction {

    private final PaymentGatewayConfigRepository configRepository;
    private final PaymentGatewayConfigChangeRecordingPort changeRecordingPort;
    private final Clock clock;

    public UpdatePaymentGatewayConfigTransaction(
            PaymentGatewayConfigRepository configRepository,
            PaymentGatewayConfigChangeRecordingPort changeRecordingPort,
            Clock clock) {
        this.configRepository = configRepository;
        this.changeRecordingPort = changeRecordingPort;
        this.clock = clock;
    }

    @Transactional
    public PaymentGatewayConfigResponse update(UpdatePaymentGatewayConfigRequest request, Long actorPersonId) {
        PaymentGatewayConfig config = configRepository.findFirstByOrderByIdAsc()
                .orElseGet(PaymentGatewayConfig::new);
        PaymentGatewayConfigSnapshot before = changeRecordingPort.captureSnapshot(config);

        if (request.bankAlias() != null) {
            config.setBankAlias(BankAlias.of(request.bankAlias()).value());
        }
        if (request.bankCbu() != null) {
            config.setBankCbu(BankCbu.of(request.bankCbu()).value());
        }
        if (request.accountHolder() != null) {
            config.setAccountHolder(request.accountHolder());
        }
        if (request.mpEnabled() != null) {
            config.setMpEnabled(request.mpEnabled());
        }
        LocalDateTime now = LocalDateTime.now(clock);
        config.setUpdatedAt(now);
        config.setUpdatedByPersonId(actorPersonId);

        PaymentGatewayConfig saved = configRepository.save(config);
        changeRecordingPort.recordChangeIfDifferent(before, changeRecordingPort.captureSnapshot(saved), actorPersonId, now);
        String qrImageUrl = saved.getQrImagePath() != null ? "/payment-config/qr-image" : null;
        return PaymentGatewayConfigResponse.from(saved, qrImageUrl);
    }
}

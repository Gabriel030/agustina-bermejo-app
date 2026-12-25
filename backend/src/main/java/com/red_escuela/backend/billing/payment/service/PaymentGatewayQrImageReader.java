package com.red_escuela.backend.billing.payment.service;

import com.red_escuela.backend.billing.entity.PaymentGatewayConfig;
import com.red_escuela.backend.billing.repository.PaymentGatewayConfigRepository;
import com.red_escuela.backend.shared.storage.FileStorageService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class PaymentGatewayQrImageReader {

    private static final byte[] NO_IMAGE = new byte[0];

    private final PaymentGatewayConfigRepository configRepository;
    private final FileStorageService fileStorageService;

    public PaymentGatewayQrImageReader(PaymentGatewayConfigRepository configRepository,
                                       FileStorageService fileStorageService) {
        this.configRepository = configRepository;
        this.fileStorageService = fileStorageService;
    }

    @Transactional(readOnly = true)
    public byte[] read() {
        Optional<String> qrImagePath = configRepository.findFirstByOrderByIdAsc()
                .map(PaymentGatewayConfig::getQrImagePath);
        return qrImagePath.map(fileStorageService::readBytes).orElse(NO_IMAGE);
    }
}

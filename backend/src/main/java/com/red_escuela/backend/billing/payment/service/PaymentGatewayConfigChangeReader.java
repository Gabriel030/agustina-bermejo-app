package com.red_escuela.backend.billing.payment.service;

import com.red_escuela.backend.billing.payment.dto.PaymentGatewayConfigChangeResponse;
import com.red_escuela.backend.billing.payment.repository.PaymentGatewayConfigChangeRepository;
import com.red_escuela.backend.shared.pagination.PageResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PaymentGatewayConfigChangeReader {

    private final PaymentGatewayConfigChangeRepository changeRepository;

    public PaymentGatewayConfigChangeReader(PaymentGatewayConfigChangeRepository changeRepository) {
        this.changeRepository = changeRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<PaymentGatewayConfigChangeResponse> list(int page, int size) {
        List<PaymentGatewayConfigChangeResponse> changes = changeRepository.findAllByOrderByChangedAtDescIdDesc()
                .stream()
                .map(PaymentGatewayConfigChangeResponse::from)
                .toList();
        return PageResponse.of(changes, page, size);
    }
}

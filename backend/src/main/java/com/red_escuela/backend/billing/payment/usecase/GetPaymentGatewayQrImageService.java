package com.red_escuela.backend.billing.payment.usecase;

import com.red_escuela.backend.billing.payment.service.PaymentGatewayQrImageReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetPaymentGatewayQrImageService implements GetPaymentGatewayQrImageUseCase {

    private final PaymentGatewayQrImageReader qrImageReader;

    public GetPaymentGatewayQrImageService(PaymentGatewayQrImageReader qrImageReader) {
        this.qrImageReader = qrImageReader;
    }

    @Override
    public byte[] getPaymentGatewayQrImage() {
        return qrImageReader.read();
    }
}

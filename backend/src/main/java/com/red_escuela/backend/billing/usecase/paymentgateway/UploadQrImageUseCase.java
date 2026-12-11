package com.red_escuela.backend.billing.usecase.paymentgateway;

import com.red_escuela.backend.billing.dto.PaymentGatewayConfigResponse;
import org.springframework.web.multipart.MultipartFile;

public interface UploadQrImageUseCase {

    PaymentGatewayConfigResponse upload(MultipartFile file, Long actorPersonId);
}

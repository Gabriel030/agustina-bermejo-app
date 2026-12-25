package com.red_escuela.backend.billing.controller;

import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;

import com.red_escuela.backend.billing.payment.dto.PaymentGatewayConfigChangeResponse;
import com.red_escuela.backend.billing.dto.PaymentGatewayConfigResponse;
import com.red_escuela.backend.billing.dto.UpdatePaymentGatewayConfigRequest;
import com.red_escuela.backend.billing.usecase.paymentgateway.GetPaymentGatewayConfigUseCase;
import com.red_escuela.backend.billing.payment.usecase.GetPaymentGatewayQrImageUseCase;
import com.red_escuela.backend.billing.payment.usecase.ListPaymentGatewayConfigChangesUseCase;
import com.red_escuela.backend.billing.usecase.paymentgateway.UpdatePaymentGatewayConfigUseCase;
import com.red_escuela.backend.billing.usecase.paymentgateway.UploadQrImageUseCase;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.shared.pagination.PageResponse;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiresModule(RequiresModule.BILLING)
@RequestMapping("/payment-config")
public class PaymentGatewayConfigController {

    private final GetPaymentGatewayConfigUseCase getConfigUseCase;
    private final UpdatePaymentGatewayConfigUseCase updateConfigUseCase;
    private final UploadQrImageUseCase uploadQrImageUseCase;
    private final ListPaymentGatewayConfigChangesUseCase listChangesUseCase;
    private final GetPaymentGatewayQrImageUseCase getQrImageUseCase;
    private final CurrentActorFinder currentActorFinder;

    public PaymentGatewayConfigController(
            GetPaymentGatewayConfigUseCase getConfigUseCase,
            UpdatePaymentGatewayConfigUseCase updateConfigUseCase,
            UploadQrImageUseCase uploadQrImageUseCase,
            ListPaymentGatewayConfigChangesUseCase listChangesUseCase,
            GetPaymentGatewayQrImageUseCase getQrImageUseCase,
            CurrentActorFinder currentActorFinder) {
        this.getConfigUseCase = getConfigUseCase;
        this.updateConfigUseCase = updateConfigUseCase;
        this.uploadQrImageUseCase = uploadQrImageUseCase;
        this.listChangesUseCase = listChangesUseCase;
        this.getQrImageUseCase = getQrImageUseCase;
        this.currentActorFinder = currentActorFinder;
    }

    @GetMapping
    public PaymentGatewayConfigResponse getConfig() {
        return getConfigUseCase.get();
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @PutMapping
    @RequiresPermission(code = "billing.manage_payment_gateway")
    public PaymentGatewayConfigResponse updateConfig(@Valid @RequestBody UpdatePaymentGatewayConfigRequest request) {
        return updateConfigUseCase.update(request, currentActorFinder.currentPersonId());
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @PostMapping("/qr")
    @RequiresPermission(code = "billing.manage_payment_gateway")
    public PaymentGatewayConfigResponse uploadQr(@RequestPart MultipartFile qr) {
        return uploadQrImageUseCase.upload(qr, currentActorFinder.currentPersonId());
    }

    @GetMapping("/changes")
    @RequiresPermission(code = "billing.manage_payment_gateway")
    public PageResponse<PaymentGatewayConfigChangeResponse> listChanges(@RequestParam(defaultValue = "0") int page,
                                                                        @RequestParam(defaultValue = "20") int size) {
        return listChangesUseCase.listPaymentGatewayConfigChanges(page, size);
    }

    @GetMapping(value = "/qr-image", produces = { MediaType.IMAGE_PNG_VALUE, MediaType.IMAGE_JPEG_VALUE })
    public byte[] getQrImage() {
        return getQrImageUseCase.getPaymentGatewayQrImage();
    }
}

package com.red_escuela.backend.crm.collection.usecase;

import com.red_escuela.backend.crm.collection.dto.PaymentPromiseResponse;
import com.red_escuela.backend.shared.pagination.PageResponse;

public interface ListPaymentPromisesUseCase {

    PageResponse<PaymentPromiseResponse> listPaymentPromises(Long studentId, int page, int size);
}

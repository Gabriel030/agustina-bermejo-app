package com.red_escuela.backend.crm.collection.usecase;

import com.red_escuela.backend.crm.collection.dto.PaymentPromiseResponse;
import com.red_escuela.backend.crm.collection.specialist.CollectionCaseReader;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.pagination.PageResponse;

@UseCase
public class ListPaymentPromisesService implements ListPaymentPromisesUseCase {

    private final CollectionCaseReader reader;

    public ListPaymentPromisesService(CollectionCaseReader reader) {
        this.reader = reader;
    }

    @Override
    public PageResponse<PaymentPromiseResponse> listPaymentPromises(Long studentId, int page, int size) {
        return reader.promises(studentId, page, size);
    }
}

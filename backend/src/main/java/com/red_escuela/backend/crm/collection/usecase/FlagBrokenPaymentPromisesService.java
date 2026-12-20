package com.red_escuela.backend.crm.collection.usecase;

import com.red_escuela.backend.crm.collection.specialist.BrokenPaymentPromiseFlagger;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class FlagBrokenPaymentPromisesService implements FlagBrokenPaymentPromisesUseCase {

    private final BrokenPaymentPromiseFlagger flagger;

    public FlagBrokenPaymentPromisesService(BrokenPaymentPromiseFlagger flagger) {
        this.flagger = flagger;
    }

    @Override
    public int flagBrokenPaymentPromises() {
        int flagged = 0;
        for (Long promiseId : flagger.unsettledDueIds()) {
            if (flagger.settle(promiseId)) {
                flagged++;
            }
        }
        return flagged;
    }
}

package com.red_escuela.backend.crm.collection.domain;

public enum CollectionPromiseState {
    NONE,
    PENDING,
    BROKEN,
    FULFILLED;

    public static CollectionPromiseState of(PaymentPromiseStatus status) {
        return status == null ? NONE : valueOf(status.name());
    }
}

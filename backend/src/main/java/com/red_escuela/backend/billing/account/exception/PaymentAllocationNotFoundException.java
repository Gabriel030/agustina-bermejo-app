package com.red_escuela.backend.billing.account.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;
import com.red_escuela.backend.shared.exception.ReportsErrorCode;

public class PaymentAllocationNotFoundException extends NotFoundException implements ReportsErrorCode {

    public PaymentAllocationNotFoundException() {
        super("The payment allocation does not exist");
    }
}

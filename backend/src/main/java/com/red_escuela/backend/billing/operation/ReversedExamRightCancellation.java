package com.red_escuela.backend.billing.operation;

import java.util.Collection;

public interface ReversedExamRightCancellation {

    void cancelReleasedExamRightsReopenedByTheReversal(Collection<Long> reopenedInvoiceIds);
}

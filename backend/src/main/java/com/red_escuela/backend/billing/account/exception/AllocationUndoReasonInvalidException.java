package com.red_escuela.backend.billing.account.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;
import com.red_escuela.backend.shared.exception.ReportsErrorCode;

public class AllocationUndoReasonInvalidException extends BadRequestException implements ReportsErrorCode {

    public AllocationUndoReasonInvalidException() {
        super("The reason to undo an allocation is required and cannot exceed 500 characters");
    }
}

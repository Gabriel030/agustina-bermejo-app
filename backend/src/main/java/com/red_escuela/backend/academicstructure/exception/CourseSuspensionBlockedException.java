package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class CourseSuspensionBlockedException extends ConflictException {

    public CourseSuspensionBlockedException(int blockedInvoices) {
        super("Hay " + blockedInvoices + " cuota(s) por dictar con un comprobante en revisión, un pedido pendiente o un pago parcial. "
                + "Resolvelas en Cobranzas o en Autorizaciones y volvé a suspender");
    }
}

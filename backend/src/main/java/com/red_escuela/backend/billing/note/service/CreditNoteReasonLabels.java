package com.red_escuela.backend.billing.note.service;

import com.red_escuela.backend.billing.note.domain.CreditNoteReason;

final class CreditNoteReasonLabels {

    private CreditNoteReasonLabels() {
    }

    static String of(CreditNoteReason reason) {
        return switch (reason) {
            case BILLING_ERROR -> "Error de facturación";
            case CANCELLATION -> "Cancelación";
            case LATE_FEE_ANNULMENT -> "Anulación de recargo";
            case WITHDRAWAL -> "Baja";
            case LATE_FEE_CORRECTION -> "Corrección de recargo";
            case ADVANCE_ENROLLMENT_FEE_EXPIRED -> "Matrícula anticipada vencida";
            case WAITLIST_EXPIRED -> "Lista de espera vencida";
            case EARLY_PAYMENT_DISCOUNT -> "Descuento por pronto pago";
            case EXAM_BOARD_CANCELLED -> "Mesa de examen cancelada";
            case COURSE_SUSPENDED -> "Curso suspendido";
            case COURSE_SEAT_RELEASED -> "Reserva de curso vencida";
        };
    }
}

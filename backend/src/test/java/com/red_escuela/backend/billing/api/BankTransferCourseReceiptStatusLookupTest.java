package com.red_escuela.backend.billing.api;

import com.red_escuela.backend.billing.entity.BankTransferReceipt;
import com.red_escuela.backend.billing.entity.BankTransferReceiptStatus;
import com.red_escuela.backend.billing.repository.BankTransferReceiptRepository;
import com.red_escuela.backend.enrollment.api.CourseReceiptStatusView;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class BankTransferCourseReceiptStatusLookupTest {

    private final BankTransferReceiptRepository receiptRepository = mock(BankTransferReceiptRepository.class);
    private final BankTransferCourseReceiptStatusLookup lookup = new BankTransferCourseReceiptStatusLookup(receiptRepository);

    private BankTransferReceipt receipt(Long id, BankTransferReceiptStatus status, String rejectionReason) {
        BankTransferReceipt receipt = new BankTransferReceipt();
        receipt.setId(id);
        receipt.setStatus(status);
        receipt.setRejectionReason(rejectionReason);
        return receipt;
    }

    @Test
    void mapsEachReceiptToItsStatusAndRejectionReason() {
        when(receiptRepository.findAllById(List.of(1L, 2L, 3L))).thenReturn(List.of(
                receipt(1L, BankTransferReceiptStatus.REJECTED, "Monto incorrecto"),
                receipt(2L, BankTransferReceiptStatus.PENDING_REVIEW, null),
                receipt(3L, BankTransferReceiptStatus.APPROVED, null)));

        Map<Long, CourseReceiptStatusView> result = lookup.findByReceiptIds(List.of(1L, 2L, 3L));

        assertThat(result).containsOnlyKeys(1L, 2L, 3L);
        assertThat(result.get(1L)).isEqualTo(new CourseReceiptStatusView("REJECTED", "Monto incorrecto"));
        assertThat(result.get(2L)).isEqualTo(new CourseReceiptStatusView("PENDING_REVIEW", null));
        assertThat(result.get(2L).isPendingReview()).isTrue();
        assertThat(result.get(3L)).isEqualTo(new CourseReceiptStatusView("APPROVED", null));
        assertThat(result.get(3L).isPendingReview()).isFalse();
    }

    @Test
    void omitsReceiptIdsThatDoNotExist() {
        when(receiptRepository.findAllById(List.of(1L, 99L))).thenReturn(List.of(receipt(1L, BankTransferReceiptStatus.APPROVED, null)));

        assertThat(lookup.findByReceiptIds(List.of(1L, 99L))).containsOnlyKeys(1L);
    }

    @Test
    void returnsEmptyWithoutQueryingWhenThereAreNoReceiptIds() {
        assertThat(lookup.findByReceiptIds(List.of())).isEmpty();

        verifyNoInteractions(receiptRepository);
    }
}

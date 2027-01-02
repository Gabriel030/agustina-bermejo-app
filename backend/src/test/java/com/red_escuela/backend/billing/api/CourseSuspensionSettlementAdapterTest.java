package com.red_escuela.backend.billing.api;

import com.red_escuela.backend.billing.note.service.SuspendedCourseSettlement;
import com.red_escuela.backend.enrollment.api.CourseSuspensionMoney;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class CourseSuspensionSettlementAdapterTest {

    private final SuspendedCourseSettlement settlement = mock(SuspendedCourseSettlement.class);
    private final CurrentBillingModePort billingOff = () -> BillingMode.OFF;
    private final CourseSuspensionSettlementAdapter adapter = new CourseSuspensionSettlementAdapter(settlement, billingOff);

    @Test
    void withBillingOffNoMoneyIsPreviewedOrTouched() {
        CourseSuspensionMoney money = adapter.previewSettlement(List.of(1L), List.of(2L), YearMonth.of(2027, 5), LocalDate.of(2027, 5, 10));
        adapter.settleSuspendedCourse(List.of(1L), List.of(2L), YearMonth.of(2027, 5), LocalDate.of(2027, 5, 10), "Sin docente");

        assertThat(money).isEqualTo(CourseSuspensionMoney.withoutBilling());
        verifyNoInteractions(settlement);
    }
}

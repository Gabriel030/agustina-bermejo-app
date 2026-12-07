package com.red_escuela.backend.enrollment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.red_escuela.backend.enrollment.api.AdmissionInvoiceView;
import com.red_escuela.backend.enrollment.api.AdmissionInvoiceViewPort;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AdmissionInvoiceViewFinderTest {

    private final AdmissionInvoiceViewPort viewPort = mock(AdmissionInvoiceViewPort.class);
    private final AdmissionInvoiceViewFinder finder = new AdmissionInvoiceViewFinder(viewPort);

    @Test
    void aNullInvoiceIdReturnsNoViewWithoutQuerying() {
        assertThat(finder.findByAdmissionInvoiceId(null)).isNull();
        verifyNoInteractions(viewPort);
    }

    @Test
    void anExistingInvoiceIdReturnsItsView() {
        AdmissionInvoiceView view = new AdmissionInvoiceView(5L, null, null, "PENDING");
        when(viewPort.findViewsByInvoiceIds(List.of(5L))).thenReturn(Map.of(5L, view));

        assertThat(finder.findByAdmissionInvoiceId(5L)).isSameAs(view);
    }
}

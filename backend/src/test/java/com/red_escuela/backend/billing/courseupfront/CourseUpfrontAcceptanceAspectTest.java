package com.red_escuela.backend.billing.courseupfront;

import com.red_escuela.backend.billing.controller.MeInvoiceController;
import com.red_escuela.backend.billing.courseupfront.controller.CourseUpfrontAcceptanceAspect;
import com.red_escuela.backend.billing.courseupfront.exception.CourseUpfrontTermsNotAcceptedException;
import com.red_escuela.backend.billing.courseupfront.usecase.CourseUpfrontTermsUseCase;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@Tag("D-309")
class CourseUpfrontAcceptanceAspectTest {

    private final CourseUpfrontTermsUseCase terms = mock(CourseUpfrontTermsUseCase.class);
    private final CurrentActorFinder actor = mock(CurrentActorFinder.class);

    private MeInvoiceController guardedController() {
        AspectJProxyFactory factory = new AspectJProxyFactory(new MeInvoiceController(null, actor, null, null, null, null, null, null, null));
        factory.setProxyTargetClass(true);
        factory.addAspect(new CourseUpfrontAcceptanceAspect(terms, actor));
        return factory.getProxy();
    }

    @Test
    @Tag("D-309")
    void neitherOnlinePaymentNorReceiptUploadProceedsWithoutTheAcceptance() {
        when(actor.currentStudentId()).thenReturn(7L);
        doThrow(new CourseUpfrontTermsNotAcceptedException()).when(terms).requireAcceptedToPay(7L, List.of(9L));
        MeInvoiceController controller = guardedController();

        assertThatThrownBy(() -> controller.createMpPreference(9L)).isInstanceOf(CourseUpfrontTermsNotAcceptedException.class);
        assertThatThrownBy(() -> controller.uploadReceipt(9L, mock(MultipartFile.class)))
                .isInstanceOf(CourseUpfrontTermsNotAcceptedException.class);
    }
}

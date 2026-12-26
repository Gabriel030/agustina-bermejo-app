package com.red_escuela.backend.testsupport;

import com.red_escuela.backend.shared.module.OnlinePaymentDependencyPort;
import com.red_escuela.backend.billing.account.service.CurrentAccountAllocationService;
import com.red_escuela.backend.billing.operation.CohortPromotionAcquirer;
import com.red_escuela.backend.billing.configuration.service.ConfigurationVersionActivator;
import com.red_escuela.backend.billing.configuration.service.DirectConfigurationPublisher;
import com.red_escuela.backend.billing.operation.BillingOperationPipeline;
import com.red_escuela.backend.billing.operation.PaymentGatewayConfigChangeRecordingPort;
import com.red_escuela.backend.billing.service.PaymentPlanSelectionInvoiceIssuingService;
import com.red_escuela.backend.billing.collections.repository.LateFeeChargeRepository;
import com.red_escuela.backend.billing.invoice.service.InvoiceViewLoader;
import com.red_escuela.backend.billing.invoice.service.PendingInvoiceQueryService;
import com.red_escuela.backend.billing.run.operation.MonthlyInvoiceIssuanceJob;
import com.red_escuela.backend.enrollment.api.EnrollmentWithdrawalBillingPort;
import com.red_escuela.backend.enrollment.service.ProgramEnrollmentService;
import com.red_escuela.backend.platform.specialist.WhatsAppProviderConfiguration;
import com.red_escuela.backend.billing.discount.service.StudentDiscountEnrollmentEndService;
import com.red_escuela.backend.billing.payment.service.WaitlistExpiryRefundRequester;
import com.red_escuela.backend.enrollment.api.AdmissionApplicationExpiryPort;
import com.red_escuela.backend.shared.module.CourseEnrollmentNonpaymentWithdrawalPort;
import com.red_escuela.backend.shared.module.DiscountCatalogPort;
import com.red_escuela.backend.shared.module.DiscountGrantPort;
import com.red_escuela.backend.shared.module.ProgramEnrollmentNonpaymentWithdrawalPort;
import org.springframework.test.context.bean.override.mockito.MockReset;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@MockitoSpyBean(types = {
        MonthlyInvoiceIssuanceJob.class,
        ProgramEnrollmentService.class,
        CurrentAccountAllocationService.class,
        PendingInvoiceQueryService.class,
        LateFeeChargeRepository.class,
        EnrollmentWithdrawalBillingPort.class,
        OnlinePaymentDependencyPort.class,
        PaymentGatewayConfigChangeRecordingPort.class,
        CohortPromotionAcquirer.class,
        PaymentPlanSelectionInvoiceIssuingService.class,
        InvoiceViewLoader.class,
        ConfigurationVersionActivator.class,
        DirectConfigurationPublisher.class,
        BillingOperationPipeline.class,
        WhatsAppProviderConfiguration.class,
        AdmissionApplicationExpiryPort.class,
        StudentDiscountEnrollmentEndService.class,
        ProgramEnrollmentNonpaymentWithdrawalPort.class,
        WaitlistExpiryRefundRequester.class,
        CourseEnrollmentNonpaymentWithdrawalPort.class,
        DiscountCatalogPort.class,
        DiscountGrantPort.class
}, reset = MockReset.AFTER)
public @interface SharedSpyBeans {
}

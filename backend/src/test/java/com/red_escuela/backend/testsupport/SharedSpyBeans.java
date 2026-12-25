package com.red_escuela.backend.testsupport;

import com.red_escuela.backend.graduation.certificate.approvedsubjects.specialist.ApprovedSubjectsEnrollmentCertificateRevoker;
import com.red_escuela.backend.notification.specialist.InAppNotificationChannel;
import com.red_escuela.backend.billing.collections.service.StudentOverdueDebtFinder;
import com.red_escuela.backend.graduation.certificate.specialist.VerifiableDocumentRegistry;
import com.red_escuela.backend.graduation.certificate.specialist.CertificateDigest;
import com.red_escuela.backend.graduation.certificate.engine.CertificatePdfRenderer;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import com.red_escuela.backend.identity.specialist.ContactChangeRecorder;
import com.red_escuela.backend.identity.specialist.IdentityAuditRecorder;
import com.red_escuela.backend.identity.specialist.AuthTokenIssuer;
import com.red_escuela.backend.identity.specialist.LegalRegistrationCompleter;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.shared.storage.FileStorageService;
import com.red_escuela.backend.identity.specialist.OwnDocumentChanger;
import com.red_escuela.backend.identity.specialist.SessionRevoker;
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
        DiscountGrantPort.class,
        SessionRevoker.class,
        OwnDocumentChanger.class,
        FileStorageService.class,
        PersonRepository.class,
        LegalRegistrationCompleter.class,
        AuthTokenIssuer.class,
        IdentityAuditRecorder.class,
        ContactChangeRecorder.class,
        AuditTrail.class,
        CertificatePdfRenderer.class,
        CertificateDigest.class,
        VerifiableDocumentRegistry.class,
        StudentOverdueDebtFinder.class,
        InAppNotificationChannel.class,
        ApprovedSubjectsEnrollmentCertificateRevoker.class
}, reset = MockReset.AFTER)
public @interface SharedSpyBeans {
}

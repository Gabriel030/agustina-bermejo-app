package com.red_escuela.backend.graduation.certificate.intermediatetitle.specialist;

import com.red_escuela.backend.enrollment.api.IntermediateTitleEligibilityView.TitleEligibility;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentFinder;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.graduation.certificate.engine.CertificateSnapshot;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificateRequest;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificateRequestChannel;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.exception.IntermediateTitleCertificatePendingPaymentsException;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.policy.IntermediateTitleCertificateRequestPolicy;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.repository.IntermediateTitleCertificateRepository;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.repository.IntermediateTitleCertificateRequestRepository;
import com.red_escuela.backend.graduation.certificate.regular.specialist.OverdueDebtProbe;
import com.red_escuela.backend.graduation.certificate.source.GraduationSnapshotFactory;
import com.red_escuela.backend.graduation.certificate.specialist.CertificateVerificationUrl;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.platform.api.BillingModeGate;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import com.red_escuela.backend.shared.module.BillingMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class IntermediateTitleCertificateRequesterTest {

    private final ProgramEnrollmentFinder enrollmentFinder = mock(ProgramEnrollmentFinder.class);
    private final IntermediateTitleEligibilityResolver eligibilityResolver = mock(IntermediateTitleEligibilityResolver.class);
    private final BillingModeGate billingModeGate = mock(BillingModeGate.class);
    private final OverdueDebtProbe overdueDebtProbe = mock(OverdueDebtProbe.class);
    private final IntermediateTitleCertificateRepository certificateRepository = mock(IntermediateTitleCertificateRepository.class);
    private final IntermediateTitleCertificateRequestRepository requestRepository = mock(IntermediateTitleCertificateRequestRepository.class);
    private final GraduationSnapshotFactory holderFactory = mock(GraduationSnapshotFactory.class);
    private final CurrentActorFinder actorFinder = mock(CurrentActorFinder.class);
    private final AuditTrail auditTrail = mock(AuditTrail.class);
    private final ProgramEnrollment enrollment = mock(ProgramEnrollment.class);

    private IntermediateTitleCertificateRequester requester;

    @BeforeEach
    void setUp() {
        Student student = mock(Student.class);
        when(student.getId()).thenReturn(7L);
        when(enrollment.getId()).thenReturn(3L);
        when(enrollment.getStudent()).thenReturn(student);
        when(enrollment.getStatus()).thenReturn(ProgramEnrollmentStatus.ENROLLED);
        when(enrollmentFinder.requireById(3L)).thenReturn(enrollment);
        when(enrollmentFinder.requireOwnedBy(3L, 7L)).thenReturn(enrollment);
        when(actorFinder.currentStudentId()).thenReturn(7L);
        when(actorFinder.currentPersonId()).thenReturn(70L);
        when(eligibilityResolver.eligibilityOf(3L, 5L)).thenReturn(new TitleEligibility(5L, "Técnico", LocalDate.of(2026, 1, 1), null, null,
                true, LocalDate.of(2026, 7, 15), List.of(), 8, 0));
        when(billingModeGate.currentMode()).thenReturn(BillingMode.FULL);
        when(holderFactory.create(any(), any(), any(), any(), any(), any())).thenReturn(new CertificateSnapshot("PEREZ, ANA", "DNI", "1",
                "", "Técnico", null, null, LocalDate.of(2026, 7, 15), LocalDate.of(2026, 7, 15), "Instituto", List.of(), "REF", null));
        when(requestRepository.saveAndFlush(any())).thenAnswer(invocation -> {
            IntermediateTitleCertificateRequest request = invocation.getArgument(0);
            ReflectionTestUtils.setField(request, "id", 11L);
            return request;
        });
        requester = new IntermediateTitleCertificateRequester(enrollmentFinder, eligibilityResolver,
                new IntermediateTitleCertificateRequestPolicy(), new IntermediateTitleCertificateRefusals(), billingModeGate,
                overdueDebtProbe, certificateRepository, requestRepository, holderFactory, actorFinder,
                new IntermediateTitleCertificateResponses(new CertificateVerificationUrl("http://x")), auditTrail,
                Clock.fixed(Instant.parse("2026-12-14T12:00:00Z"), ZoneOffset.UTC));
    }

    @Test
    void studentWithOverdueDebtUnderFullBillingIsRefusedAndNothingIsSaved() {
        when(overdueDebtProbe.hasOverdueDebt(7L)).thenReturn(true);

        assertThatThrownBy(() -> requester.requestOwn(3L, 5L, false)).isInstanceOf(IntermediateTitleCertificatePendingPaymentsException.class);

        verify(requestRepository, never()).saveAndFlush(any());
        verify(auditTrail, never()).record(any());
    }

    @Test
    void studentWithoutDebtGetsAPendingStudentChannelRequest() {
        when(overdueDebtProbe.hasOverdueDebt(7L)).thenReturn(false);

        requester.requestOwn(3L, 5L, false);

        ArgumentCaptor<IntermediateTitleCertificateRequest> saved = ArgumentCaptor.forClass(IntermediateTitleCertificateRequest.class);
        verify(requestRepository).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getChannel()).isEqualTo(IntermediateTitleCertificateRequestChannel.STUDENT);
        assertThat(saved.getValue().getRequestedById()).isEqualTo(70L);
        assertThat(saved.getValue().isPending()).isTrue();
        verify(auditTrail).record(any());
    }

    @Test
    void staffRequestOnBehalfOfTheStudentNeverConsultsTheDebtProbe() {
        requester.requestOnBehalfOfStudent(3L, 5L, false);

        ArgumentCaptor<IntermediateTitleCertificateRequest> saved = ArgumentCaptor.forClass(IntermediateTitleCertificateRequest.class);
        verify(requestRepository).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getChannel()).isEqualTo(IntermediateTitleCertificateRequestChannel.STAFF);
        verify(overdueDebtProbe, never()).hasOverdueDebt(anyLong());
    }
}

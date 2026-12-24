package com.red_escuela.backend.graduation.certificate.intermediatetitle.specialist;

import com.red_escuela.backend.graduation.certificate.intermediatetitle.dto.IntermediateTitleCertificateRequestResponse;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificateRequest;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificateRequestChannel;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificateRequestStatus;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificateStatus;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.policy.IntermediateTitleCertificateRequestInput;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.policy.IntermediateTitleCertificateRequestPolicy;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.repository.IntermediateTitleCertificateRepository;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.repository.IntermediateTitleCertificateRequestRepository;
import com.red_escuela.backend.enrollment.api.IntermediateTitleEligibilityView.TitleEligibility;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentFinder;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.graduation.certificate.regular.specialist.OverdueDebtProbe;
import com.red_escuela.backend.graduation.certificate.source.GraduationSnapshotFactory;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.platform.api.BillingModeGate;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import com.red_escuela.backend.shared.module.BillingMode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class IntermediateTitleCertificateRequester {

    private final ProgramEnrollmentFinder programEnrollmentFinder;
    private final IntermediateTitleEligibilityResolver eligibilityResolver;
    private final IntermediateTitleCertificateRequestPolicy policy;
    private final IntermediateTitleCertificateRefusals refusals;
    private final BillingModeGate billingModeGate;
    private final OverdueDebtProbe overdueDebtProbe;
    private final IntermediateTitleCertificateRepository certificateRepository;
    private final IntermediateTitleCertificateRequestRepository requestRepository;
    private final GraduationSnapshotFactory holderFactory;
    private final CurrentActorFinder currentActorFinder;
    private final IntermediateTitleCertificateResponses responses;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public IntermediateTitleCertificateRequester(ProgramEnrollmentFinder programEnrollmentFinder,
                                                 IntermediateTitleEligibilityResolver eligibilityResolver,
                                                 IntermediateTitleCertificateRequestPolicy policy,
                                                 IntermediateTitleCertificateRefusals refusals, BillingModeGate billingModeGate,
                                                 OverdueDebtProbe overdueDebtProbe,
                                                 IntermediateTitleCertificateRepository certificateRepository,
                                                 IntermediateTitleCertificateRequestRepository requestRepository,
                                                 GraduationSnapshotFactory holderFactory, CurrentActorFinder currentActorFinder,
                                                 IntermediateTitleCertificateResponses responses, AuditTrail auditTrail, Clock clock) {
        this.programEnrollmentFinder = programEnrollmentFinder;
        this.eligibilityResolver = eligibilityResolver;
        this.policy = policy;
        this.refusals = refusals;
        this.billingModeGate = billingModeGate;
        this.overdueDebtProbe = overdueDebtProbe;
        this.certificateRepository = certificateRepository;
        this.requestRepository = requestRepository;
        this.holderFactory = holderFactory;
        this.currentActorFinder = currentActorFinder;
        this.responses = responses;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public IntermediateTitleCertificateRequestResponse requestOwn(Long enrollmentId, Long titleId, boolean includePartialTranscript) {
        Long studentId = currentActorFinder.currentStudentId();
        ProgramEnrollment enrollment = programEnrollmentFinder.requireOwnedBy(enrollmentId, studentId);
        return open(enrollment, titleId, includePartialTranscript, IntermediateTitleCertificateRequestChannel.STUDENT);
    }

    @Transactional
    public IntermediateTitleCertificateRequestResponse requestOnBehalfOfStudent(Long enrollmentId, Long titleId,
                                                                                    boolean includePartialTranscript) {
        ProgramEnrollment enrollment = programEnrollmentFinder.requireById(enrollmentId);
        return open(enrollment, titleId, includePartialTranscript, IntermediateTitleCertificateRequestChannel.STAFF);
    }

    private IntermediateTitleCertificateRequestResponse open(ProgramEnrollment enrollment, Long titleId,
                                                             boolean includePartialTranscript,
                                                             IntermediateTitleCertificateRequestChannel channel) {
        LocalDateTime now = LocalDateTime.now(clock);
        Long studentId = enrollment.getStudent().getId();
        TitleEligibility title = eligibilityResolver.eligibilityOf(enrollment.getId(), titleId);
        boolean initiatedByStudent = channel == IntermediateTitleCertificateRequestChannel.STUDENT;
        BillingMode mode = billingModeGate.currentMode();
        policy.firstBlockerOf(new IntermediateTitleCertificateRequestInput(
                IntermediateTitleCertificateEnrollmentStates.allowsRequests(enrollment.getStatus()),
                title.eligible(),
                certificateRepository.existsByProgramEnrollmentIdAndIntermediateTitleIdAndStatus(enrollment.getId(), titleId,
                        IntermediateTitleCertificateStatus.VALID),
                requestRepository.existsByProgramEnrollmentIdAndIntermediateTitleIdAndStatus(enrollment.getId(), titleId,
                        IntermediateTitleCertificateRequestStatus.PENDING),
                initiatedByStudent,
                mode,
                initiatedByStudent && mode == BillingMode.FULL && overdueDebtProbe.hasOverdueDebt(studentId)))
                .ifPresent(blocker -> {
                    throw refusals.of(blocker);
                });
        String holderName = holderFactory.create(enrollment.getStudent(), "", title.name(), null, null, now.toLocalDate()).holderFullName();
        IntermediateTitleCertificateRequest saved = requestRepository.saveAndFlush(IntermediateTitleCertificateRequest.open(studentId,
                enrollment.getId(), titleId, holderName, title.name(), currentActorFinder.currentPersonId(), now, channel, includePartialTranscript));
        auditTrail.record(new AuditRecord(AuditAction.INTERMEDIATE_TITLE_CERT_REQUESTED,
                AuditEntityType.INTERMEDIATE_TITLE_CERTIFICATE_REQUEST, saved.getId(), null, "PENDING",
                "enrollmentId=" + enrollment.getId() + ";titleId=" + titleId + ";channel=" + channel + ";partialTranscript=" + includePartialTranscript));
        return responses.of(saved);
    }
}

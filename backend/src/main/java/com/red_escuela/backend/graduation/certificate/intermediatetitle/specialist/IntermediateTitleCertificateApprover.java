package com.red_escuela.backend.graduation.certificate.intermediatetitle.specialist;

import com.red_escuela.backend.graduation.certificate.intermediatetitle.dto.IntermediateTitleCertificateResponse;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificate;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificateRequest;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificateStatus;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.exception.IntermediateTitleCertificateRequestNotFoundException;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.exception.IntermediateTitleCertificateRequestNotPendingException;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.exception.IntermediateTitleNotInPlanException;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.policy.IntermediateTitleCertificateRequestInput;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.policy.IntermediateTitleCertificateRequestPolicy;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.repository.IntermediateTitleCertificateRepository;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.repository.IntermediateTitleCertificateRequestRepository;
import com.red_escuela.backend.academicstructure.api.IntermediateTitleFinder;
import com.red_escuela.backend.academicstructure.api.IntermediateTitleView;
import com.red_escuela.backend.enrollment.api.IntermediateTitleEligibilityView.TitleEligibility;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentFinder;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.shared.module.BillingMode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class IntermediateTitleCertificateApprover {

    private final IntermediateTitleCertificateRequestRepository requestRepository;
    private final IntermediateTitleCertificateRepository certificateRepository;
    private final ProgramEnrollmentFinder programEnrollmentFinder;
    private final IntermediateTitleEligibilityResolver eligibilityResolver;
    private final IntermediateTitleFinder intermediateTitleFinder;
    private final IntermediateTitleCertificateRequestPolicy policy;
    private final IntermediateTitleCertificateRefusals refusals;
    private final IntermediateTitleCertificateIssuer issuer;
    private final PartialTranscriptIssuer partialTranscriptIssuer;
    private final IntermediateTitleCertificateResponses responses;
    private final CurrentActorFinder currentActorFinder;
    private final Clock clock;

    public IntermediateTitleCertificateApprover(IntermediateTitleCertificateRequestRepository requestRepository,
                                                IntermediateTitleCertificateRepository certificateRepository,
                                                ProgramEnrollmentFinder programEnrollmentFinder,
                                                IntermediateTitleEligibilityResolver eligibilityResolver,
                                                IntermediateTitleFinder intermediateTitleFinder,
                                                IntermediateTitleCertificateRequestPolicy policy,
                                                IntermediateTitleCertificateRefusals refusals,
                                                IntermediateTitleCertificateIssuer issuer,
                                                PartialTranscriptIssuer partialTranscriptIssuer,
                                                IntermediateTitleCertificateResponses responses,
                                                CurrentActorFinder currentActorFinder, Clock clock) {
        this.requestRepository = requestRepository;
        this.certificateRepository = certificateRepository;
        this.programEnrollmentFinder = programEnrollmentFinder;
        this.eligibilityResolver = eligibilityResolver;
        this.intermediateTitleFinder = intermediateTitleFinder;
        this.policy = policy;
        this.refusals = refusals;
        this.issuer = issuer;
        this.partialTranscriptIssuer = partialTranscriptIssuer;
        this.responses = responses;
        this.currentActorFinder = currentActorFinder;
        this.clock = clock;
    }

    @Transactional
    public IntermediateTitleCertificateResponse approve(Long requestId) {
        IntermediateTitleCertificateRequest request = requestRepository.findByIdForUpdate(requestId)
                .orElseThrow(IntermediateTitleCertificateRequestNotFoundException::new);
        if (!request.isPending()) {
            throw new IntermediateTitleCertificateRequestNotPendingException();
        }
        LocalDateTime now = LocalDateTime.now(clock);
        ProgramEnrollment enrollment = programEnrollmentFinder.requireById(request.getProgramEnrollmentId());
        TitleEligibility eligibility = eligibilityResolver.eligibilityOf(enrollment.getId(), request.getIntermediateTitleId());
        policy.firstBlockerOf(new IntermediateTitleCertificateRequestInput(
                IntermediateTitleCertificateEnrollmentStates.allowsRequests(enrollment.getStatus()),
                eligibility.eligible(),
                certificateRepository.existsByProgramEnrollmentIdAndIntermediateTitleIdAndStatus(enrollment.getId(),
                        request.getIntermediateTitleId(), IntermediateTitleCertificateStatus.VALID),
                false, false, BillingMode.OFF, false))
                .ifPresent(blocker -> {
                    throw refusals.of(blocker);
                });
        IntermediateTitleView title = intermediateTitleFinder.findActiveById(request.getIntermediateTitleId())
                .orElseThrow(IntermediateTitleNotInPlanException::new);
        Long approverId = currentActorFinder.currentPersonId();
        IntermediateTitleCertificate certificate = issuer.issue(request, enrollment, title, eligibility.eligibleSince(), approverId, now);
        if (request.isPartialTranscriptRequested()) {
            partialTranscriptIssuer.issue(certificate, enrollment, title, approverId, now);
        }
        request.approve(certificate.getId(), approverId, now);
        requestRepository.saveAndFlush(request);
        return responses.of(certificate);
    }
}

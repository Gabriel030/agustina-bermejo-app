package com.red_escuela.backend.enrollment.service;
import java.time.Clock;

import com.red_escuela.backend.enrollment.dto.ConfirmProspectRequest;
import com.red_escuela.backend.enrollment.dto.CreateProspectRequest;
import com.red_escuela.backend.enrollment.dto.EmergencyContactDraftRequest;
import com.red_escuela.backend.enrollment.dto.EmergencyContactRequest;
import com.red_escuela.backend.enrollment.dto.GuardianDraftRequest;
import com.red_escuela.backend.enrollment.dto.GuardianRequest;
import com.red_escuela.backend.identity.api.EmergencyContact;
import com.red_escuela.backend.identity.api.GuardianContact;
import com.red_escuela.backend.enrollment.dto.SaveProspectDraftRequest;
import com.red_escuela.backend.enrollment.entity.DocumentType;
import com.red_escuela.backend.enrollment.dto.ProspectFollowUpResponse;
import com.red_escuela.backend.enrollment.dto.ProspectListFilter;
import com.red_escuela.backend.enrollment.dto.ProspectListItemResponse;
import com.red_escuela.backend.enrollment.exception.ProspectNotFoundException;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.shared.pagination.PageResponse;
import com.red_escuela.backend.identity.api.ConfirmedProspect;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.identity.api.EmailVerificationSender;
import com.red_escuela.backend.identity.api.NewProspect;
import com.red_escuela.backend.identity.api.TemporaryCredentialsIssuer;
import com.red_escuela.backend.identity.api.ProspectDraft;
import com.red_escuela.backend.identity.api.StudentFinder;
import com.red_escuela.backend.identity.api.StudentOnboarding;
import com.red_escuela.backend.identity.api.StudentOnboardingSummary;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.enrollment.entity.StudentDocument;
import com.red_escuela.backend.enrollment.repository.StudentDocumentRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import com.red_escuela.backend.shared.storage.FileStorageService;
import com.red_escuela.backend.shared.storage.TransactionBoundFileCleanup;

@Service
public class ProspectService {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(ProspectService.class);
    private final StudentFinder studentFinder;
    private final StudentOnboarding studentOnboarding;
    private final RegisterProspectTransaction registerProspectTransaction;
    private final ProspectFollowUpReader prospectFollowUpReader;
    private final StudentDocumentRepository studentDocumentRepository;
    private final FileStorageService fileStorageService;
    private final TransactionBoundFileCleanup transactionBoundFileCleanup;
    private final TemporaryCredentialsIssuer temporaryCredentialsIssuer;
    private final EmailVerificationSender emailVerificationSender;
    private final CurrentActorFinder currentActorFinder;
    private final Clock clock;

    public ProspectService(StudentFinder studentFinder, StudentOnboarding studentOnboarding,
            RegisterProspectTransaction registerProspectTransaction, ProspectFollowUpReader prospectFollowUpReader,
            StudentDocumentRepository studentDocumentRepository,
            FileStorageService fileStorageService, TransactionBoundFileCleanup transactionBoundFileCleanup,
            TemporaryCredentialsIssuer temporaryCredentialsIssuer,
            EmailVerificationSender emailVerificationSender,
            CurrentActorFinder currentActorFinder,
            Clock clock) {
        this.studentFinder = studentFinder;
        this.studentOnboarding = studentOnboarding;
        this.registerProspectTransaction = registerProspectTransaction;
        this.prospectFollowUpReader = prospectFollowUpReader;
        this.studentDocumentRepository = studentDocumentRepository;
        this.fileStorageService = fileStorageService;
        this.transactionBoundFileCleanup = transactionBoundFileCleanup;
        this.temporaryCredentialsIssuer = temporaryCredentialsIssuer;
        this.emailVerificationSender = emailVerificationSender;
        this.currentActorFinder = currentActorFinder;
        this.clock = clock;
    }

    public void createProspect(CreateProspectRequest request) {
        try {
            registerProspectTransaction.registerSelfServiceIfEmailIsFree(new NewProspect(
                    request.nombre(), request.apellido(), request.email(), request.telefono(), request.institutionId(), null))
                    .ifPresent(this::sendVerificationWithoutFailingTheRegistration);
        } catch (DataIntegrityViolationException violation) {
            if (!violatesEmailUniqueness(violation)) {
                throw violation;
            }
        }
    }

    private void sendVerificationWithoutFailingTheRegistration(StudentOnboardingSummary prospect) {
        try {
            emailVerificationSender.sendVerificationToStudent(prospect.studentId());
        } catch (RuntimeException failure) {
            log.warn("Verification email for prospect {} could not be sent: {}", prospect.studentId(),
                    failure.getClass().getSimpleName());
        }
    }

    private static boolean violatesEmailUniqueness(DataIntegrityViolationException violation) {
        Throwable cause = violation.getMostSpecificCause();
        return cause.getMessage() != null && cause.getMessage().contains("uk_person_email");
    }

    @Transactional
    public StudentOnboardingSummary createProspectByStaff(CreateProspectRequest request) {
        return registerProspectTransaction.registerByStaff(new NewProspect(
                request.nombre(), request.apellido(), request.email(), request.telefono(), request.institutionId(),
                currentActorFinder.currentPersonId()));
    }

    public PageResponse<ProspectListItemResponse> listProspects(String search, int page, int size) {
        return listProspects(search, ProspectListFilter.none(), page, size);
    }

    @Transactional(readOnly = true)
    public PageResponse<ProspectListItemResponse> listProspects(String search, ProspectListFilter filter, int page, int size) {
        PageResponse<StudentOnboardingSummary> prospects = studentFinder.listFunnelPage(search,
                prospectFollowUpReader.findStudentIdsMatching(filter).orElse(null),
                prospectFollowUpReader.findStudentIdsKeptAfterConfirmation(), page, size);
        List<Long> studentIds = prospects.items().stream().map(StudentOnboardingSummary::studentId).toList();
        Map<Long, Set<DocumentType>> uploadedByStudent = studentDocumentRepository
                .findByStudentIdIn(studentIds)
                .stream()
                .collect(Collectors.groupingBy(document -> document.getStudent().getId(),
                        Collectors.mapping(StudentDocument::getType, Collectors.toCollection(() -> EnumSet.noneOf(DocumentType.class)))));
        Map<Long, ProspectFollowUpResponse> followUps = prospectFollowUpReader.findByStudentIds(studentIds);
        List<ProspectListItemResponse> items = prospects.items().stream()
                .map(prospect -> ProspectListItemResponse.of(prospect,
                        missingDocuments(uploadedByStudent.getOrDefault(prospect.studentId(), Set.of())),
                        followUps.get(prospect.studentId())))
                .toList();
        return new PageResponse<>(items, prospects.page(), prospects.size(), prospects.totalElements());
    }

    @Transactional(readOnly = true)
    public void requireProspect(Long studentId) {
        if (findStudentOrThrow(studentId).getOnboardingStatus() != StudentOnboardingStatus.PROSPECTO
                && !prospectFollowUpReader.isKeptAfterConfirmation(studentId)) {
            throw new ProspectNotFoundException(studentId);
        }
    }

    private static List<DocumentType> missingDocuments(Set<DocumentType> uploaded) {
        return Arrays.stream(DocumentType.values()).filter(type -> !uploaded.contains(type)).toList();
    }

    public void saveDraft(Long studentId, SaveProspectDraftRequest request) {
        studentOnboarding.saveProspectDraft(studentId, new ProspectDraft(
                request.dni(), request.documentType(), request.street(), request.number(), request.floor(),
                request.city(), request.state(), request.postalCode(), request.country(),
                request.birthDate(), request.sex(), request.nationality(),
                toGuardian(request.guardian()), toEmergencyContact(request.emergencyContact())));
    }

    public void sendVerification(Long studentId) {
        findStudentOrThrow(studentId);
        emailVerificationSender.sendVerificationToStudent(studentId);
    }

    @Transactional
    public StudentDocument addDocument(Long studentId, DocumentType type, MultipartFile file) {
        Student student = findStudentOrThrow(studentId);

        studentDocumentRepository.findByStudentIdAndType(studentId, type).ifPresent(existing -> {
            transactionBoundFileCleanup.deleteAfterCommit(existing.getFilePath());
            studentDocumentRepository.delete(existing);
        });

        String relativePath = fileStorageService.store(studentId, type.name(), file);
        transactionBoundFileCleanup.deleteIfRolledBack(relativePath);

        StudentDocument document = new StudentDocument();
        document.setStudent(student);
        document.setType(type);
        document.setFilePath(relativePath);
        document.setUploadedAt(LocalDateTime.now(clock));

        return studentDocumentRepository.save(document);
    }

    public List<StudentDocument> listDocuments(Long studentId) {
        findStudentOrThrow(studentId);
        return studentDocumentRepository.findByStudentId(studentId);
    }

    @Transactional
    public StudentOnboardingSummary confirm(Long studentId, ConfirmProspectRequest request) {
        StudentOnboardingSummary confirmed = studentOnboarding.confirmProspect(studentId, new ConfirmedProspect(
                request.dni(), request.documentType(), request.street(), request.number(), request.floor(),
                request.city(), request.state(), request.postalCode(), request.country(),
                request.birthDate(), request.sex(), request.nationality(),
                toGuardian(request.guardian()), toEmergencyContact(request.emergencyContact())));

        temporaryCredentialsIssuer.issueTemporaryCredentials(confirmed.personId());

        return confirmed;
    }

    private static GuardianContact toGuardian(GuardianRequest guardian) {
        return guardian == null ? null : new GuardianContact(guardian.fullName(), guardian.documentNumber(),
                guardian.relationship(), guardian.phone(), guardian.email());
    }

    private static EmergencyContact toEmergencyContact(EmergencyContactRequest emergencyContact) {
        return emergencyContact == null ? null : new EmergencyContact(emergencyContact.name(),
                emergencyContact.relationship(), emergencyContact.phone());
    }

    private static GuardianContact toGuardian(GuardianDraftRequest guardian) {
        return guardian == null ? null : new GuardianContact(guardian.fullName(), guardian.documentNumber(),
                guardian.relationship(), guardian.phone(), guardian.email());
    }

    private static EmergencyContact toEmergencyContact(EmergencyContactDraftRequest emergencyContact) {
        return emergencyContact == null ? null : new EmergencyContact(emergencyContact.name(),
                emergencyContact.relationship(), emergencyContact.phone());
    }

    private Student findStudentOrThrow(Long studentId) {
        return studentFinder.requireById(studentId);
    }
}

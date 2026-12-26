package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.dto.ConfirmProspectRequest;
import com.red_escuela.backend.enrollment.dto.CreateProspectRequest;
import com.red_escuela.backend.enrollment.dto.ProspectFollowUpResponse;
import com.red_escuela.backend.enrollment.dto.ProspectListItemResponse;
import com.red_escuela.backend.enrollment.entity.ProspectStage;
import com.red_escuela.backend.enrollment.entity.DocumentType;
import com.red_escuela.backend.enrollment.entity.StudentDocument;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.enrollment.repository.StudentDocumentRepository;
import com.red_escuela.backend.identity.api.ConfirmedProspect;
import com.red_escuela.backend.identity.api.EmailVerificationSender;
import com.red_escuela.backend.identity.api.NewProspect;
import com.red_escuela.backend.identity.api.TemporaryCredentialsIssuer;
import com.red_escuela.backend.identity.api.StudentFinder;
import com.red_escuela.backend.identity.api.StudentOnboarding;
import com.red_escuela.backend.identity.api.StudentOnboardingSummary;
import com.red_escuela.backend.shared.storage.FileStorageService;
import com.red_escuela.backend.shared.storage.TransactionBoundFileCleanup;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.LocalDateTime;
import com.red_escuela.backend.shared.pagination.PageResponse;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ProspectServiceTest {

    private final StudentOnboarding studentOnboarding = mock(StudentOnboarding.class);
    private final TemporaryCredentialsIssuer temporaryCredentialsIssuer = mock(TemporaryCredentialsIssuer.class);
    private final EmailVerificationSender emailVerificationSender = mock(EmailVerificationSender.class);
    private final StudentFinder studentFinder = mock(StudentFinder.class);
    private final StudentDocumentRepository studentDocumentRepository = mock(StudentDocumentRepository.class);
    private final CurrentActorFinder currentActorFinder = mock(CurrentActorFinder.class);
    private final RegisterProspectTransaction registerProspectTransaction = mock(RegisterProspectTransaction.class);
    private final ProspectFollowUpReader prospectFollowUpReader = mock(ProspectFollowUpReader.class);
    private final ProspectService service = new ProspectService(studentFinder, studentOnboarding,
            registerProspectTransaction, prospectFollowUpReader, studentDocumentRepository, mock(FileStorageService.class),
            mock(TransactionBoundFileCleanup.class), temporaryCredentialsIssuer, emailVerificationSender,
            currentActorFinder, Clock.systemUTC());

    @Test
    void createProspectPublicSendsVerificationAndLeavesActorNull() {
        StudentOnboardingSummary summary = mock(StudentOnboardingSummary.class);
        when(summary.studentId()).thenReturn(5L);
        when(registerProspectTransaction.registerSelfServiceIfEmailIsFree(any(NewProspect.class))).thenReturn(java.util.Optional.of(summary));

        service.createProspect(new CreateProspectRequest("Ana", "Perez", "ana@test.com", null, 1L));

        ArgumentCaptor<NewProspect> captor = ArgumentCaptor.forClass(NewProspect.class);
        verify(registerProspectTransaction).registerSelfServiceIfEmailIsFree(captor.capture());
        assertThat(captor.getValue().registeredByPersonId()).isNull();
        verify(emailVerificationSender).sendVerificationToStudent(5L);
        verifyNoInteractions(currentActorFinder);
    }

    @Test
    void createProspectPublicSendsNothingWhenTheEmailIsAlreadyRegistered() {
        when(registerProspectTransaction.registerSelfServiceIfEmailIsFree(any(NewProspect.class))).thenReturn(java.util.Optional.empty());

        service.createProspect(new CreateProspectRequest("Ana", "Perez", "ana@test.com", null, 1L));

        verifyNoInteractions(emailVerificationSender);
    }

    @Test
    void createProspectPublicSwallowsAConcurrentDuplicateRegistration() {
        when(registerProspectTransaction.registerSelfServiceIfEmailIsFree(any(NewProspect.class)))
                .thenThrow(new org.springframework.dao.DataIntegrityViolationException("x",
                        new RuntimeException("duplicate key value violates unique constraint \"uk_person_email_normalized\"")));

        service.createProspect(new CreateProspectRequest("Ana", "Perez", "ana@test.com", null, 1L));

        verifyNoInteractions(emailVerificationSender);
    }

    @Test
    void createProspectPublicPropagatesOtherIntegrityViolations() {
        when(registerProspectTransaction.registerSelfServiceIfEmailIsFree(any(NewProspect.class)))
                .thenThrow(new org.springframework.dao.DataIntegrityViolationException("x",
                        new RuntimeException("null value in column \"name\" violates not-null constraint")));

        org.assertj.core.api.Assertions.assertThatThrownBy(
                () -> service.createProspect(new CreateProspectRequest("Ana", "Perez", "ana@test.com", null, 1L)))
                .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    }

    @Test
    void createProspectPublicDoesNotFailWhenTheVerificationEmailFails() {
        StudentOnboardingSummary summary = mock(StudentOnboardingSummary.class);
        when(summary.studentId()).thenReturn(5L);
        when(registerProspectTransaction.registerSelfServiceIfEmailIsFree(any(NewProspect.class))).thenReturn(java.util.Optional.of(summary));
        org.mockito.Mockito.doThrow(new IllegalStateException("smtp down")).when(emailVerificationSender).sendVerificationToStudent(5L);

        service.createProspect(new CreateProspectRequest("Ana", "Perez", "ana@test.com", null, 1L));

        verify(emailVerificationSender).sendVerificationToStudent(5L);
    }

    @Test
    void createProspectByStaffStoresActorAndDoesNotSendVerification() {
        StudentOnboardingSummary summary = mock(StudentOnboardingSummary.class);
        when(registerProspectTransaction.registerByStaff(any(NewProspect.class))).thenReturn(summary);
        when(currentActorFinder.currentPersonId()).thenReturn(77L);

        StudentOnboardingSummary created = service.createProspectByStaff(
                new CreateProspectRequest("Ana", "Perez", "ana@test.com", "11", 1L));

        ArgumentCaptor<NewProspect> captor = ArgumentCaptor.forClass(NewProspect.class);
        verify(registerProspectTransaction).registerByStaff(captor.capture());
        assertThat(captor.getValue().registeredByPersonId()).isEqualTo(77L);
        assertThat(captor.getValue().institutionId()).isEqualTo(1L);
        assertThat(created).isSameAs(summary);
        verify(emailVerificationSender, never()).sendVerificationToStudent(any());
    }

    @Test
    void listProspectsReturnsMissingDocuments() {
        StudentOnboardingSummary withFront = prospect(1L);
        StudentOnboardingSummary withNothing = prospect(2L);
        when(studentFinder.listFunnelPage("ana", null, List.of(), 1, 2))
                .thenReturn(new PageResponse<>(List.of(withFront, withNothing), 1, 2, 7));
        Student student = new Student();
        student.setId(1L);
        StudentDocument front = new StudentDocument();
        front.setStudent(student);
        front.setType(DocumentType.DNI_FRENTE);
        when(studentDocumentRepository.findByStudentIdIn(List.of(1L, 2L))).thenReturn(List.of(front));
        when(prospectFollowUpReader.findByStudentIds(List.of(1L, 2L)))
                .thenReturn(java.util.Map.of(1L, newFollowUp(1L), 2L, newFollowUp(2L)));

        PageResponse<ProspectListItemResponse> page = service.listProspects("ana", 1, 2);
        List<ProspectListItemResponse> items = page.items();

        assertThat(page.page()).isEqualTo(1);
        assertThat(page.size()).isEqualTo(2);
        assertThat(page.totalElements()).isEqualTo(7);
        assertThat(items).extracting(ProspectListItemResponse::id).containsExactly(1L, 2L);
        assertThat(items.get(0).missingDocuments())
                .containsExactly(DocumentType.DNI_DORSO, DocumentType.ANALITICO_SECUNDARIO);
        assertThat(items.get(1).missingDocuments()).containsExactly(DocumentType.values());
    }

    @Test
    void listProspectsOfEmptyPageDoesNotFailAndKeepsTotals() {
        when(studentFinder.listFunnelPage(null, null, List.of(), 0, 25)).thenReturn(new PageResponse<>(List.of(), 0, 25, 0));
        when(studentDocumentRepository.findByStudentIdIn(List.of())).thenReturn(List.of());

        PageResponse<ProspectListItemResponse> page = service.listProspects(null, 0, 25);

        assertThat(page.items()).isEmpty();
        assertThat(page.totalElements()).isZero();
    }

    private static ProspectFollowUpResponse newFollowUp(Long studentId) {
        return new ProspectFollowUpResponse(studentId, ProspectStage.NEW, null, null, null, null, 0L, null, null, null);
    }

    private static StudentOnboardingSummary prospect(Long id) {
        return new StudentOnboardingSummary(id, id + 100, "Ana", "Paz", null, null, "a" + id + "@x.com",
                StudentOnboardingStatus.PROSPECTO, "ACTIVE", false, LocalDateTime.of(2026, 11, 5, 10, 0), null, null);
    }

    @Test
    void confirmIssuesTemporaryCredentialsThroughTheIdentityApi() {
        StudentOnboardingSummary summary = mock(StudentOnboardingSummary.class);
        when(summary.personId()).thenReturn(9L);
        when(studentOnboarding.confirmProspect(any(Long.class), any(ConfirmedProspect.class))).thenReturn(summary);

        service.confirm(5L, new ConfirmProspectRequest("123", null, "Calle", null, null, "Ciudad", null, null, null, java.time.LocalDate.of(2000, 1, 1), null, null, null, null));

        verify(temporaryCredentialsIssuer).issueTemporaryCredentials(9L);
    }
}

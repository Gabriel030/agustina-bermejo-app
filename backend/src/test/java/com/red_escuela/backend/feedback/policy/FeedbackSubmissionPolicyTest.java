package com.red_escuela.backend.feedback.policy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.red_escuela.backend.feedback.domain.FeedbackClientContext;
import com.red_escuela.backend.feedback.domain.FeedbackDraft;
import com.red_escuela.backend.feedback.domain.FeedbackRecentError;
import com.red_escuela.backend.feedback.domain.FeedbackSubmitter;
import com.red_escuela.backend.feedback.dto.SubmitFeedbackRequest;
import com.red_escuela.backend.feedback.exception.FeedbackAttachmentTooLargeException;
import com.red_escuela.backend.feedback.exception.FeedbackInvalidException;
import com.red_escuela.backend.feedback.exception.FeedbackTooManyAttachmentsException;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

class FeedbackSubmissionPolicyTest {

    private static final long MB = 1024L * 1024;
    private static final FeedbackSubmitter TEACHER = new FeedbackSubmitter(7L, Set.of("DOCENTE"), "Ana Docente", "ana@ejemplo.org");

    @Test
    void titleOfThreeCharactersIsAcceptedAndTwoIsRejected() {
        assertThat(draftOf(request("abc", "detalle valido")).title()).isEqualTo("abc");
        assertInvalid(request("ab", "detalle valido"), "title");
    }

    @Test
    void titleOfOneHundredTwentyIsAcceptedAndOneHundredTwentyOneIsRejected() {
        assertThat(draftOf(request("t".repeat(120), "detalle valido")).title()).hasSize(120);
        assertInvalid(request("t".repeat(121), "detalle valido"), "title");
    }

    @Test
    void detailOfTenCharactersIsAcceptedAndNineIsRejected() {
        assertThat(draftOf(request("titulo", "d".repeat(10))).detail()).hasSize(10);
        assertInvalid(request("titulo", "d".repeat(9)), "detail");
    }

    @Test
    void detailOfFourThousandIsAcceptedAndFourThousandOneIsRejected() {
        assertThat(draftOf(request("titulo", "d".repeat(4000))).detail()).hasSize(4000);
        assertInvalid(request("titulo", "d".repeat(4001)), "detail");
    }

    @Test
    void lengthIsMeasuredAfterTrimmingSurroundingSpaces() {
        assertInvalid(request("  ab  ", "detalle valido"), "title");
        assertThat(draftOf(request("  abc  ", "  detalle valido  ")).detail()).isEqualTo("detalle valido");
    }

    @Test
    void detailKeepsLineBreaksAndTabsButTitleRejectsThem() {
        assertThat(draftOf(request("titulo", "linea uno\r\nlinea\tdos")).detail()).isEqualTo("linea uno\nlinea\tdos");
        assertInvalid(request("titulo\ncorrido", "detalle valido"), "title");
    }

    @Test
    void controlCharactersOtherThanLineBreaksAreRejectedInDetail() {
        assertInvalid(request("titulo", "detalle \u0000 con nulo"), "detail");
        assertInvalid(request("titulo", "detalle \u001b[31m con escape"), "detail");
    }

    @Test
    void missingTitleOrDetailIsRejected() {
        assertInvalid(request(null, "detalle valido"), "title");
        assertInvalid(request("titulo", null), "detail");
    }

    @Test
    void activeRoleIsComparedIgnoringCaseAndStoredInLowerCase() {
        assertThat(draftOf(request("titulo", "detalle valido")).activeRole()).isEqualTo("docente");
        assertInvalid(withRole("director"), "activeRole");
        assertInvalid(withRole(null), "activeRole");
        assertInvalid(withRole("  "), "activeRole");
    }

    @Test
    void screenPatternAndNameAreRequiredWhenAboutScreenAndForbiddenOtherwise() {
        assertInvalid(screen(true, null, "Notas"), "screenPattern");
        assertInvalid(screen(true, "/docente/notas", null), "screenName");
        assertInvalid(screen(false, "/docente/notas", null), "screenPattern");
        assertInvalid(screen(false, null, "Notas"), "screenName");
        assertThat(draftOf(screen(false, null, null)).screenPattern()).isNull();
        assertThat(draftOf(screen(true, "/docente/notas", "Notas")).screenPattern()).isEqualTo("/docente/notas");
    }

    @Test
    void screenPatternMustBeAnAbsolutePathWithoutQueryFragmentOrSpaces() {
        assertInvalid(screen(true, "docente/notas", "Notas"), "screenPattern");
        assertInvalid(screen(true, "/docente/notas?x=1", "Notas"), "screenPattern");
        assertInvalid(screen(true, "/docente/notas#a", "Notas"), "screenPattern");
        assertInvalid(screen(true, "/docente/mis notas", "Notas"), "screenPattern");
        assertInvalid(screen(true, "/" + "a".repeat(200), "Notas"), "screenPattern");
    }

    @Test
    void aboutScreenIsRequired() {
        assertInvalid(new SubmitFeedbackRequest("titulo", "detalle valido", "docente", null, null, null, null, null), "aboutScreen");
    }

    @Test
    void moreThanFiveRecentErrorsAreRejected() {
        FeedbackRecentError error = new FeedbackRecentError("2026-12-21T14:02:50Z", "screen", "ApiError", "m", 500, "C", "r");

        assertThat(draftOf(withErrors(List.of(error, error, error, error, error))).recentErrors()).hasSize(5);
        assertInvalid(withErrors(List.of(error, error, error, error, error, error)), "recentErrors");
    }

    @Test
    void recentErrorStatusMustBeAnHttpStatus() {
        assertInvalid(withErrors(List.of(new FeedbackRecentError(null, null, null, null, 99, null, null))), "recentErrors.status");
        assertInvalid(withErrors(List.of(new FeedbackRecentError(null, null, null, null, 600, null, null))), "recentErrors.status");
    }

    @Test
    void clientContextIsOptionalAndBoundedByField() {
        assertThat(draftOf(request("titulo", "detalle valido")).clientContext()).isNotNull();
        assertInvalid(withContext(new FeedbackClientContext("x".repeat(21), null, null, null, null, null, null)), "clientContext.viewport");
        assertInvalid(withContext(new FeedbackClientContext(null, 0, null, null, null, null, null)), "clientContext.dpr");
        assertInvalid(withContext(new FeedbackClientContext(null, 11, null, null, null, null, null)), "clientContext.dpr");
        assertInvalid(withContext(new FeedbackClientContext(null, null, null, null, null, "x".repeat(61), null)), "clientContext.browser");
    }

    @Test
    void fourthImageIsRejectedAndThreeAreAccepted() {
        assertThat(FeedbackSubmissionPolicy.requireValidDraft(request("titulo", "detalle valido"), TEACHER, List.of(1L, 1L, 1L))).isNotNull();
        assertThatThrownBy(() -> FeedbackSubmissionPolicy.requireValidDraft(request("titulo", "detalle valido"), TEACHER, List.of(1L, 1L, 1L, 1L)))
                .isInstanceOf(FeedbackTooManyAttachmentsException.class);
    }

    @Test
    void imageOfExactlyFiveMegabytesIsAcceptedAndOneByteMoreIsRejected() {
        assertThat(FeedbackSubmissionPolicy.requireValidDraft(request("titulo", "detalle valido"), TEACHER, List.of(5 * MB))).isNotNull();
        assertThatThrownBy(() -> FeedbackSubmissionPolicy.requireValidDraft(request("titulo", "detalle valido"), TEACHER, List.of(5 * MB + 1)))
                .isInstanceOf(FeedbackAttachmentTooLargeException.class);
    }

    @Test
    void totalOfExactlyTenMegabytesIsAcceptedAndOneByteMoreIsRejected() {
        assertThat(FeedbackSubmissionPolicy.requireValidDraft(request("titulo", "detalle valido"), TEACHER, List.of(5 * MB, 5 * MB))).isNotNull();
        assertThatThrownBy(() -> FeedbackSubmissionPolicy.requireValidDraft(request("titulo", "detalle valido"), TEACHER, List.of(4 * MB, 4 * MB, 2 * MB + 1)))
                .isInstanceOf(FeedbackAttachmentTooLargeException.class);
    }

    private static FeedbackDraft draftOf(SubmitFeedbackRequest request) {
        return FeedbackSubmissionPolicy.requireValidDraft(request, TEACHER, List.of());
    }

    private static void assertInvalid(SubmitFeedbackRequest request, String field) {
        assertThatThrownBy(() -> draftOf(request))
                .isInstanceOf(FeedbackInvalidException.class)
                .satisfies(exception -> assertThat(((FeedbackInvalidException) exception).details()).containsEntry("field", field));
    }

    private static SubmitFeedbackRequest request(String title, String detail) {
        return new SubmitFeedbackRequest(title, detail, "docente", false, null, null, null, null);
    }

    private static SubmitFeedbackRequest withRole(String role) {
        return new SubmitFeedbackRequest("titulo", "detalle valido", role, false, null, null, null, null);
    }

    private static SubmitFeedbackRequest screen(boolean aboutScreen, String pattern, String name) {
        return new SubmitFeedbackRequest("titulo", "detalle valido", "docente", aboutScreen, pattern, name, null, null);
    }

    private static SubmitFeedbackRequest withErrors(List<FeedbackRecentError> errors) {
        return new SubmitFeedbackRequest("titulo", "detalle valido", "docente", false, null, null, null, errors);
    }

    private static SubmitFeedbackRequest withContext(FeedbackClientContext context) {
        return new SubmitFeedbackRequest("titulo", "detalle valido", "docente", false, null, null, context, null);
    }
}

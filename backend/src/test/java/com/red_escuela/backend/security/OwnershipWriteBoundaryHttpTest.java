package com.red_escuela.backend.security;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.function.BiFunction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

class OwnershipWriteBoundaryHttpTest extends AuthorizationMatrixSupport {

    private static final long MISSING_ID = 999_999L;

    enum ForeignWrite {
        COURSE_UPFRONT_TERMS_ACCEPTANCE(HttpMethod.POST, OwnershipKind.INVOICE,
                (fixtures, id) -> "/me/invoices/" + id + "/course-upfront-terms",
                (fixtures, id) -> "{\"termsAccepted\":true,\"termsVersion\":\"v1\"}"),
        SECTION_ENROLLMENT_CREATION(HttpMethod.POST, OwnershipKind.PROGRAM_ENROLLMENT,
                (fixtures, id) -> "/me/section-enrollments",
                (fixtures, id) -> "{\"programEnrollmentId\":" + id + ",\"sectionId\":" + fixtures.closureSectionId() + "}"),
        SECTION_ENROLLMENT_WITHDRAWAL(HttpMethod.POST, OwnershipKind.SECTION_ENROLLMENT,
                (fixtures, id) -> "/me/section-enrollments/" + id + "/withdraw",
                (fixtures, id) -> null),
        EXAM_REGISTRATION_WITH_PROGRAM_ENROLLMENT(HttpMethod.POST, OwnershipKind.SECTION_ENROLLMENT,
                (fixtures, id) -> "/me/exam-board-registrations",
                (fixtures, id) -> "{\"examBoardId\":" + fixtures.examBoardId() + ",\"programSectionEnrollmentId\":" + id + "}"),
        EXAM_REGISTRATION_ELIGIBILITY(HttpMethod.GET, OwnershipKind.SECTION_ENROLLMENT,
                (fixtures, id) -> "/me/exam-boards/registration-eligibility?examBoardId=" + fixtures.examBoardId()
                        + "&programSectionEnrollmentId=" + id,
                (fixtures, id) -> null),
        GRADUATION_REQUEST_CREATION(HttpMethod.POST, OwnershipKind.PROGRAM_ENROLLMENT,
                (fixtures, id) -> "/me/program-enrollments/" + id + "/graduation-request",
                (fixtures, id) -> null),
        COURSE_EVALUATION_CONFIG_READ(HttpMethod.GET, OwnershipKind.COURSE_SECTION_INSTRUCTOR,
                (fixtures, id) -> "/me/course-section-evaluation-configs/" + id,
                (fixtures, id) -> null),
        COURSE_EVALUATION_CONFIG_DRAFT(HttpMethod.PUT, OwnershipKind.COURSE_SECTION_INSTRUCTOR,
                (fixtures, id) -> "/me/course-section-evaluation-configs/" + id,
                (fixtures, id) -> "{}"),
        COURSE_EVALUATION_CONFIG_SUBMISSION(HttpMethod.POST, OwnershipKind.COURSE_SECTION_INSTRUCTOR,
                (fixtures, id) -> "/me/course-section-evaluation-configs/" + id + "/submit",
                (fixtures, id) -> null);

        private final HttpMethod method;
        private final OwnershipKind kind;
        private final BiFunction<OwnershipFixtures, Long, String> uri;
        private final BiFunction<OwnershipFixtures, Long, String> body;

        ForeignWrite(HttpMethod method, OwnershipKind kind, BiFunction<OwnershipFixtures, Long, String> uri,
                     BiFunction<OwnershipFixtures, Long, String> body) {
            this.method = method;
            this.kind = kind;
            this.uri = uri;
            this.body = body;
        }
    }

    @ParameterizedTest
    @EnumSource(ForeignWrite.class)
    void anotherUserGetsTheSameNotFoundAsForAMissingResource(ForeignWrite write) throws Exception {
        String strangerToken = ownership.strangerTokenFor(write.kind);
        long existingId = ownership.resourceIdFor(write.kind);

        MockHttpServletResponse foreign = call(write, existingId, strangerToken);
        MockHttpServletResponse missing = call(write, MISSING_ID, strangerToken);

        assertThat(foreign.getStatus()).as(foreign.getContentAsString()).isEqualTo(404);
        assertThat(missing.getStatus()).as(missing.getContentAsString()).isEqualTo(404);
        assertThat(comparableBody(foreign, existingId)).isEqualTo(comparableBody(missing, MISSING_ID));
        assertThat(foreign.getContentType()).isEqualTo(missing.getContentType());
    }

    private MockHttpServletResponse call(ForeignWrite write, long id, String token) throws Exception {
        var builder = request(write.method, write.uri.apply(ownership, id)).header("Authorization", "Bearer " + token);
        String body = write.body.apply(ownership, id);
        if (body != null) {
            builder.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mockMvc.perform(builder).andReturn().getResponse();
    }

    private String comparableBody(MockHttpServletResponse response, long requestedId) throws Exception {
        return response.getContentAsString()
                .replaceAll("\"requestId\":\"[^\"]*\"", "")
                .replaceAll("\\b" + requestedId + "\\b", "ID");
    }
}

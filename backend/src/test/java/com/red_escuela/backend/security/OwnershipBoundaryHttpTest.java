package com.red_escuela.backend.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockMultipartFile;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

class OwnershipBoundaryHttpTest extends AuthorizationMatrixSupport {

    private static final long MISSING_ID = 999_999L;

    enum Resource {
        CLOSURE_SHEET("/program-sections/%d/closure-sheet"),
        CLOSURE_EXPORT("/commission-closures/%d/export?format=xlsx"),
        EXAM_BOARD("/exam-boards/%d"),
        EXAM_BOARD_REGISTRATIONS("/exam-boards/%d/registrations");

        private final String template;

        Resource(String template) {
            this.template = template;
        }

        String uri(long id) {
            return template.formatted(id);
        }
    }

    enum StudentResource {
        INVOICE_MP_PREFERENCE(HttpMethod.POST, "/me/invoices/%d/mp-preference", OwnershipKind.INVOICE),
        INVOICE_PRICE_BREAKDOWN(HttpMethod.GET, "/me/invoices/%d/price-breakdown", OwnershipKind.INVOICE),
        NOTIFICATION_READ(HttpMethod.POST, "/me/notifications/%d/read", OwnershipKind.NOTIFICATION),
        SESSION_REVOKE(HttpMethod.DELETE, "/me/sessions/%d", OwnershipKind.SESSION),
        ANNOUNCEMENT_READ(HttpMethod.POST, "/me/announcements/%d/read", OwnershipKind.ANNOUNCEMENT_RECIPIENT),
        COURSE_ENROLLMENT_INVOICES(HttpMethod.GET, "/me/course-enrollments/%d/invoices", OwnershipKind.COURSE_ENROLLMENT),
        PROGRAM_ENROLLMENT_INVOICES(HttpMethod.GET, "/me/program-enrollments/%d/invoices", OwnershipKind.PROGRAM_ENROLLMENT),
        SECTION_ENROLLMENT_ATTENDANCE(HttpMethod.GET, "/me/section-enrollments/%d/attendance", OwnershipKind.SECTION_ENROLLMENT),
        SECTION_ENROLLMENT_ATTENDANCE_RISK(HttpMethod.GET, "/me/section-enrollments/%d/attendance/risk", OwnershipKind.SECTION_ENROLLMENT),
        SECTION_ENROLLMENT_GRADE_ITEMS(HttpMethod.GET, "/me/section-enrollments/%d/grade-items", OwnershipKind.SECTION_ENROLLMENT),
        SECTION_ENROLLMENT_EVALUATION_DATES(HttpMethod.GET, "/me/section-enrollments/%d/evaluation-dates", OwnershipKind.SECTION_ENROLLMENT),
        SECTION_ENROLLMENT_GRADE_PROJECTION(HttpMethod.GET, "/me/section-enrollments/%d/grade-projection", OwnershipKind.SECTION_ENROLLMENT),
        COURSE_SECTION_ENROLLMENT_DETAIL(HttpMethod.GET, "/me/course-section-enrollments/%d", OwnershipKind.COURSE_SECTION_ENROLLMENT),
        COURSE_SECTION_ENROLLMENT_ATTENDANCE(HttpMethod.GET, "/me/course-section-enrollments/%d/attendance", OwnershipKind.COURSE_SECTION_ENROLLMENT),
        COURSE_SECTION_ENROLLMENT_ATTENDANCE_RISK(HttpMethod.GET, "/me/course-section-enrollments/%d/attendance/risk", OwnershipKind.COURSE_SECTION_ENROLLMENT),
        COURSE_SECTION_ENROLLMENT_GRADE_ITEMS(HttpMethod.GET, "/me/course-section-enrollments/%d/grade-items", OwnershipKind.COURSE_SECTION_ENROLLMENT),
        COURSE_SECTION_ENROLLMENT_EVALUATION_DATES(HttpMethod.GET, "/me/course-section-enrollments/%d/evaluation-dates", OwnershipKind.COURSE_SECTION_ENROLLMENT),
        COURSE_ENROLLMENT_DETAIL(HttpMethod.GET, "/me/course-enrollments/%d", OwnershipKind.COURSE_ENROLLMENT),
        COURSE_ENROLLMENT_WITHDRAWAL_REQUESTS(HttpMethod.GET, "/me/course-enrollments/%d/withdrawal-requests", OwnershipKind.COURSE_ENROLLMENT),
        INVOICE_COURSE_UPFRONT_TERMS(HttpMethod.GET, "/me/invoices/%d/course-upfront-terms", OwnershipKind.INVOICE),
        PROGRAM_ENROLLMENT_PROGRESS(HttpMethod.GET, "/me/program-enrollments/%d/progress", OwnershipKind.PROGRAM_ENROLLMENT),
        PROGRAM_ENROLLMENT_CURRICULUM_PROGRESS(HttpMethod.GET, "/me/program-enrollments/%d/progress/subjects", OwnershipKind.PROGRAM_ENROLLMENT),
        PROGRAM_ENROLLMENT_GRADUATION_PROJECTION(HttpMethod.GET, "/me/program-enrollments/%d/progress/projection", OwnershipKind.PROGRAM_ENROLLMENT),
        PROGRAM_ENROLLMENT_EQUIVALENCES(HttpMethod.GET, "/me/program-enrollments/%d/equivalences", OwnershipKind.PROGRAM_ENROLLMENT),
        PROGRAM_ENROLLMENT_INTERMEDIATE_TITLES(HttpMethod.GET, "/me/program-enrollments/%d/intermediate-titles", OwnershipKind.PROGRAM_ENROLLMENT),
        PROGRAM_ENROLLMENT_GRADUATION_REQUEST(HttpMethod.GET, "/me/program-enrollments/%d/graduation-request", OwnershipKind.PROGRAM_ENROLLMENT),
        PROGRAM_ENROLLMENT_ENROLLMENT_FEE_STATUS(HttpMethod.GET, "/me/program-enrollments/%d/enrollment-fee-status", OwnershipKind.PROGRAM_ENROLLMENT),
        PROGRAM_ENROLLMENT_ANNUAL_UPFRONT_QUOTE(HttpMethod.GET, "/me/program-enrollments/%d/annual-upfront/quote", OwnershipKind.PROGRAM_ENROLLMENT),
        PROGRAM_ENROLLMENT_ANNUAL_UPFRONT_REQUESTS(HttpMethod.GET, "/me/program-enrollments/%d/annual-upfront-requests", OwnershipKind.PROGRAM_ENROLLMENT),
        PROGRAM_ENROLLMENT_ADVANCE_FEE(HttpMethod.POST, "/me/program-enrollments/%d/advance-enrollment-fee", OwnershipKind.PROGRAM_ENROLLMENT);

        private final HttpMethod method;
        private final String template;
        private final OwnershipKind kind;

        StudentResource(HttpMethod method, String template, OwnershipKind kind) {
            this.method = method;
            this.template = template;
            this.kind = kind;
        }
    }

    static Stream<StudentResource> studentResources() {
        return Stream.of(StudentResource.values());
    }

    static Stream<StudentResource> studentReadResources() {
        return studentResources().filter(resource -> resource.method == HttpMethod.GET);
    }

    static Stream<Resource> resources() {
        return Stream.of(Resource.values());
    }

    private long existingIdOf(Resource resource) {
        return switch (resource) {
            case CLOSURE_SHEET -> ownership.closureSectionId();
            case CLOSURE_EXPORT -> ownership.closureId();
            case EXAM_BOARD, EXAM_BOARD_REGISTRATIONS -> ownership.examBoardId();
        };
    }

    private MockHttpServletResponse call(Resource resource, long id, String token) throws Exception {
        return mockMvc.perform(get(resource.uri(id)).header("Authorization", "Bearer " + token)).andReturn().getResponse();
    }

    private String strangerTeacherToken() {
        return ownership.strangerTokenFor(OwnershipKind.SECTION_INSTRUCTOR);
    }

    private void assertNotFoundWithoutCodeOrBody(MockHttpServletResponse response) throws Exception {
        assertThat(response.getStatus()).isEqualTo(404);
        assertThat(response.getContentAsString()).doesNotContain("code");
        assertThat(response.getContentAsString()).isEmpty();
    }

    @ParameterizedTest
    @MethodSource("studentResources")
    void foreignResourceLooksIdenticalToMissingOneForStudent(StudentResource resource) throws Exception {
        String strangerToken = ownership.strangerTokenFor(resource.kind);
        long existingId = ownership.resourceIdFor(resource.kind);
        MockHttpServletResponse foreign = mockMvc.perform(request(resource.method, resource.template.formatted(existingId))
                .header("Authorization", "Bearer " + strangerToken)).andReturn().getResponse();
        MockHttpServletResponse missing = mockMvc.perform(request(resource.method, resource.template.formatted(MISSING_ID))
                .header("Authorization", "Bearer " + strangerToken)).andReturn().getResponse();

        assertThat(foreign.getStatus()).isEqualTo(404);
        assertThat(missing.getStatus()).isEqualTo(404);
        assertThat(comparableBody(foreign, existingId)).isEqualTo(comparableBody(missing, MISSING_ID));
        assertThat(foreign.getContentType()).isEqualTo(missing.getContentType());
    }

    @ParameterizedTest
    @MethodSource("studentReadResources")
    void owningStudentIsNotTurnedAwayFromOwnResource(StudentResource resource) throws Exception {
        MockHttpServletResponse own = mockMvc.perform(request(resource.method,
                        resource.template.formatted(ownership.resourceIdFor(resource.kind)))
                .header("Authorization", "Bearer " + ownership.ownerTokenFor(resource.kind))).andReturn().getResponse();

        assertThat(own.getStatus()).isNotIn(401, 403, 404);
    }

    private String comparableBody(MockHttpServletResponse response, long requestedId) throws Exception {
        return response.getContentAsString()
                .replaceAll("\"requestId\":\"[^\"]*\"", "")
                .replaceAll("\\b" + requestedId + "\\b", "ID");
    }

    @ParameterizedTest
    @MethodSource("resources")
    void foreignResourceLooksIdenticalToMissingOneForTeacher(Resource resource) throws Exception {
        MockHttpServletResponse foreign = call(resource, existingIdOf(resource), strangerTeacherToken());
        MockHttpServletResponse missing = call(resource, MISSING_ID, strangerTeacherToken());

        assertNotFoundWithoutCodeOrBody(foreign);
        assertNotFoundWithoutCodeOrBody(missing);
        assertThat(foreign.getContentType()).isEqualTo(missing.getContentType());
    }

    @ParameterizedTest
    @MethodSource("resources")
    void teacherWithStudentRoleWithoutMembershipGetsTheSameNotFound(Resource resource) throws Exception {
        MockHttpServletResponse foreign = call(resource, existingIdOf(resource), ownership.teacherStudentToken());
        MockHttpServletResponse missing = call(resource, MISSING_ID, ownership.teacherStudentToken());

        assertNotFoundWithoutCodeOrBody(foreign);
        assertNotFoundWithoutCodeOrBody(missing);
    }

    @ParameterizedTest
    @MethodSource("resources")
    void teacherWithDirectorRoleKeepsStaffViewOfForeignResource(Resource resource) throws Exception {
        MockHttpServletResponse response = call(resource, existingIdOf(resource), ownership.teacherDirectorToken());

        assertThat(response.getStatus()).isEqualTo(200);
    }

    @ParameterizedTest
    @MethodSource("resources")
    void owningTeacherStillReadsOwnResource(Resource resource) throws Exception {
        MockHttpServletResponse response = call(resource, existingIdOf(resource),
                ownership.ownerTokenFor(OwnershipKind.SECTION_INSTRUCTOR));

        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    void owningTeacherConfirmsRealClosureWith204() throws Exception {
        int status = mockMvc.perform(post("/program-sections/{id}/closure/confirm", ownership.closureConfirmSectionId())
                .header("Authorization", "Bearer " + ownership.ownerTokenFor(OwnershipKind.SECTION_INSTRUCTOR)))
                .andReturn().getResponse().getStatus();

        assertThat(status).isEqualTo(204);
    }

    @Test
    void strangerTeacherCannotConfirmRealClosure() throws Exception {
        int status = mockMvc.perform(post("/program-sections/{id}/closure/confirm", ownership.closureConfirmSectionId())
                .header("Authorization", "Bearer " + strangerTeacherToken()))
                .andReturn().getResponse().getStatus();

        assertThat(status).isEqualTo(404);
    }

    @Test
    void owningTeacherRecordsObservationOnRealClosureWith204() throws Exception {
        int status = observationStatus(ownership.ownerTokenFor(OwnershipKind.SECTION_INSTRUCTOR));

        assertThat(status).isEqualTo(204);
    }

    @Test
    void strangerTeacherCannotRecordObservationOnRealClosure() throws Exception {
        int status = observationStatus(strangerTeacherToken());

        assertThat(status).isEqualTo(404);
    }

    private int observationStatus(String token) throws Exception {
        return mockMvc.perform(put("/program-sections/{id}/closure/students/{enrollmentId}/observation",
                        ownership.closureObservationSectionId(), ownership.closureObservationEnrollmentId())
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"observation\":\"Observacion de prueba\"}"))
                .andReturn().getResponse().getStatus();
    }

    @Test
    void strangerTeacherCannotDeleteAnnouncementOfAnotherSection() throws Exception {
        long announcementId = ownership.resourceIdFor(OwnershipKind.ANNOUNCEMENT_INSTRUCTOR);

        MockHttpServletResponse foreign = mockMvc.perform(delete("/announcements/{id}", announcementId)
                .header("Authorization", "Bearer " + strangerTeacherToken())).andReturn().getResponse();
        MockHttpServletResponse missing = mockMvc.perform(delete("/announcements/{id}", MISSING_ID)
                .header("Authorization", "Bearer " + strangerTeacherToken())).andReturn().getResponse();

        assertThat(foreign.getStatus()).isEqualTo(404);
        assertThat(foreign.getContentAsString()).isEqualTo(missing.getContentAsString());
        MockHttpServletResponse stillThere = mockMvc.perform(get("/announcements/{id}/recipients", announcementId)
                .header("Authorization", "Bearer " + ownership.ownerTokenFor(OwnershipKind.ANNOUNCEMENT_INSTRUCTOR)))
                .andReturn().getResponse();
        assertThat(stillThere.getStatus()).isEqualTo(200);
    }

    @Test
    void studentOwnerAndSectionInstructorCannotUseStaffJustifyOnRealAttendance() throws Exception {
        long attendanceId = ownership.resourceIdFor(OwnershipKind.ATTENDANCE_STUDENT);

        int studentStatus = staffJustifyStatus(attendanceId, ownership.ownerTokenFor(OwnershipKind.ATTENDANCE_STUDENT));
        int instructorStatus = staffJustifyStatus(attendanceId, ownership.ownerTokenFor(OwnershipKind.ATTENDANCE_SECTION_INSTRUCTOR));

        assertThat(studentStatus).isEqualTo(403);
        assertThat(instructorStatus).isEqualTo(403);
    }

    @Test
    void strangerStudentGetsNotFoundOnSelfServiceJustifyOfAForeignAttendanceSameAsMissing() throws Exception {
        long attendanceId = ownership.resourceIdFor(OwnershipKind.ATTENDANCE_STUDENT);
        String strangerToken = ownership.strangerTokenFor(OwnershipKind.ATTENDANCE_STUDENT);

        MockHttpServletResponse foreign = selfServiceJustify(attendanceId, strangerToken);
        MockHttpServletResponse missing = selfServiceJustify(MISSING_ID, strangerToken);

        assertThat(foreign.getStatus()).isEqualTo(404);
        assertThat(missing.getStatus()).isEqualTo(404);
        assertThat(foreign.getContentAsString().replaceAll("\"requestId\":\"[^\"]*\"", ""))
                .isEqualTo(missing.getContentAsString().replaceAll("\"requestId\":\"[^\"]*\"", ""));
    }

    private MockHttpServletResponse selfServiceJustify(long attendanceId, String token) throws Exception {
        MockMultipartFile proof = new MockMultipartFile("comprobante", "proof.pdf", "application/pdf", "%PDF-1.4 proof".getBytes());
        return mockMvc.perform(multipart("/me/attendance/{id}/justify", attendanceId).file(proof)
                .header("Authorization", "Bearer " + token)).andReturn().getResponse();
    }

    private int staffJustifyStatus(long attendanceId, String token) throws Exception {
        return mockMvc.perform(post("/attendance/{id}/justify", attendanceId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"Motivo suficiente\"}"))
                .andReturn().getResponse().getStatus();
    }

    @Test
    void multiRoleTeacherWithoutMembershipIsDeniedWhileTeacherDirectorIsNot() throws Exception {
        MockHttpServletResponse withStudentRole = call(Resource.CLOSURE_EXPORT, ownership.closureId(), ownership.teacherStudentToken());
        MockHttpServletResponse withDirectorRole = call(Resource.CLOSURE_EXPORT, ownership.closureId(), ownership.teacherDirectorToken());

        assertThat(withStudentRole.getStatus()).isEqualTo(404);
        assertThat(withDirectorRole.getStatus()).isEqualTo(200);
    }
}

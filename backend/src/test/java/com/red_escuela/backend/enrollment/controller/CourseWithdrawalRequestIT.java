package com.red_escuela.backend.enrollment.controller;

import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.billing.note.service.AbstractCreditNoteIT;
import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.repository.CourseEnrollmentRepository;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.testsupport.TermFixtures;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CourseWithdrawalRequestIT extends AbstractCreditNoteIT {

    private static final String STAFF_REASON = "{\"reason\":\"Cambio de horario laboral\"}";

    @Autowired
    private CourseEnrollmentRepository courseEnrollmentRepository;

    private record Enrolled(Long enrollmentId, Long courseId, String token) {
    }

    private Enrolled enrolledStudent() {
        return enrolledStudent(EnrollmentStatus.ENROLLED);
    }

    private Enrolled enrolledStudent(EnrollmentStatus enrollmentStatus) {
        Long studentId = newStudentId();
        return inTransaction(() -> {
            Term term = TermFixtures.newTerm();
            term.setDescription("Baja " + System.nanoTime());
            term.setStatus(StatusType.ACTIVE);
            entityManager.persist(term);
            Course course = new Course();
            course.setTerm(term);
            course.setName("Curso pedido " + System.nanoTime());
            course.setIsActive(StatusType.ACTIVE);
            entityManager.persist(course);
            CourseEnrollment enrollment = new CourseEnrollment();
            enrollment.setStudent(studentRepository.findById(studentId).orElseThrow());
            enrollment.setCourse(course);
            enrollment.setStatus(enrollmentStatus);
            enrollment.setEnrollmentDate(LocalDateTime.now().minusDays(30));
            Long enrollmentId = courseEnrollmentRepository.save(enrollment).getId();
            Person person = studentRepository.findById(studentId).orElseThrow().getPerson();
            person.getRoles().add(roleRepository.findByName("ALUMNO").orElseThrow());
            return new Enrolled(enrollmentId, course.getId(), jwtService.generateAccessToken(person));
        });
    }

    private org.springframework.test.web.servlet.ResultActions send(MockHttpServletRequestBuilder request, String token, String body) throws Exception {
        request.header("Authorization", "Bearer " + token);
        if (body != null) {
            request.contentType(APPLICATION_JSON).content(body);
        }
        return mockMvc.perform(request);
    }

    private Long requestWithdrawal(Enrolled enrolled) throws Exception {
        send(post("/me/course-enrollments/" + enrolled.enrollmentId() + "/withdrawal-requests"), enrolled.token(), "{\"reason\":\"Me mudo\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"));
        return jdbc.queryForObject("select id from course_withdrawal_request where course_enrollment_id = ? and status = 'PENDING'",
                Long.class, enrolled.enrollmentId());
    }

    private String enrollmentStatusOf(Enrolled enrolled) {
        return jdbc.queryForObject("select status from course_enrollment where id = ?", String.class, enrolled.enrollmentId());
    }

    private String requestStatusOf(Long requestId) {
        return jdbc.queryForObject("select status from course_withdrawal_request where id = ?", String.class, requestId);
    }

    @Test
    void requestingKeepsTheStudentEnrolledAndAllowsOnlyOnePendingRequest() throws Exception {
        Enrolled enrolled = enrolledStudent();

        Long requestId = requestWithdrawal(enrolled);

        assertThat(enrollmentStatusOf(enrolled)).isEqualTo("ENROLLED");
        send(post("/me/course-enrollments/" + enrolled.enrollmentId() + "/withdrawal-requests"), enrolled.token(), "{}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("COURSE_WITHDRAWAL_ALREADY_REQUESTED"));
        send(get("/course-withdrawal-requests?courseId=" + enrolled.courseId()), newStaff("PRECEPTOR").token(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(requestId));
    }

    @Test
    void confirmingWithdrawsTheEnrollmentOnlyOnce() throws Exception {
        Enrolled enrolled = enrolledStudent();
        Long requestId = requestWithdrawal(enrolled);
        Staff staff = newStaff("ADMINISTRATIVO");

        send(post("/course-withdrawal-requests/" + requestId + "/confirm"), staff.token(), STAFF_REASON).andExpect(status().isNoContent());

        assertThat(enrollmentStatusOf(enrolled)).isEqualTo("WITHDRAWN");
        assertThat(requestStatusOf(requestId)).isEqualTo("CONFIRMED");
        send(post("/course-withdrawal-requests/" + requestId + "/confirm"), staff.token(), STAFF_REASON)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("COURSE_WITHDRAWAL_REQUEST_ALREADY_RESOLVED"));
        send(get("/course-withdrawal-requests/history"), staff.token(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(requestId));
    }

    private LocalDate backdateRequest(Long requestId) {
        LocalDateTime requestedAt = LocalDateTime.now().minusDays(10);
        jdbc.update("update course_withdrawal_request set requested_at = ? where id = ?", Timestamp.valueOf(requestedAt), requestId);
        return requestedAt.toLocalDate();
    }

    private LocalDate withdrawalDateOf(Enrolled enrolled) {
        return jdbc.queryForObject("select withdrawal_effective_date from course_enrollment where id = ?", LocalDate.class, enrolled.enrollmentId());
    }

    @Test
    @Tag("D-310")
    void confirmingWithdrawsAsOfTheDayTheStudentAskedForIt() throws Exception {
        Enrolled enrolled = enrolledStudent();
        Long requestId = requestWithdrawal(enrolled);
        LocalDate requestedOn = backdateRequest(requestId);

        send(post("/course-withdrawal-requests/" + requestId + "/confirm"), newStaff("ADMINISTRATIVO").token(), STAFF_REASON)
                .andExpect(status().isNoContent());

        assertThat(withdrawalDateOf(enrolled)).isEqualTo(requestedOn);
    }

    @Test
    @Tag("D-310")
    void aDirectStaffWithdrawalWithAPendingRequestKeepsTheRequestDate() throws Exception {
        Enrolled enrolled = enrolledStudent();
        LocalDate requestedOn = backdateRequest(requestWithdrawal(enrolled));

        send(post("/course-enrollments/" + enrolled.enrollmentId() + "/withdraw"), newStaff("ADMINISTRATIVO").token(), STAFF_REASON)
                .andExpect(status().isNoContent());

        assertThat(withdrawalDateOf(enrolled)).isEqualTo(requestedOn);
    }

    @Test
    void aDirectStaffWithdrawalResolvesThePendingRequest() throws Exception {
        Enrolled enrolled = enrolledStudent();
        Long requestId = requestWithdrawal(enrolled);
        Staff staff = newStaff("ADMINISTRATIVO");

        send(post("/course-enrollments/" + enrolled.enrollmentId() + "/withdraw"), staff.token(), STAFF_REASON)
                .andExpect(status().isNoContent());

        assertThat(requestStatusOf(requestId)).isEqualTo("CONFIRMED");
        send(post("/course-withdrawal-requests/" + requestId + "/reject"), staff.token(), "{\"reason\":\"Tarde\"}")
                .andExpect(status().isConflict());
    }

    @Test
    void rejectingRequiresAReasonAndKeepsTheStudentEnrolled() throws Exception {
        Enrolled enrolled = enrolledStudent();
        Long requestId = requestWithdrawal(enrolled);
        Staff staff = newStaff("ADMINISTRATIVO");

        send(post("/course-withdrawal-requests/" + requestId + "/reject"), staff.token(), "{\"reason\":\" \"}")
                .andExpect(status().isBadRequest());
        send(post("/course-withdrawal-requests/" + requestId + "/reject"), staff.token(), "{\"reason\":\"Pasá por administración\"}")
                .andExpect(status().isNoContent());

        assertThat(enrollmentStatusOf(enrolled)).isEqualTo("ENROLLED");
        send(get("/me/course-enrollments/" + enrolled.enrollmentId() + "/withdrawal-requests"), enrolled.token(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("REJECTED"))
                .andExpect(jsonPath("$[0].rejectionReason").value("Pasá por administración"));
    }

    @Test
    void theStudentCanCancelOnlyTheirOwnPendingRequest() throws Exception {
        Enrolled enrolled = enrolledStudent();
        Enrolled other = enrolledStudent();
        Long requestId = requestWithdrawal(enrolled);

        send(post("/me/course-withdrawal-requests/" + requestId + "/cancel"), other.token(), null).andExpect(status().isNotFound());
        send(post("/me/course-enrollments/" + enrolled.enrollmentId() + "/withdrawal-requests"), other.token(), "{}")
                .andExpect(status().isNotFound());
        send(post("/me/course-withdrawal-requests/" + requestId + "/cancel"), enrolled.token(), null).andExpect(status().isNoContent());
        send(post("/me/course-withdrawal-requests/" + requestId + "/cancel"), enrolled.token(), null).andExpect(status().isConflict());

        assertThat(requestStatusOf(requestId)).isEqualTo("CANCELLED");
    }

    @Test
    void aWaitlistedEnrollmentCannotRequestTheWithdrawal() throws Exception {
        Enrolled enrolled = enrolledStudent(EnrollmentStatus.WAITLISTED);

        send(post("/me/course-enrollments/" + enrolled.enrollmentId() + "/withdrawal-requests"), enrolled.token(), "{}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("COURSE_WITHDRAWAL_NOT_REQUESTABLE"));
    }

    @Test
    void confirmingWithoutTheWithdrawPermissionIsForbidden() throws Exception {
        Enrolled enrolled = enrolledStudent();
        Long requestId = requestWithdrawal(enrolled);

        send(post("/course-withdrawal-requests/" + requestId + "/confirm"), newStaff("PRECEPTOR").token(), STAFF_REASON)
                .andExpect(status().isForbidden());

        assertThat(requestStatusOf(requestId)).isEqualTo("PENDING");
    }

    @Test
    void concurrentRequestsLeaveASinglePendingOne() throws Exception {
        Enrolled enrolled = enrolledStudent();
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(4);
        List<Future<Integer>> outcomes = new ArrayList<>();
        for (int attempt = 0; attempt < 4; attempt++) {
            outcomes.add(executor.submit(() -> {
                start.await();
                return send(post("/me/course-enrollments/" + enrolled.enrollmentId() + "/withdrawal-requests"), enrolled.token(), "{}")
                        .andReturn().getResponse().getStatus();
            }));
        }
        start.countDown();
        List<Integer> statuses = new ArrayList<>();
        for (Future<Integer> outcome : outcomes) {
            statuses.add(outcome.get(30, TimeUnit.SECONDS));
        }
        executor.shutdown();

        assertThat(statuses).containsExactlyInAnyOrder(201, 409, 409, 409);
    }
}

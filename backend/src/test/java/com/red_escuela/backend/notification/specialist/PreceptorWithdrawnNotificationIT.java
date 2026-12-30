package com.red_escuela.backend.notification.specialist;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.events.OrphanedPreceptorAssignment;
import com.red_escuela.backend.identity.events.PreceptorTargetKind;
import com.red_escuela.backend.identity.entity.AuthProvider;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.PreceptorAssignment;
import com.red_escuela.backend.identity.events.PreceptorWithdrawnEvent;
import com.red_escuela.backend.identity.repository.PreceptorAssignmentRepository;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.identity.usecase.staff.WithdrawStaffUseCase;
import com.red_escuela.backend.notification.entity.Notification;
import com.red_escuela.backend.notification.entity.NotificationType;
import com.red_escuela.backend.notification.repository.NotificationRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.testsupport.SlowTest;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.util.List;

import static com.red_escuela.backend.testsupport.AsyncNotifications.awaitAsserted;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@ActiveProfiles("test")
@SlowTest(reason = "Waits for asynchronous notification listeners after a committed preceptor withdrawal")
class PreceptorWithdrawnNotificationIT extends AbstractIntegrationTest {

    @Autowired
    private EntityManager entityManager;
    @Autowired
    private TransactionTemplate transactionTemplate;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private NotificationRepository notificationRepository;
    @Autowired
    private PreceptorAssignmentRepository preceptorAssignmentRepository;
    @Autowired
    private WithdrawStaffUseCase withdrawStaffUseCase;
    @Autowired
    private ApplicationEventPublisher eventPublisher;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Person actor;
    private Person director;
    private Person subdirector;
    private Person administrative;
    private Person inactiveAdministrative;
    private Person preceptor;
    private Person teacher;
    private Person bystander;

    @BeforeEach
    void persistPeople() {
        long suffix = System.nanoTime();
        transactionTemplate.executeWithoutResult(status -> {
            actor = persistPerson("wda" + suffix, "ADMINISTRATIVO", StatusType.ACTIVE);
            director = persistPerson("wdd" + suffix, "DIRECTOR", StatusType.ACTIVE);
            subdirector = persistPerson("wds" + suffix, "SUBDIRECTOR", StatusType.ACTIVE);
            administrative = persistPerson("wdm" + suffix, "ADMINISTRATIVO", StatusType.ACTIVE);
            inactiveAdministrative = persistPerson("wdi" + suffix, "ADMINISTRATIVO", StatusType.INACTIVE);
            preceptor = persistPerson("wdp" + suffix, "PRECEPTOR", StatusType.ACTIVE);
            teacher = persistPerson("wdt" + suffix, "DOCENTE", StatusType.ACTIVE);
            bystander = persistPerson("wdb" + suffix, "ALUMNO", StatusType.ACTIVE);
        });
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(actor.getId().toString(), null, actor.getRoles().stream()
                .map(role -> "ROLE_" + role.getName())
                .toArray(String[]::new)));
    }

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void withdrawingAPreceptorWithAssignmentsKeepsThemAndNotifiesActiveDirectorsAndAdministrativesOnce() {
        List<Long> courseIds = persistCourses(2);
        courseIds.forEach(courseId -> assign(preceptor, courseId));
        long rowsBefore = assignmentRows();

        withdrawStaffUseCase.withdraw(preceptor.getId());

        awaitAsserted(() -> {
            assertThat(withdrawalNotificationsOf(director)).singleElement().satisfies(this::mentionsThePreceptorAndTwoAssignments);
            assertThat(withdrawalNotificationsOf(subdirector)).hasSize(1);
            assertThat(withdrawalNotificationsOf(administrative)).hasSize(1);
            assertThat(withdrawalNotificationsOf(actor)).hasSize(1);
        });
        assertThat(withdrawalNotificationsOf(inactiveAdministrative)).isEmpty();
        assertThat(withdrawalNotificationsOf(preceptor)).isEmpty();
        assertThat(withdrawalNotificationsOf(bystander)).isEmpty();
        assertThat(assignmentRows()).isEqualTo(rowsBefore);
        assertThat(jdbcTemplate.queryForObject("select count(*) from preceptor_assignment where person_id = ?", Integer.class, preceptor.getId())).isEqualTo(2);
    }

    @Test
    void withdrawingAPreceptorWithoutAssignmentsNotifiesNobody() {
        withdrawStaffUseCase.withdraw(preceptor.getId());

        await().pollDelay(Duration.ofSeconds(2)).atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> {
                    assertThat(withdrawalNotificationsOf(director)).isEmpty();
                    assertThat(withdrawalNotificationsOf(administrative)).isEmpty();
                });
    }

    @Test
    void withdrawingATeacherNotifiesNobody() {
        withdrawStaffUseCase.withdraw(teacher.getId());

        await().pollDelay(Duration.ofSeconds(2)).atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> assertThat(withdrawalNotificationsOf(director)).isEmpty());
    }

    @Test
    void republishingTheSameWithdrawalEventNotifiesOnce() {
        PreceptorWithdrawnEvent event = PreceptorWithdrawnEvent.of(preceptor.getId(), "Marta Gomez",
                List.of(new OrphanedPreceptorAssignment(1L, preceptor.getId(), PreceptorTargetKind.COURSE, 77L)));

        publishCommitted(event);
        awaitAsserted(() -> assertThat(withdrawalNotificationsOf(director)).hasSize(1));
        publishCommitted(event);

        await().pollDelay(Duration.ofSeconds(2)).atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> assertThat(withdrawalNotificationsOf(director)).hasSize(1));
    }

    private void mentionsThePreceptorAndTwoAssignments(Notification notification) {
        assertThat(notification.getMessage()).contains(preceptor.getName()).contains("2 asignaciones");
    }

    private long assignmentRows() {
        return preceptorAssignmentRepository.count();
    }

    private void publishCommitted(Object event) {
        transactionTemplate.executeWithoutResult(status -> eventPublisher.publishEvent(event));
    }

    private List<Notification> withdrawalNotificationsOf(Person person) {
        return notificationRepository.findByRecipientIdOrderByCreatedAtDesc(person.getId()).stream()
                .filter(notification -> notification.getType() == NotificationType.PRECEPTOR_WITHDRAWN).toList();
    }

    private List<Long> persistCourses(int count) {
        return transactionTemplate.execute(status -> {
            CycleTestFixtures fixtures = new CycleTestFixtures(entityManager);
            Term term = fixtures.term(2040 + (int) (System.nanoTime() % 50));
            return java.util.stream.IntStream.range(0, count).mapToObj(index -> {
                Course course = new Course();
                course.setName("Curso baja " + System.nanoTime() + "-" + index);
                course.setTerm(term);
                course.setIsActive(StatusType.ACTIVE);
                entityManager.persist(course);
                entityManager.flush();
                return course.getId();
            }).toList();
        });
    }

    private void assign(Person person, Long courseId) {
        transactionTemplate.executeWithoutResult(status -> preceptorAssignmentRepository.save(
                PreceptorAssignment.builder().personId(person.getId()).courseId(courseId).createdBy(actor.getId()).build()));
    }

    private Person persistPerson(String username, String roleName, StatusType status) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setName("Baja");
        person.setLastname(username);
        person.setUsername(username);
        person.setDni(username);
        person.setEmail(username + "@example.com");
        person.setPassword("not-used");
        person.setAuthProvider(AuthProvider.LOCAL);
        person.setAddress(address);
        person.setStatus(status);
        person.getRoles().add(roleRepository.findByName(roleName).orElseThrow());
        entityManager.persist(person);
        entityManager.flush();
        return person;
    }
}

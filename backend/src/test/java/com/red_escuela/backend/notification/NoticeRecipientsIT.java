package com.red_escuela.backend.notification;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.api.PersonRecipientFinder;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.notification.broadcast.audience.exception.InvalidSegmentCriterionException;
import com.red_escuela.backend.notification.broadcast.audience.specialist.StaffRoleSegmentStrategy;
import com.red_escuela.backend.notification.domain.ActivePermissionRecipient;
import com.red_escuela.backend.notification.domain.NotificationRecipient;
import com.red_escuela.backend.notification.domain.NotificationTopic;
import com.red_escuela.backend.shared.permission.PermissionSnapshotCache;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class NoticeRecipientsIT extends AbstractIntegrationTest {

    private static final String DIRECTOR = "DIRECTOR";
    private static final String SUBDIRECTOR = "SUBDIRECTOR";
    private static final String ADMINISTRATIVO = "ADMINISTRATIVO";
    private static final String PRECEPTOR = "PRECEPTOR";
    private static final String NEW_ROLE = "COORDINADOR";

    private static final Map<NotificationTopic, Set<String>> ROLES_BY_TOPIC = Map.ofEntries(
            Map.entry(NotificationTopic.DIRECTOR_APPROVALS, Set.of(DIRECTOR)),
            Map.entry(NotificationTopic.EVALUATION_CONFIG_SUPERVISION, Set.of(DIRECTOR, ADMINISTRATIVO, SUBDIRECTOR)),
            Map.entry(NotificationTopic.BILLING_CONFIGURATION_SUPERVISION, Set.of(DIRECTOR, ADMINISTRATIVO, SUBDIRECTOR)),
            Map.entry(NotificationTopic.DISCOUNT_SUPERVISION, Set.of(DIRECTOR)),
            Map.entry(NotificationTopic.PAYMENT_PROOF_SECRETARIAT, Set.of(ADMINISTRATIVO)),
            Map.entry(NotificationTopic.GRADUATION_SUPERVISION, Set.of(ADMINISTRATIVO, SUBDIRECTOR, DIRECTOR)),
            Map.entry(NotificationTopic.ENROLLMENT_SECRETARIAT, Set.of(ADMINISTRATIVO, SUBDIRECTOR, PRECEPTOR)),
            Map.entry(NotificationTopic.COLLECTION_SUPERVISION, Set.of(DIRECTOR, ADMINISTRATIVO, SUBDIRECTOR)),
            Map.entry(NotificationTopic.PAYMENT_REVERSAL_SUPERVISION, Set.of(DIRECTOR, ADMINISTRATIVO, SUBDIRECTOR)),
            Map.entry(NotificationTopic.BILLING_RUN_SUPERVISION, Set.of(DIRECTOR, ADMINISTRATIVO, SUBDIRECTOR)),
            Map.entry(NotificationTopic.HOLIDAY_CALENDAR_ADMINISTRATION, Set.of(ADMINISTRATIVO, SUBDIRECTOR)),
            Map.entry(NotificationTopic.CLOSURE_SECRETARIAT, Set.of(ADMINISTRATIVO, SUBDIRECTOR)),
            Map.entry(NotificationTopic.TERM_CLOSURE_SUPERVISION, Set.of(DIRECTOR, ADMINISTRATIVO, SUBDIRECTOR)),
            Map.entry(NotificationTopic.CERTIFICATE_EXCEPTION_SECRETARIAT, Set.of(ADMINISTRATIVO, SUBDIRECTOR)),
            Map.entry(NotificationTopic.GRADE_PUBLICATION_AUTHORIZATION, Set.of(DIRECTOR, SUBDIRECTOR)),
            Map.entry(NotificationTopic.PLAN_TRANSITION_SUPERVISION, Set.of(DIRECTOR, ADMINISTRATIVO)));

    @Autowired
    private PersonRecipientFinder finder;
    @Autowired
    private StaffRoleSegmentStrategy staffRoleSegment;
    @Autowired
    private PermissionSnapshotCache permissionSnapshotCache;
    @Autowired
    private JdbcTemplate jdbc;

    private final Map<Long, String> roleByPersonId = new HashMap<>();

    @BeforeEach
    void seedOnePersonPerRole() {
        jdbc.queryForList("select name from role", String.class).forEach(role -> insertPerson(role, "ACTIVE"));
        permissionSnapshotCache.invalidate();
    }

    @AfterEach
    void forgetCachedPermissions() {
        permissionSnapshotCache.invalidate();
    }

    @ParameterizedTest
    @EnumSource(NotificationTopic.class)
    void givenSeededRoles_whenResolvingATopic_thenTheRecipientRolesAreTheSameAsBefore(NotificationTopic topic) {
        assertThat(rolesReachedBy(topic)).isEqualTo(ROLES_BY_TOPIC.get(topic));
    }

    @Test
    void givenPreceptorTopics_whenResolving_thenOnlyActiveHoldersOfTheOriginalRolesReceive() {
        Long inactiveDirector = insertPerson(DIRECTOR, "INACTIVE");

        assertThat(rolesReachedBy(new ActivePermissionRecipient("notice.preceptor_withdrawn")))
                .containsExactlyInAnyOrder(DIRECTOR, ADMINISTRATIVO, SUBDIRECTOR);
        assertThat(rolesReachedBy(new ActivePermissionRecipient("notice.preceptor_coverage_expired")))
                .containsExactlyInAnyOrder(DIRECTOR, ADMINISTRATIVO);
        assertThat(new ActivePermissionRecipient("notice.preceptor_withdrawn").resolve(finder))
                .extracting(Person::getId).doesNotContain(inactiveDirector);
    }

    @Test
    void givenANewRoleHoldingTheNoticePermission_whenResolvingTheTopic_thenItReceives() {
        insertRole(NEW_ROLE);
        insertPerson(NEW_ROLE, "ACTIVE");
        jdbc.update("insert into role_permission (role, permission_id) select ?, id from permission where code = 'notice.closure_secretariat'", NEW_ROLE);
        permissionSnapshotCache.invalidate();

        assertThat(rolesReachedBy(NotificationTopic.CLOSURE_SECRETARIAT))
                .containsExactlyInAnyOrder(ADMINISTRATIVO, SUBDIRECTOR, NEW_ROLE);
        assertThat(rolesReachedBy(NotificationTopic.ENROLLMENT_SECRETARIAT)).doesNotContain(NEW_ROLE);
    }

    @Test
    void givenANewStaffRole_whenResolvingTheStaffSegment_thenItIsAccepted() {
        insertRole(NEW_ROLE);
        Long personId = insertPerson(NEW_ROLE, "ACTIVE");

        assertThat(staffRoleSegment.resolvePersonIds(NEW_ROLE)).containsExactly(personId);
        assertThatThrownBy(() -> staffRoleSegment.resolvePersonIds("ALUMNO"))
                .isInstanceOf(InvalidSegmentCriterionException.class);
    }

    private Set<String> rolesReachedBy(NotificationRecipient recipient) {
        List<Person> persons = recipient.resolve(finder);
        return persons.stream()
                .map(person -> roleByPersonId.get(person.getId()))
                .filter(role -> role != null)
                .collect(Collectors.toSet());
    }

    private void insertRole(String name) {
        jdbc.update("insert into role (name, label, staff) values (?, ?, true)", name, name);
    }

    private Long insertPerson(String role, String status) {
        String username = "notice-it." + role + "." + roleByPersonId.size();
        jdbc.update("insert into address default values");
        Long addressId = jdbc.queryForObject("select max(id) from address", Long.class);
        jdbc.update("insert into person (username, email, status, address_id) values (?, ?, ?, ?)",
                username, username + "@example.test", status, addressId);
        Long personId = jdbc.queryForObject("select id from person where username = ?", Long.class, username);
        jdbc.update("insert into person_role (person_id, role_id) select ?, id from role where name = ?", personId, role);
        roleByPersonId.put(personId, role);
        return personId;
    }
}

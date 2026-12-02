package com.red_escuela.backend.announcement;

import static org.assertj.core.api.Assertions.assertThat;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.announcement.entity.Announcement;
import com.red_escuela.backend.announcement.entity.AnnouncementCategory;
import com.red_escuela.backend.announcement.entity.AnnouncementRecipient;
import com.red_escuela.backend.announcement.entity.AnnouncementStatus;
import com.red_escuela.backend.announcement.entity.AudienceSpec;
import com.red_escuela.backend.announcement.specialist.AnnouncementRecipientReader;
import com.red_escuela.backend.announcement.specialist.AnnouncementRecipientReader.RecipientSummary;
import com.red_escuela.backend.announcement.dto.RecipientPageQuery;
import com.red_escuela.backend.announcement.specialist.RecipientSummaryPage;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@ActiveProfiles("test")
class AnnouncementRecipientPageIT extends AbstractIntegrationTest {

    private static final List<String> SURNAMES = List.of("Echeverria", "Alvarez", "Dominguez", "Benitez", "Cabrera");

    @Autowired
    private EntityManager entityManager;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private TransactionTemplate transactionTemplate;
    @Autowired
    private AnnouncementRecipientReader recipientReader;

    private final Map<Person, String> fileByPerson = new HashMap<>();
    private Long announcementId;
    private Long otherAnnouncementId;

    private Student student(CycleTestFixtures fixtures, Institution institution, String lastname, String file) {
        Person person = fixtures.person();
        person.setName("Lucia");
        person.setLastname(lastname);
        fileByPerson.put(person, file);
        Student student = new Student();
        student.setPerson(person);
        student.setInstitution(institution);
        student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
        entityManager.persist(student);
        return student;
    }

    private Announcement announcement(CycleTestFixtures fixtures, SubjectSection section) {
        Announcement announcement = Announcement.builder()
                .subjectSection(section)
                .createdBy(fixtures.person())
                .title("Aviso")
                .body("Cuerpo")
                .category(AnnouncementCategory.REMINDER)
                .audienceSpec(AudienceSpec.wholeSection())
                .audienceLabel("Toda la comision")
                .status(AnnouncementStatus.SENT)
                .sentAt(LocalDateTime.now())
                .createdAt(LocalDateTime.now())
                .build();
        entityManager.persist(announcement);
        return announcement;
    }

    @BeforeEach
    void seedFiveRecipientsAndOneForeignRecipient() {
        transactionTemplate.executeWithoutResult(status -> {
            CycleTestFixtures fixtures = new CycleTestFixtures(entityManager);
            var term = fixtures.term(2100 + (int) (System.nanoTime() % 800));
            var cycle = fixtures.programCycle(fixtures.program(), term, AcademicOfferingCycleStatus.APPROVED);
            SubjectSection section = fixtures.section(fixtures.subject(), term, StatusType.ACTIVE, cycle);
            Institution institution = new Institution();
            institution.setName("Instituto de prueba");
            entityManager.persist(institution);
            Announcement announcement = announcement(fixtures, section);
            Announcement otherAnnouncement = announcement(fixtures, section);
            int sequence = 0;
            for (String surname : SURNAMES) {
                Student student = student(fixtures, institution, surname, "LEG-" + sequence++);
                entityManager.persist(AnnouncementRecipient.builder().announcement(announcement).student(student).build());
            }
            Student foreign = student(fixtures, institution, "Aaron", "LEG-99");
            entityManager.persist(AnnouncementRecipient.builder().announcement(otherAnnouncement).student(foreign).build());
            entityManager.flush();
            announcementId = announcement.getId();
            otherAnnouncementId = otherAnnouncement.getId();
        });
        fileByPerson.forEach((person, file) -> jdbcTemplate.update("update person set file = ? where id = ?", file, person.getId()));
    }

    private RecipientSummaryPage listPage(Long announcementId, RecipientPageQuery query) {
        return recipientReader.listRecipients(announcementId, query.likePattern(), query.toPageable());
    }

    private static List<String> surnamesOf(RecipientSummaryPage page) {
        return page.items().stream().map(RecipientSummary::fullName).map(name -> name.substring("Lucia ".length())).toList();
    }

    @Test
    void firstPageHoldsOnlyTheRequestedAmountSortedByNameAndReportsTheTotal() {
        RecipientSummaryPage page = listPage(announcementId, RecipientPageQuery.of(null, 0, 2));

        assertThat(surnamesOf(page)).containsExactly("Alvarez", "Benitez");
        assertThat(page.totalElements()).isEqualTo(5);
    }

    @Test
    void secondPageContinuesWhereTheFirstOneEnded() {
        RecipientSummaryPage page = listPage(announcementId, RecipientPageQuery.of(null, 1, 2));

        assertThat(surnamesOf(page)).containsExactly("Cabrera", "Dominguez");
    }

    @Test
    void pageBeyondTheLastOneIsEmptyButKeepsTheTotal() {
        RecipientSummaryPage page = listPage(announcementId, RecipientPageQuery.of(null, 9, 2));

        assertThat(page.items()).isEmpty();
        assertThat(page.totalElements()).isEqualTo(5);
    }

    @Test
    void missingPageAndSizeReturnTheWholeSortedList() {
        RecipientSummaryPage page = listPage(announcementId, RecipientPageQuery.of(null, null, null));

        assertThat(surnamesOf(page)).containsExactly("Alvarez", "Benitez", "Cabrera", "Dominguez", "Echeverria");
        assertThat(page.totalElements()).isEqualTo(5);
    }

    @Test
    void searchByNameIsCaseInsensitiveAndCountsOnlyTheMatches() {
        RecipientSummaryPage page = listPage(announcementId, RecipientPageQuery.of("  DOMING ", 0, 10));

        assertThat(surnamesOf(page)).containsExactly("Dominguez");
        assertThat(page.totalElements()).isEqualTo(1);
    }

    @Test
    void searchByFileFindsTheRecipient() {
        RecipientSummaryPage page = listPage(announcementId, RecipientPageQuery.of("leg-3", 0, 10));

        assertThat(surnamesOf(page)).containsExactly("Benitez");
    }

    @Test
    void searchTreatsWildcardCharactersAsLiteralText() {
        assertThat(listPage(announcementId, RecipientPageQuery.of("%", 0, 10)).items()).isEmpty();
        assertThat(listPage(announcementId, RecipientPageQuery.of("_", 0, 10)).items()).isEmpty();
    }

    @Test
    void recipientsOfAnotherAnnouncementNeverAppear() {
        RecipientSummaryPage page = listPage(otherAnnouncementId, RecipientPageQuery.of(null, 0, 10));

        assertThat(surnamesOf(page)).containsExactly("Aaron");
        assertThat(page.totalElements()).isEqualTo(1);
    }

    @Test
    void missingPageAndSizeReturnEveryRecipientBeyondTheDefaultPageSizeSameAsPagingThroughAll() {
        int total = RecipientPageQuery.DEFAULT_SIZE + 57;
        Long bigAnnouncementId = seedRecipients(total);

        RecipientSummaryPage all = listPage(bigAnnouncementId, RecipientPageQuery.of(null, null, null));

        List<RecipientSummary> pagedThroughAll = new java.util.ArrayList<>();
        for (int page = 0; pagedThroughAll.size() < total; page++) {
            pagedThroughAll.addAll(listPage(bigAnnouncementId, RecipientPageQuery.of(null, page, 50)).items());
        }
        assertThat(all.totalElements()).isEqualTo(total);
        assertThat(all.items()).hasSize(total);
        assertThat(all.items()).extracting(RecipientSummary::studentId)
                .containsExactlyElementsOf(pagedThroughAll.stream().map(RecipientSummary::studentId).toList());
        assertThat(all.items()).extracting(RecipientSummary::studentId).doesNotHaveDuplicates();
    }

    private Long seedRecipients(int total) {
        return transactionTemplate.execute(status -> {
            CycleTestFixtures fixtures = new CycleTestFixtures(entityManager);
            var term = fixtures.term(2100 + (int) (System.nanoTime() % 800));
            var cycle = fixtures.programCycle(fixtures.program(), term, AcademicOfferingCycleStatus.APPROVED);
            SubjectSection section = fixtures.section(fixtures.subject(), term, StatusType.ACTIVE, cycle);
            Institution institution = new Institution();
            institution.setName("Instituto grande");
            entityManager.persist(institution);
            Announcement big = announcement(fixtures, section);
            for (int index = 0; index < total; index++) {
                Student student = student(fixtures, institution, "Apellido" + String.format("%04d", index), "BIG-" + index);
                entityManager.persist(AnnouncementRecipient.builder().announcement(big).student(student).build());
            }
            entityManager.flush();
            return big.getId();
        });
    }
}

package com.red_escuela.backend.identity.coverage;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.domain.CohortIntake;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.CourseSubject;
import com.red_escuela.backend.academicstructure.entity.CourseSubjectSection;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramCohort;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.billing.entity.ProgramYearBillingTemplate;
import com.red_escuela.backend.billing.planning.TestTemplateTerms;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.PreceptorAssignment;
import com.red_escuela.backend.identity.repository.PreceptorAssignmentRepository;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;

import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;

public class PreceptorCoverageFixtures {

    private static final AtomicInteger SEQUENCE = new AtomicInteger();

    private final EntityManager entityManager;
    private final RoleRepository roleRepository;
    private final PreceptorAssignmentRepository assignments;
    private final CycleTestFixtures cycleFixtures;
    private final Term term;
    private Person actor;
    private Program program;

    public PreceptorCoverageFixtures(EntityManager entityManager, RoleRepository roleRepository,
                                     PreceptorAssignmentRepository assignments) {
        this.entityManager = entityManager;
        this.roleRepository = roleRepository;
        this.assignments = assignments;
        this.cycleFixtures = new CycleTestFixtures(entityManager);
        this.term = cycleFixtures.term(2060 + (int) (System.nanoTime() % 30));
        this.actor = person("DIRECTOR");
    }

    public Person person(String roleName) {
        String key = "pc" + System.nanoTime() + SEQUENCE.incrementAndGet();
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setName("Persona");
        person.setLastname(key);
        person.setUsername(key);
        person.setEmail(key + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        person.getRoles().add(roleRepository.findByName(roleName).orElseThrow());
        entityManager.persist(person);
        entityManager.flush();
        return person;
    }

    public Person inactivePreceptor() {
        Person person = person("PRECEPTOR");
        person.setStatus(StatusType.INACTIVE);
        entityManager.flush();
        return person;
    }

    public SubjectSection subjectSection() {
        SubjectSection section = cycleFixtures.section(cycleFixtures.subject(), term, StatusType.ACTIVE, null);
        entityManager.flush();
        return section;
    }

    public CourseSubjectSection courseSection() {
        Course course = new Course();
        course.setName("Curso " + System.nanoTime());
        course.setTerm(term);
        course.setIsActive(StatusType.ACTIVE);
        entityManager.persist(course);
        CourseSubject module = new CourseSubject();
        module.setCourse(course);
        module.setName("Modulo");
        entityManager.persist(module);
        CourseSubjectSection section = new CourseSubjectSection();
        section.setName("Comision " + System.nanoTime());
        section.setCourseSubject(module);
        section.setTerm(term);
        section.setCapacity(20);
        section.setStatus(StatusType.ACTIVE);
        entityManager.persist(section);
        entityManager.flush();
        return section;
    }

    public ProgramCohort cohort() {
        if (program == null) {
            program = cycleFixtures.program();
        }
        ProgramYearBillingTemplate template = new ProgramYearBillingTemplate();
        template.setProgram(program);
        template.setTerm(term);
        TestTemplateTerms.setRecurringFeeInvoicesCount(template, 10);
        template.setCreatedByPersonId(actor.getId());
        entityManager.persist(template);
        TestTemplateTerms.publish(entityManager, template);
        ProgramCohort cohort = new ProgramCohort();
        cohort.setTemplateId(template.getId());
        cohort.setProgramId(program.getId());
        cohort.setTermId(term.getId());
        cohort.setIntake(CohortIntake.SECOND);
        cohort.setAdmissionStart(LocalDate.now().minusDays(30));
        cohort.setAdmissionEnd(LocalDate.now().plusDays(30));
        cohort.setCursadaStart(LocalDate.now());
        cohort.setCreatedBy(actor);
        entityManager.persist(cohort);
        entityManager.flush();
        return cohort;
    }

    public PreceptorAssignment assignToSubjectSection(Person preceptor, SubjectSection section) {
        return save(PreceptorAssignment.builder().personId(preceptor.getId()).subjectSectionId(section.getId()));
    }

    public PreceptorAssignment assignToCourseSection(Person preceptor, CourseSubjectSection section) {
        return save(PreceptorAssignment.builder().personId(preceptor.getId()).courseSectionId(section.getId()));
    }

    public PreceptorAssignment assignToCohort(Person preceptor, ProgramCohort cohort) {
        return save(PreceptorAssignment.builder().personId(preceptor.getId()).programCohortId(cohort.getId()));
    }

    public Person actor() {
        return actor;
    }

    private PreceptorAssignment save(PreceptorAssignment.PreceptorAssignmentBuilder builder) {
        PreceptorAssignment saved = assignments.saveAndFlush(builder.createdBy(actor.getId()).build());
        return saved;
    }
}

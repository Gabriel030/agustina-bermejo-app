package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.identity.exception.InstitutionNotFoundException;
import com.red_escuela.backend.identity.exception.PersonNotFoundException;
import com.red_escuela.backend.identity.repository.InstitutionRepository;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.StudentRepository;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class PersonProspectProvisioner {

    private final PersonRepository personRepository;
    private final StudentRepository studentRepository;
    private final InstitutionRepository institutionRepository;

    public PersonProspectProvisioner(PersonRepository personRepository, StudentRepository studentRepository,
                                     InstitutionRepository institutionRepository) {
        this.personRepository = personRepository;
        this.studentRepository = studentRepository;
        this.institutionRepository = institutionRepository;
    }

    @Transactional
    public StudentOnboardingSummary findOrCreate(Long personId, Long registeredByPersonId) {
        Person person = personRepository.findByIdForUpdate(personId).orElseThrow(() -> new PersonNotFoundException(personId));
        return studentRepository.findByPerson_Id(personId)
                .map(StudentOnboardingSummary::of)
                .orElseGet(() -> StudentOnboardingSummary.of(studentRepository.saveAndFlush(newProspect(person, registeredByPersonId))));
    }

    private Student newProspect(Person person, Long registeredByPersonId) {
        Institution institution = institutionRepository.findAll().stream().findFirst()
                .orElseThrow(InstitutionNotFoundException::new);
        Student student = new Student();
        student.setPerson(person);
        student.setInstitution(institution);
        student.setOnboardingStatus(StudentOnboardingStatus.PROSPECTO);
        student.setRegisteredAt(ApplicationTime.now());
        student.setRegisteredByPersonId(registeredByPersonId);
        return student;
    }
}

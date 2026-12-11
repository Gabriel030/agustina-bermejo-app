package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.repository.StudentRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.export.ExportPage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

@Component
@Transactional(readOnly = true)
public class StudentExportReader {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final StudentRepository studentRepository;
    private final StudentPageReader pageReader;

    public StudentExportReader(StudentRepository studentRepository, StudentPageReader pageReader) {
        this.studentRepository = studentRepository;
        this.pageReader = pageReader;
    }

    public static List<String> headers(boolean includePersonalData) {
        List<String> headers = new ArrayList<>(List.of("Apellido", "Nombre", "Correo", "Estado", "Estado de alta",
                "Correo verificado", "Fecha de alta"));
        if (includePersonalData) {
            headers.addAll(List.of("DNI", "Usuario", "Teléfono", "Fecha de nacimiento", "Domicilio"));
        }
        return headers;
    }

    public ExportPage readPage(StatusType status, String onboardingStatus, String search, String cohort,
                               boolean withoutCohort, int page, int size, boolean includePersonalData) {
        Page<Student> students = studentRepository.findAll(pageReader.specificationOf(status, onboardingStatus, search, cohort, withoutCohort),
                PageRequest.of(page, size, Sort.by("person.lastname", "person.name").and(Sort.by("id"))));
        List<List<String>> rows = students.getContent().stream().map(student -> rowOf(student, includePersonalData)).toList();
        return new ExportPage(rows, students.getTotalElements());
    }

    private static List<String> rowOf(Student student, boolean includePersonalData) {
        Person person = student.getPerson();
        List<String> row = new ArrayList<>(List.of(
                orEmpty(person.getLastname()), orEmpty(person.getName()),
                orEmpty(person.emailValue()), statusLabel(person.getStatus()), onboardingLabel(student),
                Boolean.TRUE.equals(person.getEmailVerified()) ? "Sí" : "No",
                student.getRegisteredAt() == null ? "" : student.getRegisteredAt().format(DATE)));
        if (includePersonalData) {
            row.add(orEmpty(person.getDni()));
            row.add(orEmpty(person.getUsername()));
            row.add(orEmpty(person.getPhoneNumber()));
            row.add(person.getBirthDate() == null ? "" : person.getBirthDate().format(DATE));
            row.add(addressOf(person.getAddress()));
        }
        return row;
    }

    private static String statusLabel(StatusType status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case ACTIVE -> "Activo";
            case INACTIVE -> "Inactivo";
            case DELETED -> "Eliminado";
        };
    }

    private static String onboardingLabel(Student student) {
        return switch (student.getOnboardingStatus()) {
            case PROSPECTO -> "Interesado";
            case CONFIRMADO -> "Confirmado";
        };
    }

    private static String addressOf(Address address) {
        if (address == null) {
            return "";
        }
        String street = Stream.of(address.getStreet(), address.getNumber(), address.getFloor())
                .filter(part -> part != null && !part.isBlank()).reduce((left, right) -> left + " " + right).orElse("");
        return Stream.of(street, address.getCity(), address.getState(), address.getPostalCode(), address.getCountry())
                .filter(part -> part != null && !part.isBlank()).reduce((left, right) -> left + ", " + right).orElse("");
    }

    private static String orEmpty(String value) {
        return value == null ? "" : value;
    }
}

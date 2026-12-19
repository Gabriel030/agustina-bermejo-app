package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.dto.InformativeSessionRegistrantResponse;
import com.red_escuela.backend.enrollment.dto.InformativeSessionRegistrantsExport;
import com.red_escuela.backend.enrollment.entity.InformativeSessionRegistration;
import com.red_escuela.backend.enrollment.repository.InformativeSessionRegistrationRepository;
import com.red_escuela.backend.identity.api.PersonContactFinder;
import com.red_escuela.backend.identity.api.PersonContactSummary;
import com.red_escuela.backend.shared.export.FormulaNeutralizer;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class InformativeSessionRegistrantReader {

    private static final String BOM = "\uFEFF";
    private static final String HEADER = "nombre,email,fechaInscripcion";
    private static final DateTimeFormatter FILE_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final InformativeSessionFinder informativeSessionFinder;
    private final InformativeSessionRegistrationRepository registrationRepository;
    private final PersonContactFinder personContactFinder;

    public InformativeSessionRegistrantReader(InformativeSessionFinder informativeSessionFinder,
                                              InformativeSessionRegistrationRepository registrationRepository,
                                              PersonContactFinder personContactFinder) {
        this.informativeSessionFinder = informativeSessionFinder;
        this.registrationRepository = registrationRepository;
        this.personContactFinder = personContactFinder;
    }

    public List<InformativeSessionRegistrantResponse> list(Long sessionId) {
        informativeSessionFinder.findOrThrow(sessionId);
        List<InformativeSessionRegistration> registrations = registrationRepository.findBySessionIdOrderByCreatedAtAscIdAsc(sessionId);
        Map<Long, PersonContactSummary> contacts = personContactFinder.findContactSummariesByPersonIdIn(
                registrations.stream().map(InformativeSessionRegistration::getPersonId).toList());
        return registrations.stream().map(registration -> toResponse(registration, contacts.get(registration.getPersonId()))).toList();
    }

    public InformativeSessionRegistrantsExport export(Long sessionId) {
        StringBuilder csv = new StringBuilder(BOM).append(HEADER).append("\r\n");
        list(sessionId).forEach(registrant -> csv.append(cell(registrant.displayName())).append(',')
                .append(cell(registrant.email())).append(',').append(registrant.registeredAt()).append("\r\n"));
        String filename = "inscriptos-reunion-" + sessionId + "-" + ApplicationTime.today().format(FILE_DATE) + ".csv";
        return new InformativeSessionRegistrantsExport(filename, csv.toString().getBytes(StandardCharsets.UTF_8));
    }

    private InformativeSessionRegistrantResponse toResponse(InformativeSessionRegistration registration, PersonContactSummary contact) {
        return new InformativeSessionRegistrantResponse(contact == null ? "" : contact.displayName(),
                contact == null || contact.email() == null ? "" : contact.email(), registration.getCreatedAt());
    }

    private String cell(String value) {
        return "\"" + FormulaNeutralizer.neutralize(value).replace("\"", "\"\"") + "\"";
    }
}

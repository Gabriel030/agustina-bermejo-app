package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.dto.InformativeSessionRegistrantResponse;
import com.red_escuela.backend.enrollment.dto.InformativeSessionRegistrantsExport;
import com.red_escuela.backend.enrollment.entity.InformativeSessionRegistration;
import com.red_escuela.backend.enrollment.entity.ProspectFollowUp;
import com.red_escuela.backend.enrollment.entity.ProspectStage;
import com.red_escuela.backend.enrollment.repository.InformativeSessionRegistrationRepository;
import com.red_escuela.backend.enrollment.repository.ProspectFollowUpRepository;
import com.red_escuela.backend.identity.api.PersonContactFinder;
import com.red_escuela.backend.identity.api.PersonContactSummary;
import com.red_escuela.backend.identity.api.StudentFinder;
import com.red_escuela.backend.shared.export.FormulaNeutralizer;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class InformativeSessionRegistrantReader {

    private static final String BOM = "\uFEFF";
    private static final String HEADER = "nombre,email,fechaInscripcion";
    private static final DateTimeFormatter FILE_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final InformativeSessionFinder informativeSessionFinder;
    private final InformativeSessionRegistrationRepository registrationRepository;
    private final PersonContactFinder personContactFinder;
    private final StudentFinder studentFinder;
    private final RegistrantEmailResendCooldown resendCooldown;
    private final ProspectFollowUpRepository followUpRepository;

    public InformativeSessionRegistrantReader(InformativeSessionFinder informativeSessionFinder,
                                              InformativeSessionRegistrationRepository registrationRepository,
                                              PersonContactFinder personContactFinder,
                                              StudentFinder studentFinder,
                                              RegistrantEmailResendCooldown resendCooldown,
                                              ProspectFollowUpRepository followUpRepository) {
        this.informativeSessionFinder = informativeSessionFinder;
        this.registrationRepository = registrationRepository;
        this.personContactFinder = personContactFinder;
        this.studentFinder = studentFinder;
        this.resendCooldown = resendCooldown;
        this.followUpRepository = followUpRepository;
    }

    public List<InformativeSessionRegistrantResponse> list(Long sessionId) {
        informativeSessionFinder.findOrThrow(sessionId);
        List<InformativeSessionRegistration> registrations = registrationRepository.findBySessionIdOrderByCreatedAtAscIdAsc(sessionId);
        Map<Long, PersonContactSummary> contacts = personContactFinder.findContactSummariesByPersonIdIn(
                registrations.stream().map(InformativeSessionRegistration::getPersonId).toList());
        Set<Long> prospectPersonIds = findPersonIdsInFunnel(
                registrations.stream().map(InformativeSessionRegistration::getPersonId).toList());
        Map<Long, LocalDateTime> pendingResends = resendCooldown.pendingByPersonId(
                registrations.stream().map(InformativeSessionRegistration::getPersonId).toList());
        return registrations.stream()
                .map(registration -> toResponse(registration, contacts.get(registration.getPersonId()), pendingResends,
                        prospectPersonIds.contains(registration.getPersonId())))
                .toList();
    }

    private Set<Long> findPersonIdsInFunnel(Collection<Long> personIds) {
        Set<Long> personIdsInFunnel = new HashSet<>(studentFinder.findProspectIdsByPersonIds(personIds).keySet());
        Map<Long, Long> studentIdsByPersonId = studentFinder.findStudentIdsByPersonIds(personIds);
        Set<Long> keptStudentIds = followUpRepository.findByStudentIdIn(studentIdsByPersonId.values()).stream()
                .filter(followUp -> ProspectStage.KEPT_AFTER_CONFIRMATION.contains(followUp.getStage()))
                .map(ProspectFollowUp::getStudentId)
                .collect(Collectors.toSet());
        studentIdsByPersonId.forEach((personId, studentId) -> {
            if (keptStudentIds.contains(studentId)) {
                personIdsInFunnel.add(personId);
            }
        });
        return personIdsInFunnel;
    }

    public InformativeSessionRegistrantsExport export(Long sessionId) {
        StringBuilder csv = new StringBuilder(BOM).append(HEADER).append("\r\n");
        list(sessionId).forEach(registrant -> csv.append(cell(registrant.displayName())).append(',')
                .append(cell(registrant.email())).append(',').append(registrant.registeredAt()).append("\r\n"));
        String filename = "inscriptos-reunion-" + sessionId + "-" + ApplicationTime.today().format(FILE_DATE) + ".csv";
        return new InformativeSessionRegistrantsExport(filename, csv.toString().getBytes(StandardCharsets.UTF_8));
    }

    private InformativeSessionRegistrantResponse toResponse(InformativeSessionRegistration registration, PersonContactSummary contact,
                                                            Map<Long, LocalDateTime> pendingResends, boolean prospect) {
        boolean emailVerified = contact == null || contact.emailVerified();
        return new InformativeSessionRegistrantResponse(registration.getId(), contact == null ? "" : contact.displayName(),
                contact == null || contact.email() == null ? "" : contact.email(), registration.getCreatedAt(), emailVerified,
                registration.hasAttended(), prospect,
                emailVerified ? null : pendingResends.get(registration.getPersonId()));
    }

    private String cell(String value) {
        return "\"" + FormulaNeutralizer.neutralize(value).replace("\"", "\"\"") + "\"";
    }
}

package com.red_escuela.backend.graduation.certificate.regular.specialist;

import com.red_escuela.backend.attendance.api.ControlledPresenceFinder;
import com.red_escuela.backend.attendance.api.ControlledPresenceView;
import com.red_escuela.backend.enrollment.api.ActiveSectionEnrollmentFinder;
import com.red_escuela.backend.graduation.certificate.regular.entity.RegularCertificateRequest;
import com.red_escuela.backend.graduation.certificate.regular.entity.RegularityKind;
import com.red_escuela.backend.shared.domain.Percentage;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Component
public class RequestedAttendanceReader {

    private final ActiveSectionEnrollmentFinder activeSectionEnrollmentFinder;
    private final ControlledPresenceFinder controlledPresenceFinder;

    public RequestedAttendanceReader(ActiveSectionEnrollmentFinder activeSectionEnrollmentFinder,
                                     ControlledPresenceFinder controlledPresenceFinder) {
        this.activeSectionEnrollmentFinder = activeSectionEnrollmentFinder;
        this.controlledPresenceFinder = controlledPresenceFinder;
    }

    public Map<String, Percentage> presenceOf(List<RegularCertificateRequest> requests) {
        Map<String, Percentage> presenceByRequestedEnrollment = new HashMap<>();
        Map<Long, List<Long>> programSections = activeSectionEnrollmentFinder.activeProgramSectionEnrollmentIdsByEnrollment(
                enrollmentIdsOf(requests, RegularityKind.PROGRAM));
        Map<Long, ControlledPresenceView> programPresence = controlledPresenceFinder.ofProgramSectionEnrollments(
                flattened(programSections.values()));
        addPresence(presenceByRequestedEnrollment, RegularityKind.PROGRAM, programSections, programPresence);
        Map<Long, List<Long>> courseSections = activeSectionEnrollmentFinder.activeCourseSectionEnrollmentIdsByEnrollment(
                enrollmentIdsOf(requests, RegularityKind.COURSE));
        Map<Long, ControlledPresenceView> coursePresence = controlledPresenceFinder.ofCourseSectionEnrollments(
                flattened(courseSections.values()));
        addPresence(presenceByRequestedEnrollment, RegularityKind.COURSE, courseSections, coursePresence);
        return presenceByRequestedEnrollment;
    }

    private void addPresence(Map<String, Percentage> target, RegularityKind kind, Map<Long, List<Long>> sectionsByEnrollment,
                             Map<Long, ControlledPresenceView> presenceBySection) {
        sectionsByEnrollment.forEach((enrollmentId, sectionEnrollmentIds) ->
                presencePercentOf(sectionEnrollmentIds, presenceBySection)
                        .ifPresent(percentage -> target.put(kind + ":" + enrollmentId, percentage)));
    }

    private Optional<Percentage> presencePercentOf(List<Long> sectionEnrollmentIds, Map<Long, ControlledPresenceView> presenceBySection) {
        List<ControlledPresenceView> controlled = sectionEnrollmentIds.stream()
                .map(presenceBySection::get)
                .filter(Objects::nonNull)
                .toList();
        long held = controlled.stream().mapToLong(ControlledPresenceView::classesHeld).sum();
        long present = controlled.stream().mapToLong(ControlledPresenceView::presentClasses).sum();
        return Percentage.ratio(present, held);
    }

    private List<Long> enrollmentIdsOf(List<RegularCertificateRequest> requests, RegularityKind kind) {
        return requests.stream().filter(request -> request.getKind() == kind).map(RegularCertificateRequest::enrollmentId)
                .distinct().toList();
    }

    private List<Long> flattened(Collection<List<Long>> idLists) {
        return idLists.stream().flatMap(List::stream).toList();
    }
}

package com.red_escuela.backend.billing.mirror.service;

import com.red_escuela.backend.billing.mirror.domain.MirrorExternalPayer;
import com.red_escuela.backend.billing.mirror.dto.MirrorExternalPayerMarkResponse;
import com.red_escuela.backend.billing.mirror.exception.MirrorPayerNotFoundException;
import com.red_escuela.backend.billing.mirror.repository.MirrorExternalPayerRepository;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentFinder;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.identity.api.PersonNameFinder;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class MirrorExternalPayerAssembler {

    private final MirrorExternalPayerRepository repository;
    private final ProgramEnrollmentFinder programEnrollmentFinder;
    private final PersonNameFinder personNameFinder;

    public MirrorExternalPayerAssembler(MirrorExternalPayerRepository repository, ProgramEnrollmentFinder programEnrollmentFinder,
            PersonNameFinder personNameFinder) {
        this.repository = repository;
        this.programEnrollmentFinder = programEnrollmentFinder;
        this.personNameFinder = personNameFinder;
    }

    @Transactional(readOnly = true)
    public List<MirrorExternalPayerMarkResponse> assembleAll(Long studentId) {
        return assemble(studentId, repository.findByStudentIdOrderByMarkedAtDescIdDesc(studentId));
    }

    @Transactional(readOnly = true)
    public MirrorExternalPayerMarkResponse assembleOne(Long studentId, Long markId) {
        MirrorExternalPayer payer = repository.findById(markId).filter(found -> found.getStudentId().equals(studentId))
                .orElseThrow(() -> new MirrorPayerNotFoundException(markId));
        return assemble(studentId, List.of(payer)).get(0);
    }

    private List<MirrorExternalPayerMarkResponse> assemble(Long studentId, List<MirrorExternalPayer> payers) {
        Map<Long, String> programNames = programEnrollmentFinder.findByStudent(studentId).stream()
                .collect(Collectors.toMap(ProgramEnrollment::getId, enrollment -> enrollment.getProgram().getName()));
        Set<Long> personIds = new HashSet<>();
        payers.forEach(payer -> {
            if (payer.getMarkedById() != null) {
                personIds.add(payer.getMarkedById());
            }
            if (payer.getEndedById() != null) {
                personIds.add(payer.getEndedById());
            }
        });
        Map<Long, String> names = personNameFinder.findFullNamesByPersonId(personIds);
        return payers.stream().map(payer -> toResponse(payer, programNames, names)).collect(Collectors.toList());
    }

    private static MirrorExternalPayerMarkResponse toResponse(MirrorExternalPayer payer, Map<Long, String> programNames, Map<Long, String> names) {
        Function<Long, String> nameOf = id -> id == null ? null : names.get(id);
        return new MirrorExternalPayerMarkResponse(payer.getId(), payer.getProgramEnrollmentId(),
                payer.getProgramEnrollmentId() == null ? null : programNames.get(payer.getProgramEnrollmentId()), payer.getReason(),
                payer.getMarkedAt(), nameOf.apply(payer.getMarkedById()), payer.isActive(), payer.getEndedAt(),
                nameOf.apply(payer.getEndedById()), payer.getEndReason());
    }
}

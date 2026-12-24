package com.red_escuela.backend.graduation.certificate.intermediatetitle.specialist;

import com.red_escuela.backend.academicstructure.api.IntermediateTitleView;
import com.red_escuela.backend.academicstructure.api.ProgramCurriculumFinder;
import com.red_escuela.backend.academicstructure.api.ProgramSubjectView;
import com.red_escuela.backend.enrollment.api.ApprovalSource;
import com.red_escuela.backend.enrollment.api.ApprovedSubjectGrade;
import com.red_escuela.backend.enrollment.api.ApprovedSubjectGradesReader;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.graduation.certificate.engine.CertificateSnapshot;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.snapshot.PartialTranscriptCondition;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.snapshot.PartialTranscriptLine;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.snapshot.PartialTranscriptSnapshot;
import com.red_escuela.backend.graduation.certificate.source.GraduationSnapshotFactory;
import com.red_escuela.backend.shared.domain.Grade;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class PartialTranscriptSnapshotFactory {

    public static final String TEMPLATE_REF = "PARTIAL_TRANSCRIPT_BUILT_IN_V1";

    private final GraduationSnapshotFactory holderFactory;
    private final ProgramCurriculumFinder programCurriculumFinder;
    private final ApprovedSubjectGradesReader gradesReader;

    public PartialTranscriptSnapshotFactory(GraduationSnapshotFactory holderFactory, ProgramCurriculumFinder programCurriculumFinder,
                                            ApprovedSubjectGradesReader gradesReader) {
        this.holderFactory = holderFactory;
        this.programCurriculumFinder = programCurriculumFinder;
        this.gradesReader = gradesReader;
    }

    public PartialTranscriptSnapshot create(ProgramEnrollment enrollment, IntermediateTitleView title, LocalDate issuedOn) {
        String programName = enrollment.getProgram().getName();
        CertificateSnapshot holder = holderFactory.create(enrollment.getStudent(), "la carrera", programName, null, null, issuedOn);
        return new PartialTranscriptSnapshot(holder.holderFullName(), holder.documentTypeLabel(), holder.documentNumber(), programName,
                holder.institutionName(), title.id(), title.name(), title.resolution(), linesOf(enrollment, title), issuedOn,
                holder.signatories(), TEMPLATE_REF);
    }

    private List<PartialTranscriptLine> linesOf(ProgramEnrollment enrollment, IntermediateTitleView title) {
        Set<Long> titleSubjectIds = titleSubjectIdsOf(enrollment, title);
        return gradesReader.listApprovedSubjectGrades(enrollment.getStudent().getId(), enrollment.getId()).stream()
                .filter(grade -> !grade.keptOutOfPlan())
                .filter(grade -> titleSubjectIds.contains(grade.subjectId()))
                .map(this::lineOf)
                .toList();
    }

    private Set<Long> titleSubjectIdsOf(ProgramEnrollment enrollment, IntermediateTitleView title) {
        return programCurriculumFinder.findActiveProgramSubjectsOfPlan(enrollment.getPlan().getId()).stream()
                .filter(entry -> title.programSubjectIds().contains(entry.id()))
                .map(ProgramSubjectView::subjectId)
                .collect(Collectors.toSet());
    }

    private PartialTranscriptLine lineOf(ApprovedSubjectGrade grade) {
        PartialTranscriptCondition condition = grade.approvalSource() == ApprovalSource.EQUIVALENCE
                ? PartialTranscriptCondition.BY_EQUIVALENCE : PartialTranscriptCondition.APPROVED;
        return new PartialTranscriptLine(grade.subjectName(), grade.curricularYear(), Grade.valueOrNull(grade.grade()),
                grade.approvedOn(), condition);
    }
}

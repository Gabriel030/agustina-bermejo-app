package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.api.SectionFinder;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.academicstructure.entity.CourseSubjectSection;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.evaluation.domain.GradeRoundingInForce;
import com.red_escuela.backend.evaluation.domain.GradeRoundingSource;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.entity.GradeRoundingSetting;
import com.red_escuela.backend.evaluation.repository.GradeRoundingSettingRepository;
import com.red_escuela.backend.shared.domain.GradeRoundingRule;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Component
public class GradeRoundingResolver {

    private final GradeRoundingSettingRepository repository;
    private final SectionFinder sectionFinder;

    public GradeRoundingResolver(GradeRoundingSettingRepository repository, SectionFinder sectionFinder) {
        this.repository = repository;
        this.sectionFinder = sectionFinder;
    }

    @Transactional(readOnly = true)
    public GradeRoundingRule ofSection(SectionKind kind, Long sectionId) {
        return kind == SectionKind.PROGRAM
                ? ofProgramSection(sectionFinder.findProgramSectionEntity(sectionId))
                : ofCourseSection(sectionFinder.findCourseSectionEntity(sectionId));
    }

    @Transactional(readOnly = true)
    public GradeRoundingRule ofExamBoard(ExamBoard board) {
        Long subjectId = board.getSubject() == null ? null : board.getSubject().getId();
        return inForce(subjectId, cycleYearOf(board.getTerm().getYear())).rule();
    }

    @Transactional(readOnly = true)
    public GradeRoundingRule ofProgramSection(SubjectSection section) {
        return inForce(section.getSubject().getId(), cycleYearOf(section.getTerm().getYear())).rule();
    }

    @Transactional(readOnly = true)
    public GradeRoundingRule ofCourseSection(CourseSubjectSection section) {
        return inForce(null, cycleYearOf(section.getTerm().getYear())).rule();
    }

    @Transactional(readOnly = true)
    public GradeRoundingInForce inForce(Long subjectId, int cycleYear) {
        Optional<GradeRoundingSetting> ofSubject = subjectId == null
                ? Optional.empty()
                : repository.findFirstBySubjectIdAndEffectiveFromYearLessThanEqualOrderByEffectiveFromYearDesc(
                        subjectId, cycleYear);
        if (ofSubject.isPresent()) {
            return describe(ofSubject.get(), GradeRoundingSource.SUBJECT);
        }
        Optional<GradeRoundingSetting> ofInstitute =
                repository.findFirstBySubjectIdIsNullAndEffectiveFromYearLessThanEqualOrderByEffectiveFromYearDesc(cycleYear);
        return ofInstitute
                .map(setting -> describe(setting, GradeRoundingSource.INSTITUTE))
                .orElseGet(GradeRoundingInForce::byDefault);
    }

    private GradeRoundingInForce describe(GradeRoundingSetting setting, GradeRoundingSource source) {
        return new GradeRoundingInForce(setting.rule(), source, setting.getEffectiveFromYear());
    }

    private int cycleYearOf(Integer termYear) {
        return termYear == null ? Integer.MIN_VALUE : termYear;
    }
}

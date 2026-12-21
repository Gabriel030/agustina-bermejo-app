package com.red_escuela.backend.attendance.specialist;

import com.red_escuela.backend.attendance.domain.ClassBookSectionKind;
import com.red_escuela.backend.attendance.dto.ClassSessionRevisionResponse;
import com.red_escuela.backend.attendance.entity.ClassSession;
import com.red_escuela.backend.attendance.exception.ClassSessionNotFoundException;
import com.red_escuela.backend.attendance.repository.ClassSessionRepository;
import com.red_escuela.backend.attendance.repository.ClassSessionRevisionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class ClassSessionRevisionReader {

    private final ClassSessionRepository classSessionRepository;
    private final ClassSessionRevisionRepository revisionRepository;

    public ClassSessionRevisionReader(ClassSessionRepository classSessionRepository,
                                      ClassSessionRevisionRepository revisionRepository) {
        this.classSessionRepository = classSessionRepository;
        this.revisionRepository = revisionRepository;
    }

    @Transactional(readOnly = true)
    public List<ClassSessionRevisionResponse> readCorrections(ClassBookSectionKind kind, Long sectionId, LocalDate classDate) {
        ClassSession session = find(kind, sectionId, classDate);
        return revisionRepository.findByClassSessionIdAndPreviousTopicIsNotNullOrderByEditedAtDescIdDesc(session.getId())
                .stream()
                .map(ClassSessionRevisionResponse::from)
                .toList();
    }

    private ClassSession find(ClassBookSectionKind kind, Long sectionId, LocalDate classDate) {
        return (switch (kind) {
            case PROGRAM -> classSessionRepository.findBySubjectSectionIdAndClassDate(sectionId, classDate);
            case COURSE -> classSessionRepository.findByCourseSubjectSectionIdAndClassDate(sectionId, classDate);
        }).orElseThrow(() -> new ClassSessionNotFoundException(sectionId, classDate));
    }
}

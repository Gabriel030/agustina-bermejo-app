package com.red_escuela.backend.attendance.specialist;

import com.red_escuela.backend.attendance.domain.ClassBookSectionKind;
import com.red_escuela.backend.attendance.dto.ClassBookEntryResponse;
import com.red_escuela.backend.attendance.dto.ClassBookPageResponse;
import com.red_escuela.backend.attendance.entity.ClassSession;
import com.red_escuela.backend.attendance.repository.ClassSessionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ClassBookReader {

    private static final int MAX_PAGE_SIZE = 200;

    private final ClassSessionRepository classSessionRepository;

    public ClassBookReader(ClassSessionRepository classSessionRepository) {
        this.classSessionRepository = classSessionRepository;
    }

    @Transactional(readOnly = true)
    public ClassBookPageResponse readPage(ClassBookSectionKind kind, Long sectionId, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        PageRequest pageable = PageRequest.of(safePage, safeSize);
        Page<ClassSession> sessions = switch (kind) {
            case PROGRAM -> classSessionRepository.findBySubjectSectionIdOrderByClassDateAsc(sectionId, pageable);
            case COURSE -> classSessionRepository.findByCourseSubjectSectionIdOrderByClassDateAsc(sectionId, pageable);
        };
        return new ClassBookPageResponse(
                sessions.getContent().stream().map(ClassBookEntryResponse::from).toList(),
                sessions.getTotalElements(), safePage, safeSize);
    }

    @Transactional(readOnly = true)
    public List<ClassBookEntryResponse> readAll(ClassBookSectionKind kind, Long sectionId) {
        List<ClassSession> sessions = switch (kind) {
            case PROGRAM -> classSessionRepository.findAllBySubjectSectionIdOrderByClassDateAsc(sectionId);
            case COURSE -> classSessionRepository.findAllByCourseSubjectSectionIdOrderByClassDateAsc(sectionId);
        };
        return sessions.stream().map(ClassBookEntryResponse::from).toList();
    }
}

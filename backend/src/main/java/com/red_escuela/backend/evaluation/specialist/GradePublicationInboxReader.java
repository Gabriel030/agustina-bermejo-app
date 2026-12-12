package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.api.SectionFinder;
import com.red_escuela.backend.evaluation.dto.GradePublicationDetailRow;
import com.red_escuela.backend.evaluation.dto.GradePublicationHistoryRow;
import com.red_escuela.backend.evaluation.dto.GradePublicationInboxFilter;
import com.red_escuela.backend.evaluation.dto.GradePublicationInboxRow;
import com.red_escuela.backend.evaluation.dto.GradePublicationInboxSummary;
import com.red_escuela.backend.evaluation.dto.GradePublicationSlotQuery;
import com.red_escuela.backend.evaluation.exception.GradePublicationSlotIncompleteException;
import com.red_escuela.backend.evaluation.repository.GradePublicationInboxRepository;
import com.red_escuela.backend.shared.persistence.LikePatterns;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class GradePublicationInboxReader {

    private final GradePublicationInboxRepository repository;
    private final SectionFinder sectionFinder;

    public GradePublicationInboxReader(GradePublicationInboxRepository repository, SectionFinder sectionFinder) {
        this.repository = repository;
        this.sectionFinder = sectionFinder;
    }

    public GradePublicationInboxSummary summary() {
        long pending = repository.countPending();
        return new GradePublicationInboxSummary(pending > 0 || repository.countSubjectsRequiringAuthorization() > 0, pending);
    }

    public List<GradePublicationInboxRow> pending(GradePublicationInboxFilter filter) {
        String pattern = filter.query() == null || filter.query().isBlank()
                ? null
                : LikePatterns.contains(filter.query().trim().toLowerCase(Locale.ROOT));
        return repository.findPending(filter.termId(), filter.sectionKind() == null ? null : filter.sectionKind().name(),
                        filter.submittedById(), pattern).stream()
                .map(row -> new GradePublicationInboxRow(row.getSectionKind(), row.getSectionId(), row.getSubjectName(),
                        row.getSectionName(), row.getCode(), row.getTermId(), row.getTermLabel(), row.getGradeType(),
                        row.getSequenceNumber(), row.getGradeCount(), row.getSubmittedById(), row.getSubmittedByName(),
                        row.getSubmittedAt()))
                .toList();
    }

    public List<GradePublicationDetailRow> detail(GradePublicationSlotQuery slot) {
        requireComplete(slot);
        sectionFinder.requireExists(slot.sectionKind(), slot.sectionId());
        return repository.findDetail(slot.sectionKind().name(), slot.sectionId(), slot.gradeType().name(), slot.sequenceNumber())
                .stream()
                .map(row -> new GradePublicationDetailRow(row.getStudentName(), row.getDni(), row.getScore()))
                .toList();
    }

    public List<GradePublicationHistoryRow> history(GradePublicationSlotQuery slot) {
        requireComplete(slot);
        sectionFinder.requireExists(slot.sectionKind(), slot.sectionId());
        return repository.findHistory(slot.sectionKind().name(), slot.sectionId(), slot.gradeType().name(), slot.sequenceNumber())
                .stream()
                .map(row -> new GradePublicationHistoryRow(row.getAction(), row.getActorPersonId(), row.getActorName(),
                        row.getOccurredAt(), row.getReason()))
                .toList();
    }

    private static void requireComplete(GradePublicationSlotQuery slot) {
        if (slot.sectionKind() == null || slot.sectionId() == null || slot.gradeType() == null
                || slot.sequenceNumber() == null || slot.sequenceNumber() < 1) {
            throw new GradePublicationSlotIncompleteException();
        }
    }
}

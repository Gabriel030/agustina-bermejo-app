package com.red_escuela.backend.enrollment.specialist;

import com.red_escuela.backend.enrollment.dto.PlanTransitionCandidateDetailResponse;
import com.red_escuela.backend.enrollment.dto.PlanTransitionCandidateSummaryResponse;
import com.red_escuela.backend.enrollment.dto.PlanTransitionCategoryResponse;
import com.red_escuela.backend.enrollment.dto.PlanTransitionSubjectEffectResponse;
import com.red_escuela.backend.enrollment.dto.PlanTransitionSubjectFactResponse;
import com.red_escuela.backend.enrollment.plantransition.PlanTransitionCandidate;
import com.red_escuela.backend.enrollment.exception.PlanTransitionBatchNotFoundException;
import com.red_escuela.backend.enrollment.exception.PlanTransitionCandidateNotFoundException;
import com.red_escuela.backend.enrollment.policy.PendingState;
import com.red_escuela.backend.enrollment.policy.PendingStateText;
import com.red_escuela.backend.enrollment.policy.PendingSubjectView;
import com.red_escuela.backend.enrollment.policy.TransitionCategory;
import com.red_escuela.backend.enrollment.policy.TransitionFactsSnapshot;
import com.red_escuela.backend.enrollment.policy.TransitionSubjectFact;
import com.red_escuela.backend.enrollment.policy.TransitionVerdict;
import com.red_escuela.backend.enrollment.repository.PlanTransitionBatchRepository;
import com.red_escuela.backend.enrollment.repository.PlanTransitionCandidateRepository;
import com.red_escuela.backend.enrollment.repository.PlanTransitionCandidateSpecifications;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository.TransitionEnrollmentRow;
import com.red_escuela.backend.shared.pagination.PageResponse;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PlanTransitionCandidateReader {

    private static final Set<PendingState> KEPT_STATES = EnumSet.of(PendingState.APPROVED, PendingState.KEPT_APPROVED,
            PendingState.TRANSFERRED, PendingState.KEPT_OUT_OF_PLAN);

    private final PlanTransitionBatchRepository batchRepository;
    private final PlanTransitionCandidateRepository candidateRepository;
    private final ProgramEnrollmentRepository programEnrollmentRepository;
    private final TransitionFactsSealer factsSealer;

    public PlanTransitionCandidateReader(PlanTransitionBatchRepository batchRepository,
                                         PlanTransitionCandidateRepository candidateRepository,
                                         ProgramEnrollmentRepository programEnrollmentRepository,
                                         TransitionFactsSealer factsSealer) {
        this.batchRepository = batchRepository;
        this.candidateRepository = candidateRepository;
        this.programEnrollmentRepository = programEnrollmentRepository;
        this.factsSealer = factsSealer;
    }

    public PageResponse<PlanTransitionCandidateSummaryResponse> list(Long batchId, Long cohortId, Integer entryYear,
                                                                    TransitionCategory category,
                                                                    TransitionVerdict verdict, int page, int size) {
        requireBatch(batchId);
        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), PageResponse.MAX_SIZE);
        Page<PlanTransitionCandidate> candidates = candidateRepository.findAll(
                PlanTransitionCandidateSpecifications.matching(batchId, cohortId, entryYear, category, verdict),
                PageRequest.of(boundedPage, boundedSize, Sort.by("id")));
        Map<Long, TransitionEnrollmentRow> rows = enrollmentRowsOf(candidates.getContent());
        List<PlanTransitionCandidateSummaryResponse> items = candidates.getContent().stream()
                .map(candidate -> summaryOf(candidate, rows.get(candidate.getProgramEnrollmentId())))
                .toList();
        return new PageResponse<>(items, boundedPage, boundedSize, candidates.getTotalElements());
    }

    public PlanTransitionCandidateDetailResponse get(Long batchId, Long candidateId) {
        requireBatch(batchId);
        PlanTransitionCandidate candidate = candidateRepository.findByIdAndBatchId(candidateId, batchId)
                .orElseThrow(() -> new PlanTransitionCandidateNotFoundException(batchId, candidateId));
        Map<Long, TransitionEnrollmentRow> rows = enrollmentRowsOf(List.of(candidate));
        TransitionFactsSnapshot facts = factsSealer.open(candidate.getFactsSnapshot());
        PlanTransitionCandidateSummaryResponse summary = summaryOf(candidate, rows.get(candidate.getProgramEnrollmentId()));
        return new PlanTransitionCandidateDetailResponse(summary, candidate.getFactsHash(), facts.standing(),
                facts.hasOtherEnrollment(), facts.graduationRequestOpen(), facts.cohortStart(),
                facts.expectedGraduationOn(), facts.effectiveFrom(),
                effectsOf(facts, KEPT_STATES), effectsOf(facts, Set.of(PendingState.NEWLY_REQUIRED)),
                effectsOf(facts, Set.of(PendingState.REQUIRED)), effectsOf(facts, Set.of(PendingState.NO_LONGER_REQUIRED)),
                subjectFactsOf(facts));
    }

    private void requireBatch(Long batchId) {
        if (!batchRepository.existsById(batchId)) {
            throw new PlanTransitionBatchNotFoundException(batchId);
        }
    }

    private Map<Long, TransitionEnrollmentRow> enrollmentRowsOf(Collection<PlanTransitionCandidate> candidates) {
        List<Long> enrollmentIds = candidates.stream().map(PlanTransitionCandidate::getProgramEnrollmentId).toList();
        if (enrollmentIds.isEmpty()) {
            return Map.of();
        }
        return programEnrollmentRepository.findTransitionEnrollmentRows(enrollmentIds).stream()
                .collect(Collectors.toMap(TransitionEnrollmentRow::getEnrollmentId, Function.identity()));
    }

    private static PlanTransitionCandidateSummaryResponse summaryOf(PlanTransitionCandidate candidate,
                                                                    TransitionEnrollmentRow row) {
        List<PlanTransitionCategoryResponse> categories = candidate.getCategories().stream()
                .sorted(Comparator.naturalOrder()).map(PlanTransitionCategoryResponse::of).toList();
        String studentName = row.getLastname() + ", " + row.getName();
        Integer entryYear = entryYearOf(row);
        return new PlanTransitionCandidateSummaryResponse(candidate.getId(), candidate.getProgramEnrollmentId(),
                studentName, row.getCohortId(), row.getCohortCode(), entryYear,
                PlanTransitionCategoryResponse.of(candidate.getPrincipalCategory()), categories, candidate.getVerdict(),
                candidate.getRecommendation(), candidate.getRecommendationReason(), candidate.getDecision());
    }

    private static Integer entryYearOf(TransitionEnrollmentRow row) {
        if (row.getEntryYear() != null) {
            return row.getEntryYear();
        }
        if (row.getCursadaStart() != null) {
            return row.getCursadaStart().getYear();
        }
        return null;
    }

    private static List<PlanTransitionSubjectEffectResponse> effectsOf(TransitionFactsSnapshot facts,
                                                                        Set<PendingState> states) {
        return facts.simulation().stream()
                .filter(view -> states.contains(view.state()))
                .map(PlanTransitionCandidateReader::effectOf)
                .toList();
    }

    private static PlanTransitionSubjectEffectResponse effectOf(PendingSubjectView view) {
        return new PlanTransitionSubjectEffectResponse(view.subjectId(), view.subjectName(), view.state(),
                PendingStateText.of(view.state()), view.availability());
    }

    private static List<PlanTransitionSubjectFactResponse> subjectFactsOf(TransitionFactsSnapshot facts) {
        Map<Long, String> names = facts.simulation().stream()
                .collect(Collectors.toMap(PendingSubjectView::subjectId, PendingSubjectView::subjectName, (a, b) -> a));
        return facts.subjects().stream()
                .map(fact -> subjectFactOf(fact, names))
                .toList();
    }

    private static PlanTransitionSubjectFactResponse subjectFactOf(TransitionSubjectFact fact, Map<Long, String> names) {
        String name = names.getOrDefault(fact.subjectId(), "Materia " + fact.subjectId());
        return new PlanTransitionSubjectFactResponse(fact.subjectId(), name, fact.status(), fact.openExamBoard());
    }
}

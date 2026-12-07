package com.red_escuela.backend.identity.service;

import com.red_escuela.backend.identity.entity.PreceptorCoveragePhase;
import com.red_escuela.backend.identity.entity.PreceptorCoverageStatus;
import com.red_escuela.backend.identity.dto.PreceptorCoverageTargetIds;
import com.red_escuela.backend.identity.entity.PreceptorCoverage;
import com.red_escuela.backend.identity.exception.PreceptorCoverageNotCancellableException;
import com.red_escuela.backend.identity.exception.PreceptorCoverageNotEndableException;
import com.red_escuela.backend.identity.exception.PreceptorCoverageNotFoundException;
import com.red_escuela.backend.identity.repository.PreceptorCoverageRepository;
import com.red_escuela.backend.identity.repository.PreceptorCoverageTargetRepository;
import com.red_escuela.backend.identity.specialist.IdentityAuditRecorder;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ClosePreceptorCoverageTransaction {

    private final PreceptorCoverageRepository preceptorCoverageRepository;
    private final PreceptorCoverageTargetRepository preceptorCoverageTargetRepository;
    private final IdentityAuditRecorder identityAuditRecorder;

    public ClosePreceptorCoverageTransaction(PreceptorCoverageRepository preceptorCoverageRepository,
                                             PreceptorCoverageTargetRepository preceptorCoverageTargetRepository,
                                             IdentityAuditRecorder identityAuditRecorder) {
        this.preceptorCoverageRepository = preceptorCoverageRepository;
        this.preceptorCoverageTargetRepository = preceptorCoverageTargetRepository;
        this.identityAuditRecorder = identityAuditRecorder;
    }

    @Transactional
    public void endCurrentCoverage(Long coverageId, Long actorId) {
        PreceptorCoverage coverage = find(coverageId);
        if (coverage.phaseOn(ApplicationTime.today()) != PreceptorCoveragePhase.CURRENT) {
            throw new PreceptorCoverageNotEndableException();
        }
        close(coverage, PreceptorCoverageStatus.ENDED_EARLY, actorId);
        identityAuditRecorder.recordPreceptorCoverageEnded(coverage, targetsOf(coverage).describe());
    }

    @Transactional
    public void cancelUpcomingCoverage(Long coverageId, Long actorId) {
        PreceptorCoverage coverage = find(coverageId);
        if (coverage.phaseOn(ApplicationTime.today()) != PreceptorCoveragePhase.UPCOMING) {
            throw new PreceptorCoverageNotCancellableException();
        }
        close(coverage, PreceptorCoverageStatus.CANCELLED, actorId);
        identityAuditRecorder.recordPreceptorCoverageCancelled(coverage, targetsOf(coverage).describe());
    }

    private PreceptorCoverage find(Long coverageId) {
        return preceptorCoverageRepository.findById(coverageId)
                .orElseThrow(() -> new PreceptorCoverageNotFoundException(coverageId));
    }

    private void close(PreceptorCoverage coverage, PreceptorCoverageStatus status, Long actorId) {
        coverage.setStatus(status);
        coverage.setClosedBy(actorId);
        coverage.setClosedAt(ApplicationTime.now());
        preceptorCoverageRepository.saveAndFlush(coverage);
    }

    private PreceptorCoverageTargetIds targetsOf(PreceptorCoverage coverage) {
        return PreceptorCoverageTargetIds.of(preceptorCoverageTargetRepository.findByCoverageIdInOrderByIdAsc(List.of(coverage.getId())));
    }
}

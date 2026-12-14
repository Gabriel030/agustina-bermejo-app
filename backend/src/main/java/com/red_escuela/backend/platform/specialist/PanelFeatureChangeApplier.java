package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.DesiredFeatureChange;
import com.red_escuela.backend.platform.domain.FeatureChangeOutcome;
import com.red_escuela.backend.platform.domain.FeatureState;
import com.red_escuela.backend.platform.entity.FeatureChangeLog;
import com.red_escuela.backend.platform.entity.PlatformFeature;
import com.red_escuela.backend.platform.infrastructure.FeatureSnapshotHolder;
import com.red_escuela.backend.platform.model.FeatureChangeActorKind;
import com.red_escuela.backend.platform.model.FeatureCode;
import com.red_escuela.backend.platform.repository.FeatureChangeLogRepository;
import com.red_escuela.backend.platform.repository.PlatformFeatureRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Optional;

@Service
@ConditionalOnProperty(prefix = "app.platform.panel-client", name = "enabled", havingValue = "true")
public class PanelFeatureChangeApplier {

    static final String UNKNOWN_FEATURE = "UNKNOWN_FEATURE";
    static final String MODE_NOT_SUPPORTED_FROM_PANEL = "MODE_NOT_SUPPORTED_FROM_PANEL";
    static final String FEATURE_NOT_PROVISIONED = "FEATURE_NOT_PROVISIONED";

    private static final String REASON_PREFIX = "Pedido del panel central: ";
    private static final int MAX_REASON_LENGTH = 500;

    private final PlatformFeatureRepository featureRepository;
    private final FeatureChangeLogRepository changeLogRepository;
    private final FeatureChangeJsonWriter jsonWriter;
    private final FeatureSnapshotHolder snapshotHolder;
    private final Clock clock;

    public PanelFeatureChangeApplier(
            PlatformFeatureRepository featureRepository,
            FeatureChangeLogRepository changeLogRepository,
            FeatureChangeJsonWriter jsonWriter,
            FeatureSnapshotHolder snapshotHolder,
            Clock clock) {
        this.featureRepository = featureRepository;
        this.changeLogRepository = changeLogRepository;
        this.jsonWriter = jsonWriter;
        this.snapshotHolder = snapshotHolder;
        this.clock = clock;
    }

    @Transactional
    public FeatureChangeOutcome apply(DesiredFeatureChange desired) {
        Optional<FeatureCode> code = Arrays.stream(FeatureCode.values()).filter(candidate -> candidate.name().equals(desired.code())).findFirst();
        if (code.isEmpty()) {
            return FeatureChangeOutcome.rejected(desired.changeId(), UNKNOWN_FEATURE);
        }
        if (code.get().hasMode()) {
            return FeatureChangeOutcome.rejected(desired.changeId(), MODE_NOT_SUPPORTED_FROM_PANEL);
        }
        Optional<PlatformFeature> found = featureRepository.findByCodeForUpdate(code.get());
        if (found.isEmpty()) {
            return FeatureChangeOutcome.rejected(desired.changeId(), FEATURE_NOT_PROVISIONED);
        }
        PlatformFeature feature = found.get();
        if (feature.isEnabled() == desired.enabled()) {
            return FeatureChangeOutcome.applied(desired.changeId());
        }
        FeatureState before = feature.toState();
        LocalDateTime changedAt = LocalDateTime.now(clock);
        feature.changeTo(desired.enabled(), null, changedAt, null);
        FeatureState after = featureRepository.saveAndFlush(feature).toState();
        changeLogRepository.save(FeatureChangeLog.builder()
                .code(code.get())
                .beforeJson(jsonWriter.writeState(before))
                .afterJson(jsonWriter.writeState(after))
                .actorKind(FeatureChangeActorKind.SERVICE)
                .reason(reasonOf(desired))
                .changedAt(changedAt)
                .build());
        refreshSnapshotAfterCommit();
        return FeatureChangeOutcome.applied(desired.changeId());
    }

    private static String reasonOf(DesiredFeatureChange desired) {
        String reason = REASON_PREFIX + desired.reason();
        return reason.length() > MAX_REASON_LENGTH ? reason.substring(0, MAX_REASON_LENGTH) : reason;
    }

    private void refreshSnapshotAfterCommit() {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                snapshotHolder.refresh();
            }
        });
    }
}

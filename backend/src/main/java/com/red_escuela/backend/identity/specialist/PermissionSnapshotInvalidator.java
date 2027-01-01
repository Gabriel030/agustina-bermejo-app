package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.shared.permission.PermissionSnapshotCache;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Component
public class PermissionSnapshotInvalidator {
    private final PermissionSnapshotCache snapshotCache;

    public PermissionSnapshotInvalidator(PermissionSnapshotCache snapshotCache) {
        this.snapshotCache = snapshotCache;
    }

    public void invalidateAfterCommit() {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            snapshotCache.invalidate();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                snapshotCache.invalidate();
            }
        });
    }
}

package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.shared.permission.PersonPermissionSnapshotCache;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Component
public class PersonPermissionCacheInvalidator {

    private final PersonPermissionSnapshotCache snapshotCache;

    public PersonPermissionCacheInvalidator(PersonPermissionSnapshotCache snapshotCache) {
        this.snapshotCache = snapshotCache;
    }

    public void invalidateAfterCommit(Long personId) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            snapshotCache.invalidate(personId);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                snapshotCache.invalidate(personId);
            }
        });
    }
}

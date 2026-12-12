package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.events.ProgramApplicationApprovedEvent;
import com.red_escuela.backend.enrollment.events.ProgramApplicationRejectedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class ProspectStageSyncListener {

    private final SyncProspectStageTransaction syncProspectStageTransaction;

    public ProspectStageSyncListener(SyncProspectStageTransaction syncProspectStageTransaction) {
        this.syncProspectStageTransaction = syncProspectStageTransaction;
    }

    @EventListener
    public void markEnrolledWhenApplicationIsApproved(ProgramApplicationApprovedEvent event) {
        syncProspectStageTransaction.applicationApproved(event.studentPersonId(), event.programName());
    }

    @EventListener
    public void reopenWhenApplicationIsRejected(ProgramApplicationRejectedEvent event) {
        syncProspectStageTransaction.applicationRejected(event.studentPersonId(), event.programName(), event.reason());
    }
}

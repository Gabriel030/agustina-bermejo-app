package com.red_escuela.backend.onboarding.specialist;

import com.red_escuela.backend.academicstructure.api.SetupMeasure;
import com.red_escuela.backend.academicstructure.api.SetupProgressReader;
import com.red_escuela.backend.dataimport.api.SealedImportBatchCounter;
import com.red_escuela.backend.identity.api.StaffSetupCounter;
import com.red_escuela.backend.onboarding.domain.SetupStepId;
import com.red_escuela.backend.onboarding.dto.SetupStatusResponse;
import com.red_escuela.backend.onboarding.dto.SetupStepResponse;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import com.red_escuela.backend.shared.permission.PermissionGate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

@Component
public class SetupStatusAssembler {

    private final PermissionGate permissionGate;
    private final CurrentBillingModePort billingMode;
    private final SetupProgressReader progressReader;
    private final StaffSetupCounter staffCounter;
    private final SealedImportBatchCounter importCounter;

    public SetupStatusAssembler(PermissionGate permissionGate, CurrentBillingModePort billingMode,
                                SetupProgressReader progressReader, StaffSetupCounter staffCounter,
                                SealedImportBatchCounter importCounter) {
        this.permissionGate = permissionGate;
        this.billingMode = billingMode;
        this.progressReader = progressReader;
        this.staffCounter = staffCounter;
        this.importCounter = importCounter;
    }

    public SetupStatusResponse assembleForCurrentCaller() {
        Authentication caller = SecurityContextHolder.getContext().getAuthentication();
        List<SetupStepResponse> steps = Arrays.stream(SetupStepId.values())
                .filter(step -> step.requiredPermission().map(code -> permissionGate.allows(caller, code)).orElse(true))
                .map(this::measure)
                .toList();
        return new SetupStatusResponse(steps, billingMode.currentMode());
    }

    private SetupStepResponse measure(SetupStepId step) {
        SetupMeasure measure = switch (step) {
            case TEAM -> atLeastOne(staffCounter.countActiveAdministrativeStaff());
            case HOLIDAYS -> progressReader.holidays();
            case SUBJECTS -> progressReader.activeSubjects();
            case PROGRAM -> progressReader.activePrograms();
            case PLAN -> progressReader.subjectsInActivePlans();
            case PEOPLE -> people();
            case TERM -> progressReader.activeTerms();
            case ROOMS -> progressReader.activeClassrooms();
            case COHORT -> progressReader.cohorts();
            case CYCLE -> progressReader.offeringCycles();
            case APPROVE -> progressReader.approvedOfferingCycles();
            case EVAL -> progressReader.approvedSectionsWithApprovedEvaluation();
            case PREC -> progressReader.approvedSectionsWithoutPreceptor();
            case OPEN -> progressReader.openedCohorts();
            case IMPORT -> atLeastOne(importCounter.countSealed());
        };
        return new SetupStepResponse(step.id(), measure.done(), Math.toIntExact(measure.count()));
    }

    private SetupMeasure people() {
        long teachers = staffCounter.countActiveTeachers();
        long preceptors = staffCounter.countActivePreceptors();
        return new SetupMeasure(teachers > 0 && preceptors > 0, teachers + preceptors);
    }

    private SetupMeasure atLeastOne(long count) {
        return new SetupMeasure(count > 0, count);
    }
}

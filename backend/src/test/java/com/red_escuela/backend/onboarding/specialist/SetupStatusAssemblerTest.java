package com.red_escuela.backend.onboarding.specialist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.red_escuela.backend.academicstructure.api.SetupMeasure;
import com.red_escuela.backend.academicstructure.api.SetupProgressReader;
import com.red_escuela.backend.dataimport.api.SealedImportBatchCounter;
import com.red_escuela.backend.identity.api.StaffSetupCounter;
import com.red_escuela.backend.onboarding.dto.SetupStatusResponse;
import com.red_escuela.backend.onboarding.dto.SetupStepResponse;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import com.red_escuela.backend.shared.permission.PermissionGate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

class SetupStatusAssemblerTest {

    private static final SetupMeasure EMPTY = new SetupMeasure(false, 0);
    private static final SetupMeasure ONE = new SetupMeasure(true, 1);

    private PermissionGate gate;
    private CurrentBillingModePort billingMode;
    private SetupProgressReader reader;
    private StaffSetupCounter staff;
    private SealedImportBatchCounter imports;
    private SetupStatusAssembler assembler;

    @BeforeEach
    void setUp() {
        gate = mock(PermissionGate.class);
        billingMode = mock(CurrentBillingModePort.class);
        reader = mock(SetupProgressReader.class);
        staff = mock(StaffSetupCounter.class);
        imports = mock(SealedImportBatchCounter.class);
        when(billingMode.currentMode()).thenReturn(BillingMode.OFF);
        when(gate.allows(any(), anyString())).thenReturn(true);
        allReaderMeasures(EMPTY);
        assembler = new SetupStatusAssembler(gate, billingMode, reader, staff, imports);
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("1", null, "ROLE_DIRECTOR"));
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void emptyInstituteHasEveryStepPendingWithZeroCount() {
        SetupStatusResponse response = assembler.assembleForCurrentCaller();

        assertThat(response.steps()).hasSize(15);
        assertThat(response.steps()).allSatisfy(step -> {
            assertThat(step.done()).isFalse();
            assertThat(step.count()).isZero();
        });
    }

    @Test
    void halfwayInstituteMarksOnlyTheCompletedSteps() {
        when(staff.countActiveAdministrativeStaff()).thenReturn(2L);
        when(reader.holidays()).thenReturn(new SetupMeasure(true, 7));
        when(reader.activeSubjects()).thenReturn(new SetupMeasure(true, 12));
        when(reader.activePrograms()).thenReturn(ONE);

        Map<String, SetupStepResponse> steps = byId(assembler.assembleForCurrentCaller());

        assertThat(steps.get("team")).isEqualTo(new SetupStepResponse("team", true, 2));
        assertThat(steps.get("holidays")).isEqualTo(new SetupStepResponse("holidays", true, 7));
        assertThat(steps.get("subjects")).isEqualTo(new SetupStepResponse("subjects", true, 12));
        assertThat(steps.get("program")).isEqualTo(new SetupStepResponse("program", true, 1));
        assertThat(steps.get("plan").done()).isFalse();
        assertThat(steps.get("cohort").done()).isFalse();
        assertThat(steps.get("import").done()).isFalse();
    }

    @Test
    void completeInstituteMarksEveryStepAsDone() {
        when(staff.countActiveAdministrativeStaff()).thenReturn(1L);
        when(staff.countActiveTeachers()).thenReturn(3L);
        when(staff.countActivePreceptors()).thenReturn(2L);
        when(imports.countSealed()).thenReturn(1L);
        allReaderMeasures(ONE);

        assertThat(assembler.assembleForCurrentCaller().steps()).allSatisfy(step -> assertThat(step.done()).isTrue());
    }

    @Test
    void peopleStepNeedsBothATeacherAndAPreceptor() {
        when(staff.countActiveTeachers()).thenReturn(4L);
        when(staff.countActivePreceptors()).thenReturn(0L);

        SetupStepResponse onlyTeachers = byId(assembler.assembleForCurrentCaller()).get("people");

        assertThat(onlyTeachers.done()).isFalse();
        assertThat(onlyTeachers.count()).isEqualTo(4);

        when(staff.countActivePreceptors()).thenReturn(1L);

        assertThat(byId(assembler.assembleForCurrentCaller()).get("people")).isEqualTo(new SetupStepResponse("people", true, 5));
    }

    @Test
    void stepsAreReturnedInTheOrderOfTheModal() {
        assertThat(assembler.assembleForCurrentCaller().steps()).extracting(SetupStepResponse::id).containsExactly(
                "team", "holidays", "subjects", "program", "plan", "people", "term", "rooms", "cohort", "cycle", "approve", "eval", "prec", "open", "import");
    }

    @Test
    void stepWithoutItsPermissionIsOmittedAndItsDataIsNeverRead() {
        when(gate.allows(any(), anyString())).thenAnswer(invocation -> !invocation.getArgument(1).equals("evaluation.read_evaluation_settings")
                && !invocation.getArgument(1).equals("dataimport.read"));

        List<String> ids = assembler.assembleForCurrentCaller().steps().stream().map(SetupStepResponse::id).toList();

        assertThat(ids).doesNotContain("eval", "import").contains("team", "people", "prec");
        org.mockito.Mockito.verify(reader, org.mockito.Mockito.never()).approvedSectionsWithApprovedEvaluation();
        org.mockito.Mockito.verify(imports, org.mockito.Mockito.never()).countSealed();
    }

    @Test
    void stepsWithoutAnExtraPermissionAreAlwaysReturned() {
        when(gate.allows(any(), anyString())).thenReturn(false);

        List<String> ids = assembler.assembleForCurrentCaller().steps().stream().map(SetupStepResponse::id).toList();

        assertThat(ids).containsExactly("holidays", "subjects", "program", "plan", "term", "rooms", "cohort", "cycle", "approve", "open");
    }

    @Test
    void billingModeIsPassedThrough() {
        when(billingMode.currentMode()).thenReturn(BillingMode.FULL);

        assertThat(assembler.assembleForCurrentCaller().billingMode()).isEqualTo(BillingMode.FULL);
    }

    private void allReaderMeasures(SetupMeasure measure) {
        when(reader.holidays()).thenReturn(measure);
        when(reader.activeSubjects()).thenReturn(measure);
        when(reader.activePrograms()).thenReturn(measure);
        when(reader.subjectsInActivePlans()).thenReturn(measure);
        when(reader.activeTerms()).thenReturn(measure);
        when(reader.activeClassrooms()).thenReturn(measure);
        when(reader.cohorts()).thenReturn(measure);
        when(reader.offeringCycles()).thenReturn(measure);
        when(reader.approvedOfferingCycles()).thenReturn(measure);
        when(reader.approvedSectionsWithApprovedEvaluation()).thenReturn(measure);
        when(reader.approvedSectionsWithoutPreceptor()).thenReturn(measure);
        when(reader.openedCohorts()).thenReturn(measure);
    }

    private static Map<String, SetupStepResponse> byId(SetupStatusResponse response) {
        return response.steps().stream().collect(Collectors.toMap(SetupStepResponse::id, Function.identity()));
    }
}

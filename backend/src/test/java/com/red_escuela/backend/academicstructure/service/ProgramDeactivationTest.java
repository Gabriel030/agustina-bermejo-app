package com.red_escuela.backend.academicstructure.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.red_escuela.backend.academicstructure.api.CurriculumPlanEnrollmentActivityPort;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.exception.ProgramHasEnrolledStudentsException;
import com.red_escuela.backend.academicstructure.repository.ProgramRepository;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import com.red_escuela.backend.shared.domain.StatusType;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class ProgramDeactivationTest {

    private static final Long PROGRAM_ID = 7L;
    private static final String REASON = "Cierre de la cohorte por baja matrícula";

    private ProgramRepository programRepository;
    private CurriculumPlanEnrollmentActivityPort enrollmentActivityPort;
    private AuditTrail auditTrail;
    private ProgramService programService;
    private Program program;

    @BeforeEach
    void setUp() {
        programRepository = mock(ProgramRepository.class);
        enrollmentActivityPort = mock(CurriculumPlanEnrollmentActivityPort.class);
        auditTrail = mock(AuditTrail.class);
        programService = new ProgramService(programRepository, null, null, null, null, null, enrollmentActivityPort,
                auditTrail, null);
        program = new Program();
        program.setStatus(StatusType.ACTIVE);
        when(programRepository.findById(PROGRAM_ID)).thenReturn(Optional.of(program));
    }

    @Test
    void programWithoutStudentsIsDeactivatedWithoutReasonAndWithoutAudit() {
        when(enrollmentActivityPort.countEnrolledStudentsInProgram(PROGRAM_ID)).thenReturn(0);

        programService.deactivate(PROGRAM_ID, null);

        assertThat(program.getStatus()).isEqualTo(StatusType.INACTIVE);
        verify(auditTrail, never()).record(any());
    }

    @Test
    void programWithStudentsAndNoReasonIsRejectedAndStaysActive() {
        when(enrollmentActivityPort.countEnrolledStudentsInProgram(PROGRAM_ID)).thenReturn(12);

        assertThatThrownBy(() -> programService.deactivate(PROGRAM_ID, null))
                .isInstanceOf(ProgramHasEnrolledStudentsException.class)
                .hasMessageContaining("12");

        assertThat(program.getStatus()).isEqualTo(StatusType.ACTIVE);
    }

    @Test
    void programWithStudentsAndBlankReasonIsRejected() {
        when(enrollmentActivityPort.countEnrolledStudentsInProgram(PROGRAM_ID)).thenReturn(1);

        assertThatThrownBy(() -> programService.deactivate(PROGRAM_ID, "            "))
                .isInstanceOf(ProgramHasEnrolledStudentsException.class);
    }

    @Test
    void programWithStudentsAndReasonIsDeactivatedAndAudited() {
        when(enrollmentActivityPort.countEnrolledStudentsInProgram(PROGRAM_ID)).thenReturn(3);

        programService.deactivate(PROGRAM_ID, REASON);

        ArgumentCaptor<AuditRecord> recorded = ArgumentCaptor.forClass(AuditRecord.class);
        verify(auditTrail).record(recorded.capture());
        assertThat(program.getStatus()).isEqualTo(StatusType.INACTIVE);
        assertThat(recorded.getValue().action()).isEqualTo(AuditAction.PROGRAM_DEACTIVATED_WITH_STUDENTS);
        assertThat(recorded.getValue().entityType()).isEqualTo(AuditEntityType.PROGRAM);
        assertThat(recorded.getValue().entityId()).isEqualTo(PROGRAM_ID);
        assertThat(recorded.getValue().reason()).isEqualTo(REASON);
    }
}

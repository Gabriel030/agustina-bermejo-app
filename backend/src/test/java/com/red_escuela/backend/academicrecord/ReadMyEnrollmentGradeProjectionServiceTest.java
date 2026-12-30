package com.red_escuela.backend.academicrecord;

import com.red_escuela.backend.academicrecord.dto.StudentGradeProjectionResponse;
import com.red_escuela.backend.academicrecord.specialist.AcademicRecordEnrollmentOwnershipChecker;
import com.red_escuela.backend.academicrecord.specialist.AcademicRecordGradeProjectionFinder;
import com.red_escuela.backend.academicrecord.usecase.ReadMyEnrollmentGradeProjectionService;
import com.red_escuela.backend.evaluation.api.GradeProjectionView;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReadMyEnrollmentGradeProjectionServiceTest {

    @Mock
    private AcademicRecordEnrollmentOwnershipChecker enrollmentOwnership;

    @Mock
    private AcademicRecordGradeProjectionFinder projectionFinder;

    @InjectMocks
    private ReadMyEnrollmentGradeProjectionService service;

    @Test
    void returnsTheProjectionOfAnOwnEnrollment() {
        StudentGradeProjectionResponse projection =
                new StudentGradeProjectionResponse(GradeProjectionView.State.NO_DATA, false, 0, List.of());
        when(projectionFinder.findOfProgramEnrollment(4L)).thenReturn(projection);

        assertThat(service.readMyEnrollmentGradeProjection(7L, 4L)).isEqualTo(projection);
    }

    @Test
    void readsNothingWhenTheStudentDoesNotOwnTheEnrollment() {
        doThrow(new IllegalStateException("not owner")).when(enrollmentOwnership).requireProgramEnrollmentOf(4L, 7L);

        assertThatThrownBy(() -> service.readMyEnrollmentGradeProjection(7L, 4L)).isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(projectionFinder);
    }
}

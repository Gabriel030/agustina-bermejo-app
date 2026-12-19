package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.dto.UpdateClassroomRequest;
import com.red_escuela.backend.academicstructure.entity.Classroom;
import com.red_escuela.backend.academicstructure.exception.ClassroomCapacityBelowSectionsException;
import com.red_escuela.backend.academicstructure.exception.ClassroomInactiveException;
import com.red_escuela.backend.academicstructure.exception.ClassroomNameTakenException;
import com.red_escuela.backend.academicstructure.exception.ClassroomNotFoundException;
import com.red_escuela.backend.academicstructure.repository.ClassroomRepository;
import com.red_escuela.backend.shared.domain.StatusType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClassroomEditorTest {

    @Mock
    private ClassroomRepository classroomRepository;
    @Mock
    private ClassroomUsageReader usageReader;

    private Classroom classroom;
    private ClassroomEditor editor;

    @BeforeEach
    void setUp() {
        classroom = new Classroom();
        classroom.setId(7L);
        classroom.setName("Aula 1");
        classroom.setCapacity(30);
        classroom.setStatus(StatusType.ACTIVE);
        lenient().when(classroomRepository.findById(7L)).thenReturn(Optional.of(classroom));
        lenient().when(classroomRepository.findByName(org.mockito.ArgumentMatchers.anyString())).thenReturn(Optional.empty());
        lenient().when(usageReader.readUsage(7L)).thenReturn(ClassroomUsageReader.Usage.none());
        editor = new ClassroomEditor(classroomRepository, usageReader);
    }

    @Test
    void updatingAnActiveClassroomPersistsNameAndCapacity() {
        var response = editor.update(7L, new UpdateClassroomRequest("  Aula Magna ", 80));

        assertThat(response.name()).isEqualTo("Aula Magna");
        assertThat(response.capacity()).isEqualTo(80);
        verify(classroomRepository).save(classroom);
    }

    @Test
    void updatingKeepingItsOwnNameIsAllowed() {
        when(classroomRepository.findByName("Aula 1")).thenReturn(Optional.of(classroom));

        assertThat(editor.update(7L, new UpdateClassroomRequest("Aula 1", 35)).capacity()).isEqualTo(35);
    }

    @Test
    void updatingToTheNameOfAnotherClassroomIsRejected() {
        var other = new Classroom();
        other.setId(8L);
        when(classroomRepository.findByName("Aula 2")).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> editor.update(7L, new UpdateClassroomRequest("Aula 2", 30)))
                .isInstanceOf(ClassroomNameTakenException.class);
        verify(classroomRepository, never()).save(classroom);
    }

    @Test
    void loweringCapacityBelowASectionIsRejectedListingTheSections() {
        when(usageReader.readUsage(7L)).thenReturn(new ClassroomUsageReader.Usage(2, 28, List.of(
                new ClassroomUsageReader.SectionUse("Álgebra · B", 25),
                new ClassroomUsageReader.SectionUse("Programación I · A", 28))));

        assertThatThrownBy(() -> editor.update(7L, new UpdateClassroomRequest("Aula 1", 26)))
                .isInstanceOf(ClassroomCapacityBelowSectionsException.class)
                .hasMessageContaining("Programación I · A")
                .hasMessageNotContaining("Álgebra");
    }

    @Test
    void updatingAnInactiveClassroomIsRejected() {
        classroom.setStatus(StatusType.INACTIVE);

        assertThatThrownBy(() -> editor.update(7L, new UpdateClassroomRequest("Aula 1", 30)))
                .isInstanceOf(ClassroomInactiveException.class);
    }

    @Test
    void updatingAnUnknownClassroomFails() {
        assertThatThrownBy(() -> editor.update(99L, new UpdateClassroomRequest("X", 1)))
                .isInstanceOf(ClassroomNotFoundException.class);
    }

    @Test
    void reactivatingAnInactiveClassroomMarksItActive() {
        classroom.setStatus(StatusType.INACTIVE);

        var response = editor.reactivate(7L);

        assertThat(response.status()).isEqualTo("ACTIVE");
        verify(classroomRepository).save(classroom);
    }
}

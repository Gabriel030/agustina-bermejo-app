package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.domain.SectionShift;
import com.red_escuela.backend.academicstructure.dto.ShiftRangeRequest;
import com.red_escuela.backend.academicstructure.entity.ShiftRange;
import com.red_escuela.backend.academicstructure.exception.InvalidShiftRangesException;
import com.red_escuela.backend.academicstructure.exception.ShiftChangeLeavesSectionsWithoutShiftException;
import com.red_escuela.backend.academicstructure.repository.ShiftRangeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShiftRangeUpdaterTest {

    @Mock
    private ShiftRangeRepository shiftRangeRepository;
    @Mock
    private ShiftImpactReader impactReader;

    private ShiftRangeUpdater updater;

    @BeforeEach
    void setUp() {
        updater = new ShiftRangeUpdater(shiftRangeRepository, impactReader);
    }

    private static ShiftRangeRequest range(SectionShift shift, int startHour, int startMinute, int endHour, int endMinute) {
        return new ShiftRangeRequest(shift, LocalTime.of(startHour, startMinute), LocalTime.of(endHour, endMinute), null);
    }

    private static List<ShiftRangeRequest> valid() {
        return List.of(
                range(SectionShift.MORNING, 8, 0, 12, 30),
                range(SectionShift.AFTERNOON, 13, 30, 18, 0),
                range(SectionShift.EVENING, 18, 30, 22, 30));
    }

    @Test
    void coherentRangesAreSaved() {
        when(shiftRangeRepository.saveAll(anyList())).thenAnswer(call -> call.getArgument(0));
        when(shiftRangeRepository.findAllByOrderByStartTimeAsc()).thenAnswer(call -> List.of(
                new ShiftRange(SectionShift.MORNING, LocalTime.of(8, 0), LocalTime.of(12, 30)),
                new ShiftRange(SectionShift.AFTERNOON, LocalTime.of(13, 30), LocalTime.of(18, 0)),
                new ShiftRange(SectionShift.EVENING, LocalTime.of(18, 30), LocalTime.of(22, 30))));

        var saved = updater.replaceRanges(valid());

        assertThat(saved).hasSize(3);
        verify(shiftRangeRepository).saveAll(anyList());
    }

    @Test
    void touchingRangesWithoutGapAreAccepted() {
        when(shiftRangeRepository.saveAll(anyList())).thenAnswer(call -> call.getArgument(0));
        when(shiftRangeRepository.findAllByOrderByStartTimeAsc()).thenAnswer(call -> List.of(
                new ShiftRange(SectionShift.MORNING, LocalTime.of(8, 0), LocalTime.of(12, 30)),
                new ShiftRange(SectionShift.AFTERNOON, LocalTime.of(13, 30), LocalTime.of(18, 0)),
                new ShiftRange(SectionShift.EVENING, LocalTime.of(18, 30), LocalTime.of(22, 30))));

        var saved = updater.replaceRanges(List.of(
                range(SectionShift.MORNING, 8, 0, 13, 0),
                range(SectionShift.AFTERNOON, 13, 0, 18, 0),
                range(SectionShift.EVENING, 18, 0, 22, 0)));

        assertThat(saved).hasSize(3);
    }

    @Test
    void overlappingRangesAreRejected() {
        assertThatThrownBy(() -> updater.replaceRanges(List.of(
                range(SectionShift.MORNING, 8, 0, 13, 31),
                range(SectionShift.AFTERNOON, 13, 30, 18, 0),
                range(SectionShift.EVENING, 18, 30, 22, 30))))
                .isInstanceOf(InvalidShiftRangesException.class);

        verify(shiftRangeRepository, never()).saveAll(anyList());
    }

    @Test
    void rangeWithStartEqualToEndIsRejected() {
        assertThatThrownBy(() -> updater.replaceRanges(List.of(
                range(SectionShift.MORNING, 8, 0, 8, 0),
                range(SectionShift.AFTERNOON, 13, 30, 18, 0),
                range(SectionShift.EVENING, 18, 30, 22, 30))))
                .isInstanceOf(InvalidShiftRangesException.class);
    }

    @Test
    void rangeWithStartAfterEndIsRejected() {
        assertThatThrownBy(() -> updater.replaceRanges(List.of(
                range(SectionShift.MORNING, 12, 0, 8, 0),
                range(SectionShift.AFTERNOON, 13, 30, 18, 0),
                range(SectionShift.EVENING, 18, 30, 22, 30))))
                .isInstanceOf(InvalidShiftRangesException.class);
    }

    @Test
    void missingShiftIsRejected() {
        assertThatThrownBy(() -> updater.replaceRanges(List.of(
                range(SectionShift.MORNING, 8, 0, 12, 30),
                range(SectionShift.AFTERNOON, 13, 30, 18, 0))))
                .isInstanceOf(InvalidShiftRangesException.class);
    }

    @Test
    void repeatedShiftIsRejected() {
        assertThatThrownBy(() -> updater.replaceRanges(List.of(
                range(SectionShift.MORNING, 8, 0, 12, 30),
                range(SectionShift.MORNING, 13, 30, 18, 0),
                range(SectionShift.EVENING, 18, 30, 22, 30))))
                .isInstanceOf(InvalidShiftRangesException.class);
    }

    @Test
    void shiftsOutOfChronologicalOrderAreRejected() {
        assertThatThrownBy(() -> updater.replaceRanges(List.of(
                range(SectionShift.MORNING, 18, 30, 22, 30),
                range(SectionShift.AFTERNOON, 13, 30, 18, 0),
                range(SectionShift.EVENING, 8, 0, 12, 30))))
                .isInstanceOf(InvalidShiftRangesException.class);
    }

    @Test
    void turningOffAShiftIsAllowedWhenNoSectionUsesIt() {
        when(shiftRangeRepository.saveAll(anyList())).thenAnswer(call -> call.getArgument(0));
        var requests = List.of(
                range(SectionShift.MORNING, 8, 0, 12, 30),
                range(SectionShift.AFTERNOON, 13, 30, 18, 0),
                new ShiftRangeRequest(SectionShift.EVENING, LocalTime.of(18, 30), LocalTime.of(22, 30), false));

        updater.replaceRanges(requests);

        verify(shiftRangeRepository).saveAll(anyList());
    }

    @Test
    void aChangeThatLeavesSectionsWithoutShiftIsRejectedListingThem() {
        when(impactReader.sectionsLeftWithoutShift(anyList())).thenReturn(List.of("Redes · Com. A", "Álgebra · Com. B"));

        assertThatThrownBy(() -> updater.replaceRanges(valid()))
                .isInstanceOf(ShiftChangeLeavesSectionsWithoutShiftException.class)
                .satisfies(error -> assertThat(((ShiftChangeLeavesSectionsWithoutShiftException) error).details().get("sectionNames"))
                        .isEqualTo(List.of("Redes · Com. A", "Álgebra · Com. B")));
        verify(shiftRangeRepository, never()).saveAll(anyList());
    }

    @Test
    void atLeastOneShiftMustStayOn() {
        var requests = List.of(
                new ShiftRangeRequest(SectionShift.MORNING, LocalTime.of(8, 0), LocalTime.of(12, 30), false),
                new ShiftRangeRequest(SectionShift.AFTERNOON, LocalTime.of(13, 30), LocalTime.of(18, 0), false),
                new ShiftRangeRequest(SectionShift.EVENING, LocalTime.of(18, 30), LocalTime.of(22, 30), false));

        assertThatThrownBy(() -> updater.replaceRanges(requests)).isInstanceOf(InvalidShiftRangesException.class);
    }

    @Test
    void aTurnedOffShiftDoesNotTakePartInTheOverlapCheck() {
        when(shiftRangeRepository.saveAll(anyList())).thenAnswer(call -> call.getArgument(0));
        var requests = List.of(
                range(SectionShift.MORNING, 8, 0, 12, 30),
                new ShiftRangeRequest(SectionShift.AFTERNOON, LocalTime.of(12, 0), LocalTime.of(18, 0), false),
                range(SectionShift.EVENING, 18, 30, 22, 30));

        updater.replaceRanges(requests);

        verify(shiftRangeRepository).saveAll(anyList());
    }
}

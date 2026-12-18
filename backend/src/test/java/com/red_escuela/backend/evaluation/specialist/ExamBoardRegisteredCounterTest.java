package com.red_escuela.backend.evaluation.specialist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.red_escuela.backend.evaluation.repository.ExamBoardRegistrationRepository;
import java.util.List;
import org.junit.jupiter.api.Test;

class ExamBoardRegisteredCounterTest {

    private final ExamBoardRegistrationRepository repository = mock(ExamBoardRegistrationRepository.class);
    private final ExamBoardRegisteredCounter counter = new ExamBoardRegisteredCounter(repository);

    @Test
    void mapsGroupedRowsByBoardId() {
        when(repository.countActiveByExamBoardIds(List.of(1L, 2L, 3L)))
                .thenReturn(List.of(new Object[] {1L, 4L}, new Object[] {3L, 11L}));

        assertThat(counter.countByExamBoardIds(List.of(1L, 2L, 3L))).containsEntry(1L, 4).containsEntry(3L, 11).doesNotContainKey(2L);
    }

    @Test
    void emptyIdsSkipTheQuery() {
        assertThat(counter.countByExamBoardIds(List.of())).isEmpty();

        verifyNoInteractions(repository);
    }
}

package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.domain.CurriculumPlanNotFoundException;
import com.red_escuela.backend.academicstructure.domain.PlanCorrectionType;
import com.red_escuela.backend.academicstructure.dto.PlanCorrectionHistoryEntryResponse;
import com.red_escuela.backend.academicstructure.entity.PlanStructureCorrection;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanRepository;
import com.red_escuela.backend.academicstructure.repository.PlanStructureCorrectionRepository;
import com.red_escuela.backend.identity.api.PersonNameFinder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class PlanCorrectionHistoryReaderTest {

    private static final Long PLAN_ID = 5L;

    private PlanStructureCorrectionRepository correctionRepository;
    private CurriculumPlanRepository planRepository;
    private PersonNameFinder personNameFinder;
    private PlanCorrectionHistoryReader reader;

    @BeforeEach
    void setUp() {
        correctionRepository = Mockito.mock(PlanStructureCorrectionRepository.class);
        planRepository = Mockito.mock(CurriculumPlanRepository.class);
        personNameFinder = Mockito.mock(PersonNameFinder.class);
        reader = new PlanCorrectionHistoryReader(correctionRepository, planRepository, personNameFinder);
    }

    private static PlanStructureCorrection correction(Long id, Long actorPersonId, boolean hardens) {
        return PlanStructureCorrection.builder().id(id).planId(PLAN_ID).actorPersonId(actorPersonId)
                .reason("Error de carga de la resolución").correctionType(PlanCorrectionType.REMOVE_PREREQUISITE)
                .hardens(hardens).fingerprint("f").changeJson("{}").canNowEnrollCount(12).nowFailingCount(3)
                .graduationBrokenCount(1).affectedEnrollmentIds("1,2").createdAt(LocalDateTime.of(2026, 11, 12, 10, 0))
                .build();
    }

    @Test
    void givenUnknownPlan_whenListing_thenPlanNotFound() {
        when(planRepository.existsById(PLAN_ID)).thenReturn(false);

        assertThatThrownBy(() -> reader.listByPlan(PLAN_ID)).isInstanceOf(CurriculumPlanNotFoundException.class);
    }

    @Test
    void givenPlanWithoutCorrections_whenListing_thenEmptyList() {
        when(planRepository.existsById(PLAN_ID)).thenReturn(true);
        when(correctionRepository.findByPlanIdOrderByCreatedAtDesc(PLAN_ID)).thenReturn(List.of());
        when(personNameFinder.findFullNamesByPersonId(Set.of())).thenReturn(Map.of());

        assertThat(reader.listByPlan(PLAN_ID)).isEmpty();
    }

    @Test
    void givenCorrections_whenListing_thenEachEntryCarriesActorNameCountsAndHardens() {
        when(planRepository.existsById(PLAN_ID)).thenReturn(true);
        when(correctionRepository.findByPlanIdOrderByCreatedAtDesc(PLAN_ID))
                .thenReturn(List.of(correction(2L, 40L, true), correction(1L, 41L, false)));
        when(personNameFinder.findFullNamesByPersonId(Set.of(40L, 41L)))
                .thenReturn(Map.of(40L, "Ana Pérez", 41L, "Luis Gómez"));

        List<PlanCorrectionHistoryEntryResponse> history = reader.listByPlan(PLAN_ID);

        assertThat(history).extracting(PlanCorrectionHistoryEntryResponse::id).containsExactly(2L, 1L);
        assertThat(history).extracting(PlanCorrectionHistoryEntryResponse::actorName)
                .containsExactly("Ana Pérez", "Luis Gómez");
        assertThat(history.getFirst().hardens()).isTrue();
        assertThat(history.getFirst().nowFailingCount()).isEqualTo(3);
        assertThat(history.getFirst().reason()).isEqualTo("Error de carga de la resolución");
    }
}

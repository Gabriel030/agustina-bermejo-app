package com.red_escuela.backend.billing.configuration.service;

import com.red_escuela.backend.academicstructure.api.AcademicOfferingFinder;
import com.red_escuela.backend.academicstructure.api.TermRef;
import com.red_escuela.backend.academicstructure.domain.TermType;
import com.red_escuela.backend.billing.planning.domain.SlotWindow;
import com.red_escuela.backend.billing.planning.domain.YearCycle;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Component
public class SlotWindowResolver {
    private final AcademicOfferingFinder academicOfferingFinder;
    private final BillingConfigurationReader configurationReader;

    public SlotWindowResolver(AcademicOfferingFinder academicOfferingFinder, BillingConfigurationReader configurationReader) {
        this.academicOfferingFinder = academicOfferingFinder;
        this.configurationReader = configurationReader;
    }

    public Optional<SlotWindow> windowOf(Long programId, YearCycle cycle, int slot, LocalDate today) {
        Set<TermType> irregularTypes = Set.copyOf(configurationReader.irregularTermTypesEffectiveOn(today).types());
        return windowOfAmong(regularTerms(academicOfferingFinder.findTermsOfProgram(programId), irregularTypes), cycle, slot);
    }

    public static List<TermRef> regularTerms(List<TermRef> programTerms, Set<TermType> irregularTypes) {
        return programTerms.stream()
                .filter(t -> t.enrollmentStart() != null && t.startDate() != null)
                .filter(t -> t.type() == null || !irregularTypes.contains(t.type())).toList();
    }

    public static Optional<SlotWindow> windowOfAmong(List<TermRef> regularTerms, YearCycle cycle, int slot) {
        List<TermRef> inSlot = regularTerms.stream().filter(t -> cycle.slotContains(slot, YearMonth.from(t.startDate()))).toList();
        if (inSlot.isEmpty()) {
            return Optional.empty();
        }
        LocalDate opens = inSlot.stream().map(t -> t.enrollmentStart().toLocalDate()).min(LocalDate::compareTo).orElseThrow();
        LocalDate closes = inSlot.stream()
                .map(t -> t.enrollmentEnd() != null ? t.enrollmentEnd().toLocalDate() : t.startDate().toLocalDate())
                .min(LocalDate::compareTo).orElseThrow();
        return Optional.of(new SlotWindow(opens, closes));
    }
}

package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.dto.ProspectSummaryResponse;
import com.red_escuela.backend.enrollment.entity.ProspectLossReason;
import com.red_escuela.backend.enrollment.entity.ProspectSource;
import com.red_escuela.backend.enrollment.entity.ProspectStage;
import com.red_escuela.backend.enrollment.repository.ProspectFollowUpRepository;
import com.red_escuela.backend.enrollment.repository.ProspectFollowUpRepository.LabelCount;
import com.red_escuela.backend.identity.api.PersonNameFinder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ProspectSummaryReader {

    private static final int MONTHS_SHOWN = 6;
    private static final int DAYS_WITHOUT_CONTACT = 3;

    private final ProspectFollowUpRepository followUpRepository;
    private final PersonNameFinder personNameFinder;
    private final Clock clock;

    public ProspectSummaryReader(ProspectFollowUpRepository followUpRepository, PersonNameFinder personNameFinder,
                                 Clock clock) {
        this.followUpRepository = followUpRepository;
        this.personNameFinder = personNameFinder;
        this.clock = clock;
    }

    public ProspectSummaryResponse summary() {
        LocalDateTime now = LocalDateTime.now(clock);
        Map<String, Long> stages = totals(followUpRepository.countByStage());
        List<ProspectSummaryResponse.StageCount> byStage = Arrays.stream(ProspectStage.values())
                .map(stage -> new ProspectSummaryResponse.StageCount(stage, stages.getOrDefault(stage.name(), 0L))).toList();
        long total = byStage.stream().mapToLong(ProspectSummaryResponse.StageCount::total).sum();
        return new ProspectSummaryResponse(total, byStage, bySource(), byAssignee(),
                followUpRepository.countUnassigned().getTotal(),
                followUpRepository.countNotContactedSince(now.minusDays(DAYS_WITHOUT_CONTACT)).getTotal(),
                registeredByMonth(now.toLocalDate()), lossReasons(), followUpRepository.averageHoursToFirstContact());
    }

    private List<ProspectSummaryResponse.SourceCount> bySource() {
        return followUpRepository.countBySource().stream()
                .map(row -> new ProspectSummaryResponse.SourceCount(
                        row.getLabel() == null ? null : ProspectSource.valueOf(row.getLabel()), row.getTotal()))
                .sorted(Comparator.comparing(ProspectSummaryResponse.SourceCount::total).reversed()).toList();
    }

    private List<ProspectSummaryResponse.AssigneeCount> byAssignee() {
        List<LabelCount> rows = followUpRepository.countByAssignee();
        Map<Long, String> names = personNameFinder.findFullNamesByPersonId(rows.stream()
                .map(row -> Long.valueOf(row.getLabel())).collect(Collectors.toCollection(HashSet::new)));
        return rows.stream().map(row -> {
            Long personId = Long.valueOf(row.getLabel());
            return new ProspectSummaryResponse.AssigneeCount(personId, names.get(personId), row.getTotal());
        }).sorted(Comparator.comparing(ProspectSummaryResponse.AssigneeCount::total).reversed()).toList();
    }

    private List<ProspectSummaryResponse.MonthCount> registeredByMonth(LocalDate today) {
        YearMonth current = YearMonth.from(today);
        Map<String, Long> found = totals(followUpRepository.countRegisteredByMonthSince(
                current.minusMonths(MONTHS_SHOWN - 1L).atDay(1).atStartOfDay()));
        List<ProspectSummaryResponse.MonthCount> months = new ArrayList<>();
        for (int back = MONTHS_SHOWN - 1; back >= 0; back--) {
            String month = current.minusMonths(back).toString();
            months.add(new ProspectSummaryResponse.MonthCount(month, found.getOrDefault(month, 0L)));
        }
        return months;
    }

    private List<ProspectSummaryResponse.LossReasonCount> lossReasons() {
        Map<String, Long> found = totals(followUpRepository.countByLossReason());
        return Arrays.stream(ProspectLossReason.values())
                .map(reason -> new ProspectSummaryResponse.LossReasonCount(reason, found.getOrDefault(reason.name(), 0L)))
                .toList();
    }

    private static Map<String, Long> totals(List<LabelCount> rows) {
        return rows.stream().filter(row -> row.getLabel() != null)
                .collect(Collectors.toMap(LabelCount::getLabel, LabelCount::getTotal, Long::sum));
    }
}

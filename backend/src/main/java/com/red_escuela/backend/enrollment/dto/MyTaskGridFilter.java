package com.red_escuela.backend.enrollment.dto;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public record MyTaskGridFilter(
        String search,
        String description,
        String prospectName,
        Set<MyProspectTaskFilter> due,
        LocalDate dueFrom,
        LocalDate dueTo) {

    public static MyTaskGridFilter of(String search, String description, String prospectName, MyProspectTaskFilter filter,
                                      List<MyProspectTaskFilter> due, LocalDate dueFrom, LocalDate dueTo) {
        Set<MyProspectTaskFilter> merged = new LinkedHashSet<>();
        if (due != null) {
            merged.addAll(due);
        }
        if (filter != null) {
            merged.add(filter);
        }
        return new MyTaskGridFilter(search, description, prospectName, Set.copyOf(merged), dueFrom, dueTo);
    }

    public static MyTaskGridFilter none() {
        return new MyTaskGridFilter(null, null, null, Set.of(), null, null);
    }

    public MyTaskGridFilter withoutDue() {
        return new MyTaskGridFilter(search, description, prospectName, Set.of(), dueFrom, dueTo);
    }
}

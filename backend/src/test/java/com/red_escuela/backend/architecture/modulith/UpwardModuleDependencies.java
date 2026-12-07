package com.red_escuela.backend.architecture.modulith;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public final class UpwardModuleDependencies {

    public static final List<String> LAYERS_BOTTOM_UP = List.of(
            "shared", "identity", "academicstructure", "enrollment", "attendance", "evaluation", "billing",
            "graduation", "announcement", "notification");

    private UpwardModuleDependencies() {
    }

    public static List<String> of(Map<String, Set<String>> dependencies) {
        Map<String, Integer> levels = new TreeMap<>();
        for (int index = 0; index < LAYERS_BOTTOM_UP.size(); index++) {
            levels.put(LAYERS_BOTTOM_UP.get(index), index);
        }
        List<String> upward = new ArrayList<>();
        new TreeMap<>(dependencies).forEach((source, targets) -> targets.stream().sorted().forEach(target -> {
            Integer sourceLevel = levels.get(source);
            Integer targetLevel = levels.get(target);
            if (sourceLevel != null && targetLevel != null && targetLevel > sourceLevel) {
                upward.add(source + " -> " + target);
            }
        }));
        return upward;
    }
}

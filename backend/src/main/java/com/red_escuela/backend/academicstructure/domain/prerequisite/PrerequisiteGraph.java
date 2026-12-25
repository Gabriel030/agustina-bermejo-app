package com.red_escuela.backend.academicstructure.domain.prerequisite;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class PrerequisiteGraph {

    private final Map<Long, Set<Long>> prerequisitesBySubject = new HashMap<>();

    public void addEdge(Long programSubjectId, Long prerequisiteProgramSubjectId) {
        prerequisitesBySubject.computeIfAbsent(programSubjectId, key -> new HashSet<>()).add(prerequisiteProgramSubjectId);
    }

    public boolean wouldCreateCycle(Long programSubjectId, Long prerequisiteProgramSubjectId) {
        Set<Long> visited = new HashSet<>();
        Deque<Long> pending = new ArrayDeque<>();
        pending.push(prerequisiteProgramSubjectId);
        while (!pending.isEmpty()) {
            Long current = pending.pop();
            if (current.equals(programSubjectId)) {
                return true;
            }
            if (visited.add(current)) {
                prerequisitesBySubject.getOrDefault(current, Set.of()).forEach(pending::push);
            }
        }
        return false;
    }
}

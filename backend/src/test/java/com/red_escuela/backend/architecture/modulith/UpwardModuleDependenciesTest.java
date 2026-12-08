package com.red_escuela.backend.architecture.modulith;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class UpwardModuleDependenciesTest {

    @Test
    void reportsEnrollmentDependingOnBilling() {
        Map<String, Set<String>> dependencies = Map.of(
                "enrollment", Set.of("academicstructure", "billing"),
                "billing", Set.of("enrollment"));

        assertThat(UpwardModuleDependencies.of(dependencies)).containsExactly("enrollment -> billing");
    }

    @Test
    void allowsDependenciesOnLowerLayersAndSharedAndSameModule() {
        Map<String, Set<String>> dependencies = Map.of(
                "billing", Set.of("enrollment", "evaluation", "shared", "billing"),
                "enrollment", Set.of("identity"));

        assertThat(UpwardModuleDependencies.of(dependencies)).isEmpty();
    }

    @Test
    void ignoresCompositionModulesOutsideTheLayers() {
        Map<String, Set<String>> dependencies = Map.of(
                "academicrecord", Set.of("billing", "notification"),
                "enrollment", Set.of("academicrecord"));

        assertThat(UpwardModuleDependencies.of(dependencies)).isEmpty();
    }

    @Test
    void reportsEveryUpwardEdgeSortedBySource() {
        Map<String, Set<String>> dependencies = Map.of(
                "identity", Set.of("notification"),
                "attendance", Set.of("evaluation", "enrollment"));

        assertThat(UpwardModuleDependencies.of(dependencies))
                .containsExactly("attendance -> evaluation", "identity -> notification");
    }
}

package com.red_escuela.backend.academicstructure.domain.prerequisite;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PrerequisiteGraphTest {

    @Test
    void anEmptyGraphNeverCreatesACycle() {
        PrerequisiteGraph graph = new PrerequisiteGraph();

        assertThat(graph.wouldCreateCycle(1L, 2L)).isFalse();
    }

    @Test
    void aSubjectRequiringItselfCreatesACycle() {
        PrerequisiteGraph graph = new PrerequisiteGraph();

        assertThat(graph.wouldCreateCycle(1L, 1L)).isTrue();
    }

    @Test
    void reversingADirectPrerequisiteCreatesACycle() {
        PrerequisiteGraph graph = new PrerequisiteGraph();
        graph.addEdge(2L, 1L);

        assertThat(graph.wouldCreateCycle(1L, 2L)).isTrue();
    }

    @Test
    void closingATransitiveChainCreatesACycle() {
        PrerequisiteGraph graph = new PrerequisiteGraph();
        graph.addEdge(3L, 2L);
        graph.addEdge(2L, 1L);

        assertThat(graph.wouldCreateCycle(1L, 3L)).isTrue();
    }

    @Test
    void extendingAChainInTheSameDirectionDoesNotCreateACycle() {
        PrerequisiteGraph graph = new PrerequisiteGraph();
        graph.addEdge(3L, 2L);
        graph.addEdge(2L, 1L);

        assertThat(graph.wouldCreateCycle(4L, 3L)).isFalse();
        assertThat(graph.wouldCreateCycle(3L, 1L)).isFalse();
    }
}

package com.red_escuela.backend.dataimport.importer;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

final class PrerequisiteCycleComponents {

    private final Map<String, Set<String>> graph;
    private final Map<String, Integer> discoveryIndex = new HashMap<>();
    private final Map<String, Integer> lowLink = new HashMap<>();
    private final Map<String, Integer> componentOf = new HashMap<>();
    private final Deque<String> componentStack = new ArrayDeque<>();
    private int nextDiscoveryIndex;
    private int nextComponent;

    private PrerequisiteCycleComponents(Map<String, Set<String>> graph) {
        this.graph = graph;
    }

    static PrerequisiteCycleComponents of(Map<String, Set<String>> graph) {
        PrerequisiteCycleComponents components = new PrerequisiteCycleComponents(graph);
        graph.keySet().forEach(components::visitFrom);
        return components;
    }

    boolean areInTheSameCycle(String first, String second) {
        Integer firstComponent = componentOf.get(first);
        return firstComponent != null && firstComponent.equals(componentOf.get(second));
    }

    private void visitFrom(String root) {
        if (discoveryIndex.containsKey(root)) {
            return;
        }
        Deque<Frame> callStack = new ArrayDeque<>();
        callStack.push(enter(root));
        while (!callStack.isEmpty()) {
            Frame frame = callStack.peek();
            if (frame.successors.hasNext()) {
                String successor = frame.successors.next();
                if (!discoveryIndex.containsKey(successor)) {
                    callStack.push(enter(successor));
                } else if (!componentOf.containsKey(successor)) {
                    lowLink.merge(frame.node, discoveryIndex.get(successor), Math::min);
                }
            } else {
                callStack.pop();
                leave(frame, callStack.peek());
            }
        }
    }

    private Frame enter(String node) {
        discoveryIndex.put(node, nextDiscoveryIndex);
        lowLink.put(node, nextDiscoveryIndex);
        nextDiscoveryIndex++;
        componentStack.push(node);
        return new Frame(node, graph.getOrDefault(node, Set.of()).iterator());
    }

    private void leave(Frame frame, Frame parent) {
        if (lowLink.get(frame.node).equals(discoveryIndex.get(frame.node))) {
            closeComponentAt(frame.node);
        }
        if (parent != null) {
            lowLink.merge(parent.node, lowLink.get(frame.node), Math::min);
        }
    }

    private void closeComponentAt(String root) {
        String member;
        do {
            member = componentStack.pop();
            componentOf.put(member, nextComponent);
        } while (!member.equals(root));
        nextComponent++;
    }

    private record Frame(String node, Iterator<String> successors) {
    }
}

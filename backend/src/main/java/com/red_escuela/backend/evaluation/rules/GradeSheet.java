package com.red_escuela.backend.evaluation.rules;

import com.red_escuela.backend.shared.domain.Grade;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public record GradeSheet(int examsExpected, int courseworkExpected, Map<RuleInstance, Grade> grades) {

    public GradeSheet {
        grades = Map.copyOf(grades);
    }

    public boolean has(RuleInstance instance) {
        return switch (instance.kind()) {
            case EXAM -> instance.number() >= 1 && instance.number() <= examsExpected;
            case COURSEWORK -> instance.number() >= 1 && instance.number() <= courseworkExpected;
            case EXAMS_AVERAGE -> examsExpected > 0;
            case TOTAL_AVERAGE -> examsExpected + courseworkExpected > 0;
            case ABSENCE_TOTAL -> false;
        };
    }

    public List<RuleInstance> missingFor(RuleInstance instance) {
        return baseInstancesBehind(instance).filter(base -> !grades.containsKey(base)).toList();
    }

    public Optional<Grade> gradeOf(RuleInstance instance) {
        if (!missingFor(instance).isEmpty()) {
            return Optional.empty();
        }
        if (instance.isBase()) {
            return Optional.of(grades.get(instance));
        }
        List<Grade> components = baseInstancesBehind(instance).map(grades::get).toList();
        return Grade.average(components);
    }

    private Stream<RuleInstance> baseInstancesBehind(RuleInstance instance) {
        return switch (instance.kind()) {
            case EXAM, COURSEWORK -> Stream.of(instance);
            case EXAMS_AVERAGE -> exams();
            case TOTAL_AVERAGE -> Stream.concat(exams(), coursework());
            case ABSENCE_TOTAL -> Stream.empty();
        };
    }

    private Stream<RuleInstance> exams() {
        return IntStream.rangeClosed(1, examsExpected).mapToObj(RuleInstance::exam);
    }

    private Stream<RuleInstance> coursework() {
        return IntStream.rangeClosed(1, courseworkExpected).mapToObj(RuleInstance::coursework);
    }
}

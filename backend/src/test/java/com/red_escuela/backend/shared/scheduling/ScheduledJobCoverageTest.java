package com.red_escuela.backend.shared.scheduling;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.aspectj.lang.annotation.Around;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.annotation.Scheduled;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class ScheduledJobCoverageTest {

    private static final Map<String, String> PER_INSTANCE_SWEEPS = Map.of(
            "com.red_escuela.backend.academicrecord.specialist.CalendarFeedRateLimiter.evictIdleEntries", "memory sweep of an in-process map: every instance must clean its own",
            "com.red_escuela.backend.config.RequestRateLimitFilter.evictIdleClients", "memory sweep of an in-process map: every instance must clean its own",
            "com.red_escuela.backend.identity.infrastructure.LoginRateLimiter.evictIdleClients", "memory sweep of an in-process map: every instance must clean its own",
            "com.red_escuela.backend.identity.infrastructure.MfaRateLimiter.evictIdle", "memory sweep of an in-process map: every instance must clean its own",
            "com.red_escuela.backend.identity.infrastructure.PasskeyRateLimiter.evictIdle", "memory sweep of an in-process map: every instance must clean its own");

    private static final Map<String, String> CATCHES_THAT_COUNT_NOTHING = Map.of();

    private static final Set<String> BROAD_EXCEPTIONS = Set.of(
            "java.lang.Throwable", "java.lang.Exception", "java.lang.RuntimeException");

    private final JavaClasses classes = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.red_escuela.backend");

    @Test
    void everyScheduledMethodAlsoDeclaresASchedulerLock() {
        List<String> withoutLock = classes.stream()
                .flatMap(javaClass -> javaClass.getMethods().stream())
                .filter(method -> method.isAnnotatedWith(Scheduled.class))
                .filter(method -> !method.isAnnotatedWith(SchedulerLock.class))
                .map(JavaMethod::getFullName)
                .map(name -> name.substring(0, name.indexOf('(')))
                .filter(name -> !PER_INSTANCE_SWEEPS.containsKey(name))
                .toList();

        assertThat(withoutLock).isEmpty();
    }

    @Test
    void theDeclaredExceptionsAreStillScheduledWithoutALock() {
        List<String> actual = classes.stream()
                .flatMap(javaClass -> javaClass.getMethods().stream())
                .filter(method -> method.isAnnotatedWith(Scheduled.class))
                .filter(method -> !method.isAnnotatedWith(SchedulerLock.class))
                .map(JavaMethod::getFullName)
                .map(name -> name.substring(0, name.indexOf('(')))
                .toList();

        assertThat(actual).containsExactlyInAnyOrderElementsOf(PER_INSTANCE_SWEEPS.keySet());
    }

    @Test
    void everyDeclaredExceptionExplainsItsReason() {
        Stream<String> reasons = Stream.concat(PER_INSTANCE_SWEEPS.values().stream(), CATCHES_THAT_COUNT_NOTHING.values().stream());

        assertThat(reasons).noneMatch(String::isBlank);
    }

    @Test
    void theFailureAspectWrapsEveryScheduledMethodThatHoldsALock() throws NoSuchMethodException {
        Around around = ScheduledJobFailureAspect.class
                .getMethod("countFailures", org.aspectj.lang.ProceedingJoinPoint.class)
                .getAnnotation(Around.class);

        assertThat(around.value())
                .contains("@annotation(org.springframework.scheduling.annotation.Scheduled)")
                .contains("@annotation(net.javacrumbs.shedlock.spring.annotation.SchedulerLock)");
    }

    @Test
    void aBroadCatchInAJobCountsTheItemOrIsDeclaredWithItsReason() {
        List<String> catchesThatCountNothing = classes.stream()
                .filter(this::hasScheduledMethod)
                .flatMap(javaClass -> javaClass.getMethods().stream())
                .filter(this::catchesBroadException)
                .filter(method -> !countsFailures(method))
                .map(JavaMethod::getFullName)
                .map(name -> name.substring(0, name.indexOf('(')))
                .toList();

        assertThat(catchesThatCountNothing).containsExactlyInAnyOrderElementsOf(CATCHES_THAT_COUNT_NOTHING.keySet());
    }

    private boolean hasScheduledMethod(JavaClass javaClass) {
        return javaClass.getMethods().stream().anyMatch(method -> method.isAnnotatedWith(Scheduled.class));
    }

    private boolean catchesBroadException(JavaMethod method) {
        return method.getTryCatchBlocks().stream()
                .flatMap(block -> block.getCaughtThrowables().stream())
                .anyMatch(throwable -> BROAD_EXCEPTIONS.contains(throwable.getName()));
    }

    private boolean countsFailures(JavaMethod method) {
        return method.getMethodCallsFromSelf().stream()
                .map(call -> call.getTargetOwner().getName())
                .anyMatch(owner -> owner.equals(ScheduledJobItemCounter.class.getName()) || owner.equals(ScheduledJobFailureCounter.class.getName()));
    }
}

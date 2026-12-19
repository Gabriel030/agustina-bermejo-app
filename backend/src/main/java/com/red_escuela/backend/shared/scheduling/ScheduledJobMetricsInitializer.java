package com.red_escuela.backend.shared.scheduling;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.env.Environment;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.util.ClassUtils;
import org.springframework.util.ReflectionUtils;

import java.time.Clock;
import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.Set;

@Component
@ConditionalOnProperty(name = "app.scheduling.enabled", havingValue = "true", matchIfMissing = true)
public class ScheduledJobMetricsInitializer implements SmartInitializingSingleton {

    private final ConfigurableListableBeanFactory beanFactory;
    private final Environment environment;
    private final ScheduledJobRunRecorder runRecorder;
    private final Clock clock;

    public ScheduledJobMetricsInitializer(ConfigurableListableBeanFactory beanFactory, Environment environment,
                                          ScheduledJobRunRecorder runRecorder, Clock clock) {
        this.beanFactory = beanFactory;
        this.environment = environment;
        this.runRecorder = runRecorder;
        this.clock = clock;
    }

    @Override
    public void afterSingletonsInstantiated() {
        ZonedDateTime now = ZonedDateTime.now(clock);
        for (String beanName : beanFactory.getBeanNamesForType(Object.class, false, false)) {
            Class<?> type = beanFactory.getType(beanName, false);
            if (type == null) {
                continue;
            }
            Class<?> userClass = ClassUtils.getUserClass(type);
            ReflectionUtils.doWithMethods(userClass, method -> register(userClass, method, now), method -> isLockedScheduled(method));
        }
    }

    private boolean isLockedScheduled(java.lang.reflect.Method method) {
        return AnnotatedElementUtils.hasAnnotation(method, Scheduled.class) && AnnotatedElementUtils.hasAnnotation(method, SchedulerLock.class);
    }

    private void register(Class<?> userClass, java.lang.reflect.Method method, ZonedDateTime now) {
        Set<Scheduled> schedules = AnnotatedElementUtils.getMergedRepeatableAnnotations(method, Scheduled.class);
        Duration expected = null;
        for (Scheduled scheduled : schedules) {
            Duration gap = ScheduleInterval.longestGap(scheduled, environment, now).orElse(null);
            if (gap != null && (expected == null || gap.compareTo(expected) < 0)) {
                expected = gap;
            }
        }
        runRecorder.registerJob(userClass.getSimpleName(), expected);
    }
}

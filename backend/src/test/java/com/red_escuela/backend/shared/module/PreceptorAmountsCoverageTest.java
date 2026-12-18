package com.red_escuela.backend.shared.module;

import static org.assertj.core.api.Assertions.assertThat;

import com.red_escuela.backend.shared.domain.Money;
import java.lang.reflect.Method;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.ResolvableType;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

class PreceptorAmountsCoverageTest {

    @Test
    void everyReadResponseCarryingAmountsInAHidingControllerIsCatalogPriced() throws Exception {
        List<String> uncovered = new ArrayList<>();
        for (Class<?> controller : hidingControllers()) {
            for (Method method : controller.getDeclaredMethods()) {
                if (!isRead(method)) {
                    continue;
                }
                ResolvableType returnType = ResolvableType.forMethodReturnType(method, controller);
                Class<?> responseType = unwrap(returnType).resolve(Object.class);
                if (carriesAmounts(responseType, new HashSet<>()) && !CatalogPriced.class.isAssignableFrom(responseType)) {
                    uncovered.add(controller.getSimpleName() + "." + method.getName() + " -> " + responseType.getSimpleName());
                }
            }
        }

        assertThat(uncovered).isEmpty();
    }

    @Test
    void hidingControllersExist() throws Exception {
        assertThat(hidingControllers()).extracting(Class::getSimpleName)
                .contains("ProgramController", "CourseController", "EnrollmentFeeController",
                        "ProgramEnrollmentApplicationReviewController");
    }

    private static boolean isRead(Method method) {
        return AnnotatedElementUtils.hasAnnotation(method, GetMapping.class)
                || (AnnotatedElementUtils.hasAnnotation(method, RequestMapping.class)
                        && !AnnotatedElementUtils.hasAnnotation(method, org.springframework.web.bind.annotation.PostMapping.class)
                        && !AnnotatedElementUtils.hasAnnotation(method, org.springframework.web.bind.annotation.PutMapping.class)
                        && !AnnotatedElementUtils.hasAnnotation(method, org.springframework.web.bind.annotation.PatchMapping.class)
                        && !AnnotatedElementUtils.hasAnnotation(method, org.springframework.web.bind.annotation.DeleteMapping.class));
    }

    private static List<Class<?>> hidingControllers() throws ClassNotFoundException {
        ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(HidesAmountsFromPreceptor.class));
        List<Class<?>> classes = new ArrayList<>();
        for (BeanDefinition definition : scanner.findCandidateComponents("com.red_escuela.backend")) {
            classes.add(Class.forName(definition.getBeanClassName()));
        }
        return classes;
    }

    private static ResolvableType unwrap(ResolvableType type) {
        Class<?> raw = type.resolve(Object.class);
        boolean wrapper = ResponseEntity.class.isAssignableFrom(raw) || Page.class.isAssignableFrom(raw)
                || Collection.class.isAssignableFrom(raw) || Optional.class.isAssignableFrom(raw);
        return wrapper ? unwrap(type.getGeneric(0)) : type;
    }

    private static boolean carriesAmounts(Class<?> type, Set<Class<?>> visited) {
        if (type == null || !type.getName().startsWith("com.red_escuela") || !visited.add(type)) {
            return false;
        }
        if (Money.class.equals(type)) {
            return true;
        }
        if (type.isRecord()) {
            return Arrays.stream(type.getRecordComponents()).anyMatch(component -> componentCarriesAmounts(component, visited));
        }
        return Arrays.stream(type.getDeclaredFields()).anyMatch(field -> fieldCarriesAmounts(ResolvableType.forField(field), visited));
    }

    private static boolean componentCarriesAmounts(RecordComponent component, Set<Class<?>> visited) {
        return fieldCarriesAmounts(ResolvableType.forType(component.getGenericType()), visited);
    }

    private static boolean fieldCarriesAmounts(ResolvableType type, Set<Class<?>> visited) {
        Class<?> raw = type.resolve(Object.class);
        if (Collection.class.isAssignableFrom(raw)) {
            return carriesAmounts(type.getGeneric(0).resolve(Object.class), visited);
        }
        return carriesAmounts(raw, visited);
    }
}

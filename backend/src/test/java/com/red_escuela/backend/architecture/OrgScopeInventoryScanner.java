package com.red_escuela.backend.architecture;

import com.red_escuela.backend.shared.permission.RequiresPermission;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.ResolvableType;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.lang.reflect.Method;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

final class OrgScopeInventoryScanner {

    record Endpoint(String path, String controller, String method, Set<String> returnedTypes, boolean gated) {

        String key() {
            return "GET " + path;
        }
    }

    enum Entity {
        PERSON("identity", List.of("Person", "Staff", "Instructor", "Preceptor", "Teacher", "Director"), List.of("/staff", "/instructors", "/preceptor")),
        STUDENT("academic", List.of("Student", "Prospect", "Applicant"), List.of("/students", "/prospects", "attendance", "grade")),
        ENROLLMENT("academic", List.of("Enrollment"), List.of("enrollment")),
        SECTION("academic", List.of("Section", "Commission"), List.of("section")),
        PAYMENT("billing", List.of("Payment", "Receipt", "Invoice", "Refund", "CreditNote", "Debtor", "Charge", "Installment"), List.of("payment", "invoice", "refund", "credit", "debtor", "receipt"));

        private final String family;
        private final List<String> typeKeywords;
        private final List<String> pathKeywords;

        Entity(String family, List<String> typeKeywords, List<String> pathKeywords) {
            this.family = family;
            this.typeKeywords = typeKeywords;
            this.pathKeywords = pathKeywords;
        }

        String family() {
            return family;
        }

        boolean matches(Endpoint endpoint) {
            boolean byType = endpoint.returnedTypes().stream().anyMatch(name -> typeKeywords.stream().anyMatch(name::contains));
            boolean byPath = pathKeywords.stream().anyMatch(endpoint.path()::contains);
            return byType || byPath;
        }
    }

    private static final String ROOT = "com.red_escuela.backend";
    private static final int MAX_DEPTH = 3;
    private static final String PLATFORM_PREFIX = "/platform";

    private OrgScopeInventoryScanner() {
    }

    static List<Endpoint> scanGetEndpoints() {
        List<Endpoint> endpoints = new ArrayList<>();
        for (Class<?> controller : controllers()) {
            String prefix = classPrefix(controller);
            for (Method method : controller.getDeclaredMethods()) {
                GetMapping mapping = AnnotatedElementUtils.findMergedAnnotation(method, GetMapping.class);
                if (mapping != null) {
                    endpoints.addAll(endpointsOf(controller, method, prefix, mapping));
                }
            }
        }
        endpoints.sort(Comparator.comparing(Endpoint::path));
        return endpoints;
    }

    static Set<Entity> entitiesOf(Endpoint endpoint) {
        if (endpoint.path().startsWith(PLATFORM_PREFIX)) {
            return new TreeSet<>();
        }
        Set<Entity> entities = new TreeSet<>();
        for (Entity entity : Entity.values()) {
            if (entity.matches(endpoint)) {
                entities.add(entity);
            }
        }
        return entities;
    }

    private static List<Endpoint> endpointsOf(Class<?> controller, Method method, String prefix, GetMapping mapping) {
        String[] paths = mapping.value().length > 0 ? mapping.value() : mapping.path();
        Set<String> types = returnedTypes(method);
        boolean gated = isGated(controller, method);
        List<String> suffixes = paths.length == 0 ? List.of("") : List.of(paths);
        return suffixes.stream()
                .map(suffix -> new Endpoint(normalize(prefix + suffix), controller.getSimpleName(), method.getName(), types, gated))
                .toList();
    }

    private static boolean isGated(Class<?> controller, Method method) {
        return AnnotatedElementUtils.hasAnnotation(method, RequiresPermission.class)
                || AnnotatedElementUtils.hasAnnotation(controller, RequiresPermission.class)
                || AnnotatedElementUtils.hasAnnotation(method, PreAuthorize.class)
                || AnnotatedElementUtils.hasAnnotation(controller, PreAuthorize.class);
    }

    private static List<Class<?>> controllers() {
        ClassPathScanningCandidateComponentProvider provider = new ClassPathScanningCandidateComponentProvider(false);
        provider.addIncludeFilter(new AnnotationTypeFilter(RestController.class));
        List<Class<?>> controllers = new ArrayList<>();
        for (BeanDefinition definition : provider.findCandidateComponents(ROOT)) {
            Class<?> controller = load(definition.getBeanClassName());
            if (isMainClass(controller)) {
                controllers.add(controller);
            }
        }
        return controllers;
    }

    private static boolean isMainClass(Class<?> type) {
        String location = type.getProtectionDomain().getCodeSource().getLocation().getPath();
        return !location.contains("test-classes");
    }

    private static Class<?> load(String className) {
        try {
            return Class.forName(className);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String classPrefix(Class<?> controller) {
        RequestMapping mapping = AnnotatedElementUtils.findMergedAnnotation(controller, RequestMapping.class);
        if (mapping == null || mapping.value().length == 0) {
            return "";
        }
        return mapping.value()[0];
    }

    private static String normalize(String path) {
        String normalized = path.replaceAll("/{2,}", "/");
        if (normalized.length() > 1 && normalized.endsWith("/")) {
            return normalized.substring(0, normalized.length() - 1);
        }
        return normalized.isEmpty() ? "/" : normalized;
    }

    private static Set<String> returnedTypes(Method method) {
        Set<String> names = new LinkedHashSet<>();
        collect(ResolvableType.forMethodReturnType(method), names, new HashSet<>(), 0);
        return names;
    }

    private static void collect(ResolvableType type, Set<String> names, Set<Class<?>> visited, int depth) {
        Class<?> raw = type.resolve();
        if (raw == null || depth > MAX_DEPTH) {
            return;
        }
        if (raw.getName().startsWith(ROOT)) {
            names.add(raw.getSimpleName());
        }
        for (ResolvableType argument : type.getGenerics()) {
            collect(argument, names, visited, depth);
        }
        if (raw.getName().startsWith(ROOT) && visited.add(raw)) {
            componentsOf(raw).forEach(component -> collect(component, names, visited, depth + 1));
        }
    }

    private static List<ResolvableType> componentsOf(Class<?> type) {
        return Optional.ofNullable(type.getRecordComponents())
                .map(components -> java.util.Arrays.stream(components).map(OrgScopeInventoryScanner::componentType).toList())
                .orElse(List.of());
    }

    private static ResolvableType componentType(RecordComponent component) {
        return ResolvableType.forType(component.getGenericType());
    }
}

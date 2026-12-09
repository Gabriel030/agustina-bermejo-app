package com.red_escuela.backend.architecture;

import com.red_escuela.backend.shared.permission.PermissionGate;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import com.red_escuela.backend.shared.permission.RequiresPermissionWithoutInheritance;
import com.tngtech.archunit.core.domain.JavaAnnotation;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaCodeUnit;
import com.tngtech.archunit.core.domain.JavaMethodCall;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import org.springframework.security.access.prepost.PreAuthorize;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.codeUnits;

public final class PermissionRules {

    static final Path MAIN_SOURCE_ROOT = Path.of("src/main/java");

    private static final Pattern ROLE_DECISION = Pattern.compile("\\bhas(Any)?(Role|Authority)\\(");

    private static final Pattern ROLE_LITERAL = Pattern.compile(
            "\"[^\"\\n]*ROLE_(?:DIRECTOR|SUBDIRECTOR|ADMINISTRATIVO|PRECEPTOR|DOCENTE|ALUMNO|PLATFORM_ADMIN)?(?![A-Z_])[^\"\\n]*\"");

    private static final Pattern FIXED_ROLE_OUTSIDE_THE_GRID = Pattern.compile("\\bhasRole\\('(ALUMNO|PLATFORM_ADMIN)'\\)");

    private static final Pattern FIXED_SELF_SERVICE_ROLE = Pattern.compile("\\bhasRole\\('DOCENTE'\\)");

    private static final String SELF_SERVICE_PATH_PREFIX = "/me";

    private static final String MAPPING_PACKAGE = "org.springframework.web.bind.annotation.";

    private static final String[] AUTHENTICATION_PACKAGES = {"..shared.permission..", "..config.."};

    private PermissionRules() {
    }

    public static ArchRule noPreAuthorizeDecidesByRole() {
        return classes()
                .should(notDecideByRoleInPreAuthorize())
                .because("access is decided by the permission grid through @RequiresPermission, never by a role expression in @PreAuthorize");
    }

    public static ArchRule noPermissionGateCallCarriesLegacyRoles() {
        return codeUnits()
                .should(notCarryLegacyRoles())
                .because("the permission grid is the only source of authorization, so legacyRoles must stay empty and the gate is called without roles");
    }

    public static ArchRule noRoleLiteralOutsideAuthentication(Path sourceRoot) {
        return classes()
                .that().resideOutsideOfPackages(AUTHENTICATION_PACKAGES)
                .should(notContainRoleLiteral(sourceRoot))
                .because("deciding by a ROLE_ literal bypasses the permission grid; only shared.permission and the authentication wiring may name roles");
    }

    private static ArchCondition<JavaClass> notDecideByRoleInPreAuthorize() {
        return new ArchCondition<>("not decide by role in @PreAuthorize") {
            @Override
            public void check(JavaClass javaClass, ConditionEvents events) {
                List<String> classPaths = mappedPathsOf(javaClass.getAnnotations());
                reportIfDecidesByRole(javaClass.getAnnotations(), javaClass.getName(), javaClass, allUnderSelfService(classPaths), events);
                javaClass.getMethods().forEach(method -> reportIfDecidesByRole(method.getAnnotations(), method.getFullName(), method,
                        allUnderSelfService(effectivePaths(classPaths, mappedPathsOf(method.getAnnotations()))), events));
            }
        };
    }

    private static void reportIfDecidesByRole(Set<? extends JavaAnnotation<?>> annotations, String owner, Object location, boolean selfService, ConditionEvents events) {
        if (annotations.stream().anyMatch(annotation -> decidesByRole(annotation, selfService, new HashSet<>()))) {
            events.add(SimpleConditionEvent.violated(location, owner + " decides by role in @PreAuthorize"));
        }
    }

    private static boolean decidesByRole(JavaAnnotation<?> annotation, boolean selfService, Set<String> visited) {
        String typeName = annotation.getRawType().getName();
        if (typeName.equals(PreAuthorize.class.getName())) {
            Object value = annotation.get("value").orElse("");
            String expression = FIXED_ROLE_OUTSIDE_THE_GRID.matcher(String.valueOf(value)).replaceAll("");
            if (selfService) {
                expression = FIXED_SELF_SERVICE_ROLE.matcher(expression).replaceAll("");
            }
            return ROLE_DECISION.matcher(expression).find();
        }
        if (typeName.startsWith("java.lang.annotation") || !visited.add(typeName)) {
            return false;
        }
        return annotation.getRawType().getAnnotations().stream().anyMatch(meta -> decidesByRole(meta, selfService, visited));
    }

    private static List<String> mappedPathsOf(Set<? extends JavaAnnotation<?>> annotations) {
        return annotations.stream()
                .filter(annotation -> annotation.getRawType().getName().startsWith(MAPPING_PACKAGE) && annotation.getRawType().getSimpleName().endsWith("Mapping"))
                .flatMap(annotation -> {
                    List<String> paths = Stream.of("value", "path").flatMap(property -> pathsOf(annotation, property)).toList();
                    return paths.isEmpty() ? Stream.of("") : paths.stream();
                })
                .toList();
    }

    private static List<String> effectivePaths(List<String> classPaths, List<String> methodPaths) {
        if (methodPaths.isEmpty()) {
            return List.of();
        }
        List<String> prefixes = classPaths.isEmpty() ? List.of("") : classPaths;
        return prefixes.stream().flatMap(prefix -> methodPaths.stream().map(path -> prefix + path)).toList();
    }

    private static boolean allUnderSelfService(List<String> paths) {
        return !paths.isEmpty() && paths.stream()
                .allMatch(path -> path.equals(SELF_SERVICE_PATH_PREFIX) || path.startsWith(SELF_SERVICE_PATH_PREFIX + "/"));
    }

    private static Stream<String> pathsOf(JavaAnnotation<?> annotation, String property) {
        return annotation.get(property).stream().flatMap(value -> value instanceof Object[] values
                ? Stream.of(values).map(String::valueOf)
                : Stream.of(String.valueOf(value)));
    }

    private static ArchCondition<JavaCodeUnit> notCarryLegacyRoles() {
        return new ArchCondition<>("not carry legacy roles") {
            @Override
            public void check(JavaCodeUnit codeUnit, ConditionEvents events) {
                for (JavaAnnotation<?> annotation : codeUnit.getAnnotations()) {
                    if (carriesLegacyRoles(annotation)) {
                        events.add(SimpleConditionEvent.violated(codeUnit, codeUnit.getFullName() + " declares legacyRoles"));
                    }
                }
                if (!codeUnit.getOwner().getPackageName().startsWith(ArchitectureRules.ROOT + ".shared.permission")) {
                    for (JavaMethodCall call : codeUnit.getMethodCallsFromSelf()) {
                        if (callsGateWithLegacyRoles(call)) {
                            events.add(SimpleConditionEvent.violated(call, codeUnit.getFullName() + " calls PermissionGate with legacy roles"));
                        }
                    }
                }
            }
        };
    }

    private static boolean carriesLegacyRoles(JavaAnnotation<?> annotation) {
        String typeName = annotation.getRawType().getName();
        boolean gateAnnotation = typeName.equals(RequiresPermission.class.getName())
                || typeName.equals(RequiresPermissionWithoutInheritance.class.getName());
        return gateAnnotation && !String.valueOf(annotation.get("legacyRoles").orElse("")).isEmpty();
    }

    private static boolean callsGateWithLegacyRoles(JavaMethodCall call) {
        boolean gateMethod = call.getTargetOwner().isEquivalentTo(PermissionGate.class)
                && (call.getName().equals("allows") || call.getName().equals("allowsWithoutInheritance"));
        return gateMethod && call.getTarget().getRawParameterTypes().size() == 3;
    }

    private static ArchCondition<JavaClass> notContainRoleLiteral(Path sourceRoot) {
        return new ArchCondition<>("not contain a ROLE_ literal") {
            @Override
            public void check(JavaClass javaClass, ConditionEvents events) {
                if (javaClass.getEnclosingClass().isPresent()) {
                    return;
                }
                Path file = sourceRoot.resolve(javaClass.getName().replace('.', '/') + ".java");
                if (!Files.exists(file)) {
                    return;
                }
                for (String literal : roleLiteralsIn(file)) {
                    events.add(SimpleConditionEvent.violated(javaClass, javaClass.getName() + " contains the literal " + literal));
                }
            }
        };
    }

    static Set<String> roleLiteralsIn(Path file) {
        try {
            Set<String> literals = new LinkedHashSet<>();
            Matcher matcher = ROLE_LITERAL.matcher(Files.readString(file));
            while (matcher.find()) {
                literals.add(matcher.group());
            }
            return literals;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}

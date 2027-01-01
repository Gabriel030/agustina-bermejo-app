package com.red_escuela.backend.architecture;

import com.tngtech.archunit.core.domain.JavaAnnotation;
import com.tngtech.archunit.core.domain.JavaClass;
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
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

public final class PermissionRules {

    static final Path MAIN_SOURCE_ROOT = Path.of("src/main/java");

    private static final Pattern ROLE_DECISION = Pattern.compile("\\bhas(Any)?(Role|Authority)\\(");

    private static final Pattern ROLE_LITERAL = Pattern.compile(
            "\"[^\"\\n]*ROLE_(?:DIRECTOR|SUBDIRECTOR|ADMINISTRATIVO|PRECEPTOR|DOCENTE|ALUMNO|PLATFORM_ADMIN)?(?![A-Z_])[^\"\\n]*\"");

    private static final Pattern FIXED_ROLE_OUTSIDE_THE_GRID = Pattern.compile("\\bhasRole\\('(ALUMNO|PLATFORM_ADMIN)'\\)");

    private static final String[] AUTHENTICATION_PACKAGES = {"..shared.permission..", "..config.."};

    private PermissionRules() {
    }

    public static ArchRule noPreAuthorizeDecidesByRole() {
        return classes()
                .should(notDecideByRoleInPreAuthorize())
                .because("access is decided by the permission grid through @RequiresPermission, never by a role expression in @PreAuthorize");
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
                reportIfDecidesByRole(javaClass.getAnnotations(), javaClass.getName(), javaClass, events);
                javaClass.getMethods().forEach(method -> reportIfDecidesByRole(method.getAnnotations(), method.getFullName(), method, events));
            }
        };
    }

    private static void reportIfDecidesByRole(Set<? extends JavaAnnotation<?>> annotations, String owner, Object location, ConditionEvents events) {
        if (annotations.stream().anyMatch(annotation -> decidesByRole(annotation, new HashSet<>()))) {
            events.add(SimpleConditionEvent.violated(location, owner + " decides by role in @PreAuthorize"));
        }
    }

    private static boolean decidesByRole(JavaAnnotation<?> annotation, Set<String> visited) {
        String typeName = annotation.getRawType().getName();
        if (typeName.equals(PreAuthorize.class.getName())) {
            Object value = annotation.get("value").orElse("");
            String expression = FIXED_ROLE_OUTSIDE_THE_GRID.matcher(String.valueOf(value)).replaceAll("");
            return ROLE_DECISION.matcher(expression).find();
        }
        if (typeName.startsWith("java.lang.annotation") || !visited.add(typeName)) {
            return false;
        }
        return annotation.getRawType().getAnnotations().stream().anyMatch(meta -> decidesByRole(meta, visited));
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

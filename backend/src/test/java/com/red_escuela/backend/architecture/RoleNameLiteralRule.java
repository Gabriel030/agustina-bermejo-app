package com.red_escuela.backend.architecture;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

public final class RoleNameLiteralRule {

    static final Path MAIN_SOURCE_ROOT = Path.of("src/main/java");

    private static final Pattern ROLE_NAME_LITERAL = Pattern.compile(
            "\"(DIRECTOR|SUBDIRECTOR|ADMINISTRATIVO|PRECEPTOR|DOCENTE|ALUMNO|PLATFORM_ADMIN)\"");

    private static final String[] EXEMPT_PACKAGES = {"..demo..", "..shared.role.."};

    private RoleNameLiteralRule() {
    }

    public static ArchRule noRoleNameLiteralOutsideFixedRoles(Path sourceRoot) {
        return classes()
                .that().resideOutsideOfPackages(EXEMPT_PACKAGES)
                .should(notContainRoleNameLiteral(sourceRoot))
                .because("a role is decided by permission or trait, never by its name; only FixedRoles and SeedRoles may name roles");
    }

    private static ArchCondition<JavaClass> notContainRoleNameLiteral(Path sourceRoot) {
        return new ArchCondition<>("not contain a role name literal") {
            @Override
            public void check(JavaClass javaClass, ConditionEvents events) {
                if (javaClass.getEnclosingClass().isPresent()) {
                    return;
                }
                Path file = sourceRoot.resolve(javaClass.getName().replace('.', '/') + ".java");
                if (!Files.exists(file)) {
                    return;
                }
                for (String literal : roleNameLiteralsIn(file)) {
                    events.add(SimpleConditionEvent.violated(javaClass, javaClass.getName() + " contains the role name literal " + literal));
                }
            }
        };
    }

    static Set<String> roleNameLiteralsIn(Path file) {
        try {
            Set<String> literals = new LinkedHashSet<>();
            Matcher matcher = ROLE_NAME_LITERAL.matcher(Files.readString(file));
            while (matcher.find()) {
                literals.add(matcher.group());
            }
            return literals;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}

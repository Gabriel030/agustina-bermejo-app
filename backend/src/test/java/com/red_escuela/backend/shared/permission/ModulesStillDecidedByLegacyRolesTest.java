package com.red_escuela.backend.shared.permission;

import com.tngtech.archunit.core.domain.JavaAnnotation;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class ModulesStillDecidedByLegacyRolesTest {

    private final ModulesStillDecidedByLegacyRoles registry = new ModulesStillDecidedByLegacyRoles();

    @Test
    void everyModuleThatStillDeclaresLegacyRolesIsListedAsStillDecidedByThem() {
        Set<String> unlisted = modulesDeclaringLegacyRoles().stream().filter(module -> !registry.contains(module)).collect(Collectors.toCollection(TreeSet::new));

        assertThat(unlisted).as("modules with legacyRoles missing from ModulesStillDecidedByLegacyRoles (gate calls with legacy roles are not seen by this scan, the frozen ArchUnit rule covers them)").isEmpty();
    }

    @Test
    void everyListedModuleStillDeclaresLegacyRolesSoRetiredModulesAreRemovedFromTheList() {
        Set<String> declaring = modulesDeclaringLegacyRoles();
        Set<String> stale = registry.all().stream().filter(module -> !declaring.contains(module)).collect(Collectors.toCollection(TreeSet::new));

        assertThat(stale).as("modules listed as still decided by legacyRoles that no longer declare any (annotations only, gate calls with legacy roles are not seen)").isEmpty();
    }

    private static Set<String> modulesDeclaringLegacyRoles() {
        Set<String> modules = new TreeSet<>();
        for (JavaClass javaClass : new ClassFileImporter().withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.red_escuela.backend")) {
            Stream.concat(javaClass.getAnnotations().stream(), javaClass.getMethods().stream().flatMap(method -> method.getAnnotations().stream()))
                    .filter(ModulesStillDecidedByLegacyRolesTest::declaresLegacyRoles)
                    .map(annotation -> String.valueOf(annotation.get("code").orElse("")))
                    .map(code -> code.substring(0, code.indexOf('.')))
                    .forEach(modules::add);
        }
        return modules;
    }

    @Test
    void migratedModulesAreNotListed() {
        assertThat(List.of("identity", "audit", "announcement", "dataimport", "platform", "notification", "attendance", "academicstructure", "analytics", "billing", "enrollment", "evaluation", "graduation", "certificate", "document"))
                .noneMatch(registry::contains);
    }

    private static boolean declaresLegacyRoles(JavaAnnotation<?> annotation) {
        String type = annotation.getRawType().getName();
        return (type.equals(RequiresPermission.class.getName()) || type.equals(RequiresPermissionWithoutInheritance.class.getName()))
                && !String.valueOf(annotation.get("legacyRoles").orElse("")).isEmpty();
    }
}

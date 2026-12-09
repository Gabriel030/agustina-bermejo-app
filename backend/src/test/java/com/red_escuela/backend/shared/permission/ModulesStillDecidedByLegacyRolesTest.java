package com.red_escuela.backend.shared.permission;

import com.tngtech.archunit.core.domain.JavaAnnotation;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class ModulesStillDecidedByLegacyRolesTest {

    private final ModulesStillDecidedByLegacyRoles registry = new ModulesStillDecidedByLegacyRoles();

    @Test
    void everyModuleThatStillDeclaresLegacyRolesIsListedAsStillDecidedByThem() {
        List<String> unlisted = new ArrayList<>();
        for (JavaClass javaClass : new ClassFileImporter().withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.red_escuela.backend")) {
            Stream.concat(javaClass.getAnnotations().stream(), javaClass.getMethods().stream().flatMap(method -> method.getAnnotations().stream()))
                    .filter(ModulesStillDecidedByLegacyRolesTest::declaresLegacyRoles)
                    .map(annotation -> String.valueOf(annotation.get("code").orElse("")))
                    .map(code -> code.substring(0, code.indexOf('.')))
                    .filter(module -> !registry.contains(module))
                    .forEach(module -> unlisted.add(javaClass.getName() + " -> " + module));
        }
        assertThat(unlisted).isEmpty();
    }

    @Test
    void migratedModulesAreNotListed() {
        assertThat(List.of("identity", "audit", "announcement", "dataimport", "platform", "notification", "attendance", "academicstructure"))
                .noneMatch(registry::contains);
    }

    private static boolean declaresLegacyRoles(JavaAnnotation<?> annotation) {
        String type = annotation.getRawType().getName();
        return (type.equals(RequiresPermission.class.getName()) || type.equals(RequiresPermissionWithoutInheritance.class.getName()))
                && !String.valueOf(annotation.get("legacyRoles").orElse("")).isEmpty();
    }
}

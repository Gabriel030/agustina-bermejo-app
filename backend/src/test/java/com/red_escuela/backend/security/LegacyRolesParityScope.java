package com.red_escuela.backend.security;

import com.red_escuela.backend.shared.permission.RequiresPermission;
import com.red_escuela.backend.shared.permission.RequiresPermissionWithoutInheritance;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.method.HandlerMethod;

import java.util.Set;

final class LegacyRolesParityScope {

    private static final String GATE_EXPRESSION = "@permissionGate";

    private LegacyRolesParityScope() {
    }

    private static final Set<String> HANDLERS_GATED_IN_THE_SERVICE = Set.of(
            "AnnualUpfrontTermsController#viewCurrentTerms", "AnnualUpfrontTermsController#viewTermsOfVersion");

    static boolean comparesLegacyAgainstEnforce(HandlerMethod handler) {
        if (HANDLERS_GATED_IN_THE_SERVICE.contains(handler.getBeanType().getSimpleName() + "#" + handler.getMethod().getName())) {
            return false;
        }
        RequiresPermission onMethod = AnnotatedElementUtils.findMergedAnnotation(handler.getMethod(), RequiresPermission.class);
        if (onMethod != null) {
            return !onMethod.legacyRoles().isEmpty();
        }
        RequiresPermissionWithoutInheritance onMethodWithout = AnnotatedElementUtils.findMergedAnnotation(handler.getMethod(), RequiresPermissionWithoutInheritance.class);
        if (onMethodWithout != null) {
            return !onMethodWithout.legacyRoles().isEmpty();
        }
        RequiresPermission onType = AnnotatedElementUtils.findMergedAnnotation(handler.getBeanType(), RequiresPermission.class);
        if (onType != null) {
            return !onType.legacyRoles().isEmpty();
        }
        RequiresPermissionWithoutInheritance onTypeWithout = AnnotatedElementUtils.findMergedAnnotation(handler.getBeanType(), RequiresPermissionWithoutInheritance.class);
        if (onTypeWithout != null) {
            return !onTypeWithout.legacyRoles().isEmpty();
        }
        PreAuthorize expression = AnnotatedElementUtils.findMergedAnnotation(handler.getMethod(), PreAuthorize.class);
        if (expression == null) {
            expression = AnnotatedElementUtils.findMergedAnnotation(handler.getBeanType(), PreAuthorize.class);
        }
        return expression == null || !expression.value().contains(GATE_EXPRESSION);
    }
}

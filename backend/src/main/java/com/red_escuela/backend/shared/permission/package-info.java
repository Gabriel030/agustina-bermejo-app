/**
 * <b>Qué es</b>: la compuerta de permisos por rol que convive con los {@code @PreAuthorize} históricos mientras cada módulo migra.
 *
 * <p>Un {@code legacyRoles} vacío (el valor por defecto) significa que no hay regla vieja: en los modos {@code LEGACY} y {@code SHADOW} la compuerta deniega todo y solo en {@code ENFORCE} decide la grilla.
 *
 * <p><b>Expone</b>: {@code PermissionGate}, {@code @RequiresPermission}, {@code @RequiresPermissionWithoutInheritance}, {@code RoleInheritance}, {@code PermissionPolicyStore} y {@code PermissionDiscrepancySink}.
 *
 * <p><b>No hacer</b>: leer tablas de otro módulo; decidir propiedad de recursos; delegar permisos fijos del Director.
 *
 * <p><b>Ejemplo</b>: {@code @RequiresPermission(code = "announcement.create")}.
 */
package com.red_escuela.backend.shared.permission;

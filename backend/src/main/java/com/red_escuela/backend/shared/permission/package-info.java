/**
 * <b>Qué es</b>: la compuerta de permisos: la grilla de permisos por rol es la única fuente de autorización de los endpoints protegidos con {@code @RequiresPermission}.
 *
 * <p><b>Expone</b>: {@code PermissionGate}, {@code @RequiresPermission}, {@code @RequiresPermissionWithoutInheritance}, {@code RoleInheritance}, y {@code PermissionPolicyStore}.
 *
 * <p><b>No hacer</b>: leer tablas de otro módulo; decidir propiedad de recursos; delegar permisos fijos del Director.
 *
 * <p><b>Ejemplo</b>: {@code @RequiresPermission(code = "announcement.create")}.
 */
package com.red_escuela.backend.shared.permission;

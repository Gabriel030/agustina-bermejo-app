/**
 * <b>Qué es</b>: la compuerta de permisos: la grilla de permisos por rol es la única fuente de autorización de los endpoints protegidos con {@code @RequiresPermission}.
 *
 * <p><b>Expone</b>: {@code PermissionGate}, {@code @RequiresPermission}, {@code @RequiresPermissionWithoutInheritance}, {@code PermissionPolicyStore}, {@code PersonPermissionSnapshotCache} y el puerto {@code PersonPermissionExtensionSource} (lo implementa identity).
 *
 * <p><b>No hacer</b>: leer tablas de otro módulo; decidir propiedad de recursos; delegar permisos fijos del Director.
 *
 * <p><b>Ejemplo</b>: {@code @RequiresPermission(code = "announcement.create")}.
 */
package com.red_escuela.backend.shared.permission;

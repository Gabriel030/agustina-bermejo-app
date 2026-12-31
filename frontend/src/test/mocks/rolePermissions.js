import { http, HttpResponse } from 'msw';
import effectivePermissions from '../../../../backend/src/test/resources/security/role-effective-permissions.json';

export function permissionCodesOf(role) {
  return effectivePermissions[role.toUpperCase()] ?? [];
}

export function permissionsOf(readRoles) {
  return http.get('http://localhost:8080/me/permissions', () => {
    const permissionCodes = [...new Set(readRoles().flatMap(permissionCodesOf))];
    return HttpResponse.json({ permissionCodes });
  });
}

export const menuPermissionCodes = [...new Set(Object.values(effectivePermissions).flat().filter((code) => code.startsWith('menu.')))];

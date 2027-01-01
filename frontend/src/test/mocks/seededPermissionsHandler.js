import { http, HttpResponse } from 'msw';
import effective from '../../../../backend/src/test/resources/security/role-effective-permissions.json';

export function seededPermissionsHandler(role) {
  return http.get('http://localhost:8080/me/permissions', () => HttpResponse.json({ permissionCodes: effective[role] }));
}

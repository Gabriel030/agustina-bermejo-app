import { describe, expect, it } from 'vitest';
import { ROLE_CONFIG } from '@/routes/roleConfig';
import { roleRoutesFor } from '@/routes/featureRoutes';

const BILLING_SCREEN = 'facturacion';

describe('billing screen access by role', () => {
  it.each(['administrativo', 'director'])('%s has the route and the menu entry', (role) => {
    expect(roleRoutesFor(role).map((route) => route.path)).toContain(BILLING_SCREEN);
    expect(ROLE_CONFIG[role].pages).toContain(BILLING_SCREEN);
  });

  it.each(['alumno', 'docente', 'preceptor'])('%s has neither the route nor the menu entry', (role) => {
    expect(roleRoutesFor(role).map((route) => route.path)).not.toContain(BILLING_SCREEN);
    expect(ROLE_CONFIG[role].pages).not.toContain(BILLING_SCREEN);
  });

  it('keeps the administrative menu order untouched', () => {
    expect(ROLE_CONFIG.administrativo.pages).toEqual([
      'inicio', 'calendario', 'alumnos', 'personal', 'solicitudes-de-ingreso', 'inscripciones/listas-de-espera', 'inscripciones/bajas-de-curso', 'crm/resumen', 'crm/tablero', 'crm/interesados', 'crm/mis-tareas', 'crm/contactos', 'crm/ofertas', 'crm/campanias', 'crm/presupuesto', 'crm/cobranza', 'mesas-de-examen', 'cierres-de-comision', 'facturacion', 'simulador-de-cuota', 'descuentos', 'precios', 'recordatorios-de-pago', 'medios-de-pago', 'corridas-de-facturacion', 'emision-mensual', 'aprobaciones', 'egresos-por-verificar', 'egresos', 'plantilla-de-certificados', 'firmantes', 'financiero', 'constancias', 'constancias-por-excepcion', 'reportes', 'solicitudes-de-asistencia', 'asistencia/en-riesgo', 'analitica/retencion-por-cohorte', 'gestion-academica', 'preceptores', 'aulas', 'periodos', 'feriados', 'comunicaciones', 'invitaciones', 'gestion-de-novedades',
    ]);
  });
});

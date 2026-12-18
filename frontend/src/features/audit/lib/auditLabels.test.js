import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { describe, expect, it } from 'vitest';
import { AUDIT_ACTION_CODES, AUDIT_ROLE_CODES, auditActionLabel, auditActionTone, auditReasonLabel, auditRoleLabel } from './auditLabels';

const AUDIT_ACTION_JAVA_FILE = join(import.meta.dirname, '..', '..', '..', '..', '..', 'backend', 'src', 'main', 'java', 'com', 'red_escuela', 'backend', 'shared', 'audit', 'AuditAction.java');

function backendAuditActions() {
  const source = readFileSync(AUDIT_ACTION_JAVA_FILE, 'utf8');
  const body = source.slice(source.indexOf('enum AuditAction {') + 'enum AuditAction {'.length, source.indexOf('}', source.indexOf('enum AuditAction {')));
  return body
    .split(',')
    .map((constant) => constant.trim())
    .filter((constant) => /^[A-Z][A-Z0-9_]*$/.test(constant));
}

describe('auditLabels', () => {
  it('unknown action shows raw code', () => {
    expect(auditActionLabel('LEGACY_SYNC_FIXED')).toBe('LEGACY_SYNC_FIXED');
    expect(auditActionTone('LEGACY_SYNC_FIXED')).toBe('neutral');
  });

  it('every role has a spanish label and unknown roles show the raw code', () => {
    expect(auditRoleLabel('PLATFORM_ADMIN')).toBe('Plataforma');
    expect(AUDIT_ROLE_CODES.every((code) => auditRoleLabel(code) !== code)).toBe(true);
    expect(auditRoleLabel('LEGACY_ROLE')).toBe('LEGACY_ROLE');
    expect(auditRoleLabel(null)).toBe('—');
  });

  it('known action shows spanish label', () => {
    expect(auditActionLabel('STAFF_WITHDRAWN')).toBe('Baja de personal');
  });

  it('every backend AuditAction has a spanish label', () => {
    const actions = backendAuditActions();
    expect(actions.length).toBeGreaterThan(0);
    const unlabeled = actions.filter((code) => !AUDIT_ACTION_CODES.includes(code) || auditActionLabel(code) === code);
    expect(unlabeled).toEqual([]);
  });

  it('consent reason codes become readable text', () => {
    expect(auditReasonLabel('EMAIL/INSTITUTIONAL via PROFILE')).toBe('Correo · avisos institucionales · desde el perfil');
    expect(auditReasonLabel('WHATSAPP_API/PROMOTIONAL via IMPORT')).toBe('WhatsApp · novedades y promociones · por importación');
  });

  it('free text and unknown codes are left as they come', () => {
    expect(auditReasonLabel('Baja voluntaria')).toBe('Baja voluntaria');
    expect(auditReasonLabel('FAX/INSTITUTIONAL via PROFILE')).toBe('FAX/INSTITUTIONAL via PROFILE');
    expect(auditReasonLabel(null)).toBeNull();
  });
});

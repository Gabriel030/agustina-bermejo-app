import { MAX_CHANGES_PER_CALL, chunkChanges, countExtensionsMadeRedundant } from './permissionGrid';
import { readFileSync, readdirSync } from 'node:fs';
import { resolve } from 'node:path';
import { describe, expect, it } from 'vitest';
import { moduleLabel } from '@/features/permissions/lib/permissionGrid';

describe('moduleLabel', () => {
  it('translates every catalog module to Spanish', () => {
    expect(moduleLabel('dataimport')).toBe('Importación de datos');
    expect(moduleLabel('audit')).toBe('Auditoría');
    expect(moduleLabel('certificate')).toBe('Certificados de egreso');
    expect(moduleLabel('billing')).toBe('Facturación y cobranza');
    expect(moduleLabel('academicstructure')).toBe('Estructura académica');
    expect(moduleLabel('enrollment')).toBe('Inscripciones');
    expect(moduleLabel('graduation')).toBe('Egreso');
    expect(moduleLabel('notification')).toBe('Notificaciones');
    expect(moduleLabel('platform')).toBe('Configuración del instituto');
    expect(moduleLabel('evaluation')).toBe('Evaluación');
  });

  it('has a Spanish label for every module seeded by the backend migrations', () => {
    const directory = resolve(import.meta.dirname, '../../../../../backend/src/main/resources/db/migration');
    const seededModules = new Set(
      readdirSync(directory)
        .filter((name) => name.endsWith('.sql'))
        .flatMap((name) => [...readFileSync(resolve(directory, name), 'utf8').matchAll(/\('[a-z_]+(?:\.[a-z_-]+)+',\s*'([a-z_]+)'/g)].map((match) => match[1])),
    );
    expect(seededModules.size).toBeGreaterThanOrEqual(19);
    const withoutLabel = [...seededModules].filter((module) => moduleLabel(module) === module.charAt(0).toUpperCase() + module.slice(1).replace(/[._-]+/g, ' '));
    expect(withoutLabel).toEqual([]);
  });

  it('translates the modules that used to show an English name', () => {
    expect(moduleLabel('analytics')).toBe('Analítica');
    expect(moduleLabel('document')).toBe('Documentos');
    expect(moduleLabel('news')).toBe('Novedades');
    expect(moduleLabel('informative_session')).toBe('Reuniones informativas');
    expect(moduleLabel('crm')).toBe('Comercial');
    expect(moduleLabel('reports')).toBe('Reportes');
  });

  it('does not keep a label for the retired academic module', () => {
    expect(moduleLabel('academic')).toBe('Academic');
  });

  it('capitalizes an unknown module as a fallback', () => {
    expect(moduleLabel('some_module')).toBe('Some module');
  });
});

describe('chunkChanges', () => {
  it('splits more than 200 changes into ordered chunks', () => {
    const changes = Array.from({ length: 201 }, (_, index) => index);

    const chunks = chunkChanges(changes);

    expect(chunks.map((chunk) => chunk.length)).toEqual([MAX_CHANGES_PER_CALL, 1]);
    expect(chunks.flat()).toEqual(changes);
  });
});

describe('countExtensionsMadeRedundant', () => {
  it('addsOnlyThePeopleOfTheChangedCells', () => {
    const grid = {
      roles: [
        { role: 'PRECEPTOR', extensionCounts: [{ permissionCode: 'a.read', personCount: 2 }, { permissionCode: 'a.write', personCount: 5 }] },
        { role: 'DOCENTE', extensionCounts: [{ permissionCode: 'a.read', personCount: 7 }] },
      ],
    };

    expect(countExtensionsMadeRedundant(grid, [{ role: 'PRECEPTOR', permissionCode: 'a.read', granted: true }])).toBe(2);
  });
});

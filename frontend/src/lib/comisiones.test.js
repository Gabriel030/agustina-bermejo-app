import { describe, expect, it } from 'vitest';
import { formatearFecha } from '@/lib/comisiones';

globalThis.process.env.TZ ='America/Argentina/Buenos_Aires';

describe('formatearFecha', () => {
  it('muestra el mismo día de una fecha sin hora aunque la zona esté al oeste de UTC', () => {
    expect(formatearFecha('2026-04-24')).toBe(new Date(2026, 3, 24).toLocaleDateString('es-AR', { day: 'numeric', month: 'short', year: 'numeric' }));
    expect(formatearFecha('2026-04-24')).toContain('24');
  });

  it('sigue formateando fechas con hora en la zona local', () => {
    expect(formatearFecha('2026-12-16T18:00:00')).toContain('16');
  });
});

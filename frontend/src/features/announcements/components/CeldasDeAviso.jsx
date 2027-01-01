import { ProgressBar } from '@/components/ProgressBar';

export function CeldaFecha({ principal, secundario }) {
  return (
    <span className="whitespace-nowrap text-size-12 text-ink-faint">
      {principal ?? '—'}
      {secundario && <small className="block text-size-12 text-ink-faint">{secundario}</small>}
    </span>
  );
}

export function CeldaLectura({ aviso }) {
  if (aviso.status === 'SCHEDULED' || aviso.status === 'DRAFT') return <span className="text-ink-faint">Sin enviar</span>;
  if (!aviso.readTracked) {
    return (
      <span className="text-ink-faint" title="Es anterior al registro de lectura">
        Sin registro
      </span>
    );
  }
  const porcentaje = aviso.recipientCount > 0 ? (aviso.readCount / aviso.recipientCount) * 100 : 0;
  return (
    <div className="flex min-w-[110px] flex-col gap-1">
      <ProgressBar
        value={porcentaje}
        label={`Lectura de “${aviso.title}”`}
        showValue={false}
        tone={porcentaje < 50 ? 'warning' : 'accent'}
        className="[&>div:first-child]:sr-only"
      />
      <span className="tabular-nums text-ink-soft">
        {aviso.readCount} de {aviso.recipientCount}
      </span>
    </div>
  );
}

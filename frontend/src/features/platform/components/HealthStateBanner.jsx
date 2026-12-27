import { CircleCheck, TriangleAlert, WifiOff } from 'lucide-react';
import { Notice } from '@/components/Notice';
import { formatAge } from '@/features/platform/lib/lastReportView';

function SilenceNotice({ state, ageSeconds }) {
  const tone = state === 'OFFLINE' ? 'danger' : 'warning';
  return (
    <Notice tone={tone} icon={WifiOff} role="alert">
      Sin reporte hace {formatAge(ageSeconds)}; los datos son del último reporte
      <details className="mt-2">
        <summary className="flex min-h-11 cursor-pointer items-center font-semibold">Cómo diagnosticarlo</summary>
        <ul className="list-disc pl-5">
          <li>Ya salió el aviso por Telegram.</li>
          <li>Desde acá no se sabe si cayó la aplicación o el equipo: revisá el latido externo.</li>
          <li>Para entrar al servidor: Tailscale y SSH; guía «Qué hacer ante una caída».</li>
        </ul>
      </details>
    </Notice>
  );
}

function ReasonsNotice({ state, reasons }) {
  const tone = state === 'CRITICAL' ? 'danger' : 'warning';
  return (
    <Notice tone={tone} icon={TriangleAlert} title="Qué requiere atención" role="status">
      <ul className="mt-1 list-disc pl-5">
        {reasons.map((reason) => (
          <li key={reason}>{reason}</li>
        ))}
      </ul>
    </Notice>
  );
}

export function HealthStateBanner({ state, reasons, ageSeconds }) {
  if (state === 'OFFLINE' || state === 'STALE') return <SilenceNotice state={state} ageSeconds={ageSeconds} />;
  if (state === 'OK') {
    return (
      <Notice tone="success" icon={CircleCheck} role="status">
        Todo en orden. Ninguna señal pasó su umbral.
      </Notice>
    );
  }
  if (reasons.length === 0) return null;
  return <ReasonsNotice state={state} reasons={reasons} />;
}

import { SectionCode } from '@/components/SectionCode';
import { Link } from 'react-router-dom';
import { sectionConfigSectionId } from '../lib/sectionConfigKey';
import { ChevronRight } from 'lucide-react';
import { PageContainer } from '@/components/PageContainer';
import { StatusPill } from '@/components/StatusPill';
import { BandejaTramites } from '@/components/BandejaTramites';
import {
  useConfigsPendientes,
  useHistorialAprobaciones,
} from '@/features/evaluation/hooks/useEvaluationConfig';
import { ESTADO_CONFIG_LABEL, formatearFecha } from '@/lib/comisiones';
import { ageLabel } from '@/lib/aprobaciones';

function Fila({ c, esHistorial }) {
  const pill = ESTADO_CONFIG_LABEL[c.status] ?? { label: c.status, tone: 'neutral' };
  return (
    <Link
      to={`/director/revisar-configuracion/${sectionConfigSectionId(c)}`}
      className="flex items-center justify-between gap-4 rounded-control px-4 py-3 transition-colors hover:bg-row-hover"
    >
      <div>
        <div className="font-heading text-size-14 font-semibold text-ink">{c.subjectName} · {c.sectionName}<SectionCode code={c.code} className="ml-2 text-size-12" /></div>
        {esHistorial ? (
          <>
            <div className="mt-0.5 text-size-12 text-ink-faint">
              {c.reviewedByName ? `Decidido por ${c.reviewedByName}` : 'Sin registro de quién decidió'} · {formatearFecha(c.reviewedAt) ?? '—'}
            </div>
            {c.status === 'REJECTED' && c.rejectionReason && (
              <div className="mt-0.5 text-size-12 font-semibold text-danger">Motivo: &ldquo;{c.rejectionReason}&rdquo;</div>
            )}
          </>
        ) : (
          <div className="mt-0.5 text-size-12 text-ink-faint">
            {c.instructors?.find((i) => i.role === 'LEAD')?.name ?? 'Sin titular'} (Titular) · enviada {formatearFecha(c.submittedAt) ?? '—'} · {ageLabel(c.submittedAt)}
          </div>
        )}
      </div>
      <div className="flex items-center gap-3">
        {c.submittedAfterDeadline && <StatusPill tone="warning">Fuera de plazo</StatusPill>}
        <StatusPill tone={pill.tone}>{pill.label}</StatusPill>
        <ChevronRight className="h-4 w-4 text-ink-faint" />
      </div>
    </Link>
  );
}

export function DirectorAprobacionesConfigEvaluacion() {
  return (
    <PageContainer>
      <BandejaTramites
        titulo="Configuración de evaluación"
        useListaPendientes={useConfigsPendientes}
        useListaHistorial={useHistorialAprobaciones}
        renderFila={(c, { esHistorial }) => <Fila key={c.id} c={c} esHistorial={esHistorial} />}
        extraerTextoBusqueda={(c) => `${c.subjectName} ${c.sectionName} ${c.code ?? ''}`}
        extraerFecha={(c, tab) => {
          const valor = tab === 'historial' ? c.reviewedAt : c.submittedAt;
          return valor ? new Date(valor) : null;
        }}
        tituloVacioPendientes="Nada pendiente"
        tituloVacioHistorial="Todavía no decidiste nada"
      />
    </PageContainer>
  );
}

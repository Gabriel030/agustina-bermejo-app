import { StatusPill } from '@/components/StatusPill';
import { BandejaTramites } from '@/components/BandejaTramites';
import { useEgresosEnBandejaDelDirector, useHistorialEgresos } from '@/features/graduation/hooks/useGraduation';
import { ESTADO_TRAMITE_LABEL } from '@/lib/aprobaciones';

function getRowPath(graduation) {
  return `/director/aprobaciones/egresos/${graduation.id}`;
}

function getRowTitle(graduation) {
  return `${graduation.studentName} · ${graduation.programName}`;
}

function getRowDetail(graduation) {
  if (graduation.status === 'REJECTED' && graduation.rejectionReason) {
    return <span className="font-semibold text-danger">Motivo: “{graduation.rejectionReason}”</span>;
  }
  return null;
}

function renderStatus(graduation) {
  if (graduation.status === 'REQUESTED') {
    return <StatusPill tone="neutral">Esperando verificación de deuda</StatusPill>;
  }
  const pill = ESTADO_TRAMITE_LABEL[graduation.status] ?? { label: graduation.status, tone: 'neutral' };
  return <StatusPill tone={pill.tone}>{pill.label}</StatusPill>;
}

function getSearchText(graduation) {
  return `${graduation.studentName} ${graduation.programName}`;
}

function getDate(graduation, tab) {
  const value = tab === 'historial' ? graduation.decidedAt : graduation.requestedAt;
  return value ? new Date(value) : null;
}

export function DirectorAprobacionesEgresos({ embedded = false }) {
  return (
    <BandejaTramites
      embedded={embedded}
      title="Egresos"
      description="Solicitudes de egreso. Las que esperan verificación de deuda todavía no se pueden aprobar."
      usePendingList={useEgresosEnBandejaDelDirector}
      useHistoryList={useHistorialEgresos}
      getRowPath={getRowPath}
      getRowTitle={getRowTitle}
      getRowDetail={getRowDetail}
      renderStatus={renderStatus}
      getSearchText={getSearchText}
      getDate={getDate}
      emptyPendingTitle="Ningún egreso esperando tu decisión"
      emptyHistoryTitle="Todavía no decidiste ningún egreso"
    />
  );
}

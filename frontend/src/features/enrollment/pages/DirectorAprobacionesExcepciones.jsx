import { StatusPill } from '@/components/StatusPill';
import { BandejaTramites } from '@/components/BandejaTramites';
import {
  useExcepcionesPendientes,
  useHistorialExcepciones,
} from '@/features/enrollment/hooks/useExceptionApprovals';
import { ESTADO_TRAMITE_LABEL, TIPO_EXCEPCION_LABEL } from '@/lib/aprobaciones';

function getRowPath(exception) {
  return `/director/aprobaciones/excepciones/${exception.id}`;
}

function getRowTitle(exception) {
  const type = TIPO_EXCEPCION_LABEL[exception.type] ?? exception.type;
  const subject = exception.subjectName ? ` · ${exception.subjectName}` : '';
  return `${type} · ${exception.studentName} · ${exception.programName}${subject}`;
}

function renderStatus(exception) {
  const pill = ESTADO_TRAMITE_LABEL[exception.status] ?? { label: exception.status, tone: 'neutral' };
  return <StatusPill tone={pill.tone}>{pill.label}</StatusPill>;
}

function getSearchText(exception) {
  return `${exception.studentName} ${exception.programName} ${exception.subjectName ?? ''}`;
}

function getDate(exception, tab) {
  const value = tab === 'historial' ? exception.decidedAt : exception.requestedAt;
  return value ? new Date(value) : null;
}

export function DirectorAprobacionesExcepciones({ embedded = false }) {
  return (
    <BandejaTramites
      embedded={embedded}
      title="Excepciones"
      description="Pedidos de excepción que esperan tu decisión."
      usePendingList={useExcepcionesPendientes}
      useHistoryList={useHistorialExcepciones}
      getRowPath={getRowPath}
      getRowTitle={getRowTitle}
      renderStatus={renderStatus}
      getSearchText={getSearchText}
      getDate={getDate}
      pendingStatus="PENDING"
      emptyPendingTitle="Ninguna excepción pendiente"
      emptyHistoryTitle="Todavía no decidiste ninguna excepción"
    />
  );
}

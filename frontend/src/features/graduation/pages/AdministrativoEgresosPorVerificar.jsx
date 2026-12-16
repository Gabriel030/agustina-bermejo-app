import { StatusPill } from '@/components/StatusPill';
import { BandejaTramites } from '@/components/BandejaTramites';
import { useEgresosPorVerificar, useHistorialVerificacionEgresos } from '@/features/graduation/hooks/useGraduation';
import { GRADUATION_VERIFICATION_TRAY, verificationStatusLabel } from '@/features/graduation/lib/graduationVerification';

function getRowPath(graduation) {
  return `${GRADUATION_VERIFICATION_TRAY}/${graduation.id}`;
}

function getRowTitle(graduation) {
  return `${graduation.studentName} · ${graduation.programName}`;
}

function getRowDetail(graduation) {
  if (graduation.status === 'REJECTED' && graduation.rejectionReason) {
    return `Motivo: “${graduation.rejectionReason}”`;
  }
  return null;
}

function renderStatus(graduation) {
  const pill = verificationStatusLabel(graduation.status);
  return <StatusPill tone={pill.tone}>{pill.label}</StatusPill>;
}

function getSearchText(graduation) {
  return `${graduation.studentName} ${graduation.programName}`;
}

function getDate(graduation, tab) {
  const value = tab === 'historial' ? (graduation.decidedAt ?? graduation.requestedAt) : graduation.requestedAt;
  return value ? new Date(value) : null;
}

export function AdministrativoEgresosPorVerificar() {
  return (
    <BandejaTramites
      title="Egresos por verificar"
      description="Solicitudes de egreso que esperan tu verificación."
      pendingLabel="Por verificar"
      showHistoryCount={false}
      resource="los egresos"
      usePendingList={useEgresosPorVerificar}
      useHistoryList={useHistorialVerificacionEgresos}
      getRowPath={getRowPath}
      getRowTitle={getRowTitle}
      getRowDetail={getRowDetail}
      renderStatus={renderStatus}
      getSearchText={getSearchText}
      getDate={getDate}
      emptyPendingTitle="Nada por verificar"
      emptyHistoryTitle="Todavía no hay egresos en el historial"
    />
  );
}

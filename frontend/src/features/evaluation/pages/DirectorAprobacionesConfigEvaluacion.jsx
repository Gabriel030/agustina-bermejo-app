import { sectionConfigSectionId } from '../lib/sectionConfigKey';
import { StatusPill } from '@/components/StatusPill';
import { BandejaTramites } from '@/components/BandejaTramites';
import { TrayRowDecision } from '@/components/director/TrayRowDecision';
import {
  useApproveEvaluationConfig,
  useConfigsPendientes,
  useHistorialAprobaciones,
  useRejectEvaluationConfig,
} from '@/features/evaluation/hooks/useEvaluationConfig';
import { useTrayDecision } from '@/hooks/useTrayDecision';
import { ESTADO_CONFIG_LABEL } from '@/lib/comisiones';

const CONFIG_DECISION_COPY = {
  approveTitle: 'Aprobar configuración',
  rejectTitle: 'Rechazar configuración',
  rejectPlaceholder: 'Ej: faltan fechas de TP2 y TP3...',
};

function getRowPath(config) {
  return `/director/revisar-configuracion/${sectionConfigSectionId(config)}`;
}

function getRowTitle(config) {
  return [config.subjectName, config.sectionName, config.sectionCode].filter(Boolean).join(' · ');
}

function getRowDetail(config, { isHistory }) {
  if (isHistory) {
    return (
      <>
        <div>{config.reviewedByName ? `Decidido por ${config.reviewedByName}` : 'Sin registro de quién decidió'}</div>
        {config.status === 'REJECTED' && config.rejectionReason && (
          <div className="font-semibold text-danger">Motivo: “{config.rejectionReason}”</div>
        )}
      </>
    );
  }
  return `${config.instructors?.find((instructor) => instructor.role === 'LEAD')?.name ?? 'Sin titular'} (Titular)`;
}

function renderStatus(config) {
  const pill = ESTADO_CONFIG_LABEL[config.status] ?? { label: config.status, tone: 'neutral' };
  return (
    <>
      {config.submittedAfterDeadline && <StatusPill tone="warning">Fuera de plazo</StatusPill>}
      <StatusPill tone={pill.tone}>{pill.label}</StatusPill>
    </>
  );
}

function getSearchText(config) {
  return `${config.subjectName} ${config.sectionName} ${config.sectionCode ?? ''}`;
}

function getDate(config, tab) {
  const value = tab === 'historial' ? config.reviewedAt : config.submittedAt;
  return value ? new Date(value) : null;
}

export function DirectorAprobacionesConfigEvaluacion({ embedded = false }) {
  const approveConfig = useApproveEvaluationConfig();
  const rejectConfig = useRejectEvaluationConfig();
  const decision = useTrayDecision({
    approve: (config) => approveConfig.mutateAsync({ config }),
    reject: (config, reason) => rejectConfig.mutateAsync({ config, reason }),
    approvedMessage: 'Configuración aprobada',
    rejectedMessage: 'Configuración rechazada',
  });
  const confirming = approveConfig.isPending || rejectConfig.isPending;

  function renderRowActions(config) {
    return (
      <TrayRowDecision
        itemName={getRowTitle(config)}
        summary={getRowTitle(config)}
        copy={CONFIG_DECISION_COPY}
        confirming={confirming}
        onApprove={() => decision.approve(config)}
        onReject={(reason) => decision.reject(config, reason)}
      />
    );
  }

  return (
    <BandejaTramites
      embedded={embedded}
      title="Configuración de evaluación"
      description="Configuraciones de evaluación que los docentes enviaron para tu aprobación."
      pendingDateLabel="Enviada"
      usePendingList={useConfigsPendientes}
      useHistoryList={useHistorialAprobaciones}
      getRowPath={getRowPath}
      getRowTitle={getRowTitle}
      getRowDetail={getRowDetail}
      renderStatus={renderStatus}
      renderRowActions={renderRowActions}
      getSearchText={getSearchText}
      getDate={getDate}
    />
  );
}

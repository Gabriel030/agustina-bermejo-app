import { sectionConfigSectionId } from '../lib/sectionConfigKey';
import { StatusPill } from '@/components/StatusPill';
import { BandejaTramites } from '@/components/BandejaTramites';
import {
  useConfigsPendientes,
  useHistorialAprobaciones,
} from '@/features/evaluation/hooks/useEvaluationConfig';
import { ESTADO_CONFIG_LABEL } from '@/lib/comisiones';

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
      getSearchText={getSearchText}
      getDate={getDate}
    />
  );
}

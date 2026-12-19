import { useMemo, useState } from 'react';
import { Card } from '@/components/Card';
import { Link } from 'react-router-dom';
import { Button } from '@/components/ui/button';
import { Skeleton } from '@/components/Skeleton';
import { LoadErrorState } from '@/components/LoadErrorState';
import { PageContainer } from '@/components/PageContainer';
import { CrmNoAccess } from '@/features/crm/components/CrmNoAccess';
import { ProspectPanel } from '@/features/crm/components/ProspectPanel';
import { useCrmPanelContext } from '@/features/crm/hooks/useCrmPanelContext';
import { useCrmProspects, useCrmSummary } from '@/features/crm/hooks/useProspectCrm';
import { SOURCE_LABEL, STAGE_LABEL, fullName } from '@/features/crm/lib/prospectCrm';
import { formatearFechaCorta } from '@/lib/avisos';
import { useReviewBasePath } from '@/features/enrollment/hooks/useReviewBasePath';

const BOARD_STAGES = ['NEW', 'CONTACTED', 'MEETING', 'DOCUMENTATION', 'APPLICATION_SUBMITTED', 'ENROLLED'];
const COLUMN_SIZE = 5;

function CountBadge({ children }) {
  return (
    <span className="flex size-6 shrink-0 items-center justify-center rounded-full bg-neutral-bg text-size-12 font-semibold tabular-nums text-ink-soft">
      {children}
    </span>
  );
}

function ProspectCard({ prospect, onOpen }) {
  const source = SOURCE_LABEL[prospect.source] ?? 'Sin origen';
  const assignee = prospect.assignedPersonName ?? 'sin responsable';
  return (
    <li>
      <Button
        type="button"
        variant="outline"
        className="h-auto w-full flex-col items-stretch gap-1 whitespace-normal bg-surface p-3 text-left hover:border-primary max-md:min-h-11"
        onClick={() => onOpen(prospect)}
      >
        <span className="font-heading text-size-14 font-semibold leading-tight text-ink">{fullName(prospect)}</span>
        <span className="text-size-12 text-ink-soft">{source} · {assignee}</span>
        <span className="text-size-12 text-ink-soft">
          {prospect.lastContactAt ? `Último contacto ${formatearFechaCorta(prospect.lastContactAt)}` : 'Sin contacto'}
        </span>
      </Button>
    </li>
  );
}

function BoardColumn({ stage, onOpen, basePath }) {
  const list = useCrmProspects({ stages: [stage], sort: 'registeredAt,desc', page: 0, size: COLUMN_SIZE });
  const total = list.data?.totalElements ?? 0;
  const items = list.data?.items ?? [];
  const headingId = `board-${stage}`;

  return (
    <Card as="section" aria-labelledby={headingId} className="flex min-w-0 flex-col gap-3 p-3">
      <header className="flex items-center justify-between gap-2">
        <h2 id={headingId} className="font-heading text-size-14 font-semibold text-ink">{STAGE_LABEL[stage]}</h2>
        <CountBadge>{list.data ? total : '—'}</CountBadge>
      </header>
      {list.isLoading && (
        <div aria-busy="true" aria-label="Cargando" className="flex flex-col gap-2">
          <Skeleton className="h-14 w-full" />
          <Skeleton className="h-14 w-full" />
        </div>
      )}
      {list.isError && !list.data && <LoadErrorState bare error={list.error} onRetry={list.refetch} resource="esta etapa" />}
      {items.length > 0 && (
        <ul className="flex flex-col gap-2">
          {items.map((prospect) => (
            <ProspectCard key={prospect.id} prospect={prospect} onOpen={onOpen} />
          ))}
        </ul>
      )}
      {total > items.length && (
        <Button asChild variant="outline" className="max-md:h-11">
          <Link to={`${basePath}/crm/interesados?f_stage=${stage}`}>Ver más ({total - items.length})</Link>
        </Button>
      )}
    </Card>
  );
}

export function Tablero() {
  const basePath = useReviewBasePath();
  const { assignees, canManage, currentPersonId } = useCrmPanelContext();
  const summary = useCrmSummary();
  const [selected, setSelected] = useState(null);
  const lost = summary.data?.byStage.find((entry) => entry.stage === 'LOST')?.total ?? 0;
  const forbidden = summary.isError && summary.error?.status === 403;
  const panelProspect = useMemo(() => (selected ? { ...selected, displayName: fullName(selected) } : null), [selected]);

  return (
    <PageContainer
      title="Tablero"
      description="Un vistazo a cada etapa. Tocá una tarjeta para abrir el detalle y cambiar la etapa; «Inscripto» se completa solo cuando se aprueba la solicitud."
      action={
        <Button asChild variant="outline" className="max-md:h-11 max-md:w-full">
          <Link to={`${basePath}/crm/interesados?f_stage=LOST`}>
            Perdidos
            <CountBadge>{lost}</CountBadge>
          </Link>
        </Button>
      }
    >
      {forbidden ? (
        <CrmNoAccess />
      ) : (
        <>
          <div className="grid items-start gap-3 md:grid-cols-3 lg:grid-cols-6">
            {BOARD_STAGES.map((stage) => (
              <BoardColumn key={stage} stage={stage} onOpen={setSelected} basePath={basePath} />
            ))}
          </div>
        </>
      )}
      <ProspectPanel
        prospect={panelProspect}
        assignees={assignees}
        canManage={canManage}
        currentPersonId={currentPersonId}
        onClose={() => setSelected(null)}
      />
    </PageContainer>
  );
}

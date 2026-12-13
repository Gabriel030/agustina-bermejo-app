import { useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { Button } from '@/components/ui/button';
import { Skeleton } from '@/components/Skeleton';
import { LoadErrorState } from '@/components/LoadErrorState';
import { PageContainer } from '@/components/PageContainer';
import { CrmNoAccess } from '@/features/crm/components/CrmNoAccess';
import { ProspectPanel } from '@/features/crm/components/ProspectPanel';
import { useCrmPanelContext } from '@/features/crm/hooks/useCrmPanelContext';
import { useCrmProspects, useCrmSummary } from '@/features/crm/hooks/useProspectCrm';
import { STAGE_LABEL, fullName, relativeDays } from '@/features/crm/lib/prospectCrm';
import { useReviewBasePath } from '@/features/enrollment/hooks/useReviewBasePath';

const BOARD_STAGES = ['NEW', 'CONTACTED', 'MEETING', 'DOCUMENTATION', 'APPLICATION_SUBMITTED', 'ENROLLED'];
const COLUMN_SIZE = 5;

function ProspectCard({ prospect, onOpen }) {
  return (
    <li>
      <Button
        type="button"
        variant="outline"
        className="h-auto w-full flex-col items-stretch gap-1 whitespace-normal bg-surface p-3 text-left hover:border-primary max-md:min-h-11"
        onClick={() => onOpen(prospect)}
      >
        <span className="font-heading text-size-14 font-semibold leading-tight text-ink">{fullName(prospect)}</span>
        <span className="flex flex-wrap items-center justify-between gap-x-2 gap-y-0.5 text-size-12 text-ink-soft">
          <span title={prospect.assignedPersonName ?? 'Sin asignar'}>{prospect.assignedPersonName ?? 'Sin asignar'}</span>
          <span className="shrink-0">{prospect.lastContactAt ? relativeDays(prospect.lastContactAt) : 'Sin contacto'}</span>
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
    <section aria-labelledby={headingId} className="flex min-w-0 flex-col gap-2 rounded-card border border-border bg-muted/50 p-3">
      <header className="flex items-center justify-between gap-2">
        <h2 id={headingId} className="font-heading text-size-14 font-semibold text-ink">{STAGE_LABEL[stage]}</h2>
        <span className="rounded-full bg-surface px-2 text-size-12 font-semibold tabular-nums text-ink-soft">{list.data ? total : '—'}</span>
      </header>
      {list.isLoading && (
        <div aria-busy="true" aria-label="Cargando" className="flex flex-col gap-2">
          <Skeleton className="h-14 w-full" />
          <Skeleton className="h-14 w-full" />
        </div>
      )}
      {list.isError && !list.data && <LoadErrorState bare error={list.error} onRetry={list.refetch} resource="esta etapa" />}
      {list.data && items.length === 0 && <p className="text-size-13 text-ink-soft">Nadie en esta etapa.</p>}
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
    </section>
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
      description="Un vistazo a cada etapa"
      action={
        <Button asChild variant="outline" className="max-md:h-11">
          <Link to={`${basePath}/crm/interesados?f_stage=LOST`}>Perdidos <span className="tabular-nums">{lost}</span></Link>
        </Button>
      }
    >
      {forbidden ? (
        <CrmNoAccess />
      ) : (
        <>
          <p className="text-size-13 text-ink-soft">
            Tocá una tarjeta para abrir el detalle y cambiar la etapa. «Inscripto» se completa solo cuando se aprueba la solicitud.
          </p>
          <div className="grid gap-3 md:grid-cols-3 lg:grid-cols-6">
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

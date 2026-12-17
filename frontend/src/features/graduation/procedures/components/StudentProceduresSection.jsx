import { useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { ArrowRight, GraduationCap, RefreshCw, Lock } from 'lucide-react';
import { Card } from '@/components/Card';
import { BackLink } from '@/components/BackLink';
import { Skeleton } from '@/components/Skeleton';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Button } from '@/components/ui/button';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { GraduationTab } from '../../components/GraduationTab';
import { useApprovedProcedures } from '../hooks/useStudentProcedures';
import { PROCEDURES, procedureOf } from '../lib/procedures';
import { ApprovedProceduresList } from './ApprovedProceduresList';
import { ChangeMySectionFlow } from './ChangeMySectionFlow';
import { ProcedureDetail } from './ProcedureDetail';
import { ProcedureRow } from './ProcedureRow';

function LinkRow({ icon: Icon, title, description, children }) {
  return (
    <li className="flex flex-wrap items-center gap-3 px-4 py-3.5">
      <span className="grid size-9 shrink-0 place-items-center rounded-card bg-accent-soft text-primary">
        <Icon aria-hidden="true" className="size-[18px]" />
      </span>
      <div className="flex min-w-[200px] flex-1 flex-col gap-0.5">
        <span className="font-semibold text-ink">{title}</span>
        <span className="text-size-14 text-ink-soft">{description}</span>
      </div>
      {children}
    </li>
  );
}

export function StudentProceduresSection({ carreraId, onSeeStudyPlan }) {
  const [section, setSection] = useState('procedures');
  const [searchParams, setSearchParams] = useSearchParams();
  const openProcedure = searchParams.get('tramite');
  const urlWith = (procedure) => {
    const next = new URLSearchParams(searchParams);
    next.set('tab', 'tramites');
    if (procedure) next.set('tramite', procedure);
    else next.delete('tramite');
    return next;
  };
  const setOpenProcedure = (procedure) => setSearchParams(urlWith(procedure));
  const backTo = { search: `?${urlWith(null)}` };
  const [changingSection, setChangingSection] = useState(false);
  const approved = useApprovedProcedures();

  if (approved.isLoading) {
    return (
      <div className="flex flex-col gap-3" aria-busy="true" aria-label="Cargando trámites">
        {PROCEDURES.map((procedure) => (
          <Skeleton key={procedure.type} className="h-[68px]" />
        ))}
      </div>
    );
  }
  if (approved.error?.status === 403) {
    return (
      <Card className="p-4">
        <EmptyState icon={Lock} title="No tenés permiso para ver los trámites" description="Esta sección es solo para alumnos." />
      </Card>
    );
  }
  if (approved.isError) {
    return <LoadErrorState error={approved.error} onRetry={approved.refetch} resource="tus trámites" />;
  }

  const items = approved.data ?? [];
  const validCount = items.filter((item) => item.status === 'VALID').length;

  if (openProcedure === 'egreso') {
    return (
      <div className="flex flex-col gap-3">
        <BackLink to={backTo} label="Trámites" />
        <GraduationTab carreraId={carreraId} onSeeStudyPlan={onSeeStudyPlan} />
      </div>
    );
  }

  if (procedureOf(openProcedure)) {
    return <ProcedureDetail procedure={procedureOf(openProcedure)} carreraId={carreraId} backTo={backTo} onBack={() => setOpenProcedure(null)} />;
  }

  return (
    <Tabs value={section} onValueChange={setSection} className="flex flex-col gap-3">
      <TabsList variant="line">
        <TabsTrigger value="procedures">Trámites</TabsTrigger>
        <TabsTrigger value="approved">Trámites aprobados{validCount > 0 ? ` (${validCount})` : ''}</TabsTrigger>
      </TabsList>
      <TabsContent value="procedures">
        <Card className="p-0">
          <ul className="flex flex-col divide-y divide-border">
            {PROCEDURES.map((procedure) => (
              <ProcedureRow
                key={procedure.type}
                procedure={procedure}
                carreraId={carreraId}
                onOpen={setOpenProcedure}
                onShowApproved={() => setSection('approved')}
              />
            ))}
            <LinkRow icon={RefreshCw} title="Cambio de comisión" description="Pasá de una comisión a otra en una materia que cursás.">
              <Button variant="outline" className="h-auto min-h-11 w-full sm:w-auto md:h-8 md:min-h-0" onClick={() => setChangingSection(true)}>
                Abrir
              </Button>
            </LinkRow>
            <LinkRow icon={GraduationCap} title="Solicitud de egreso" description="Pedí tu título cuando completes el plan de estudios.">
              <Button variant="outline" className="w-full sm:w-auto" onClick={() => setOpenProcedure('egreso')}>
                Abrir
                <ArrowRight aria-hidden="true" />
              </Button>
            </LinkRow>
          </ul>
        </Card>
        {changingSection && <ChangeMySectionFlow carreraId={carreraId} onClose={() => setChangingSection(false)} />}
      </TabsContent>
      <TabsContent value="approved">
        <ApprovedProceduresList items={items} onRegenerate={setOpenProcedure} />
      </TabsContent>
    </Tabs>
  );
}

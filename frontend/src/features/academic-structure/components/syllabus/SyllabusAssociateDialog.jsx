import { useState } from 'react';
import { describeError } from '@/api/describeError';
import { ChangesTable } from '@/components/ChangesTable';
import { EmptyState } from '@/components/EmptyState';
import { SearchInput } from '@/components/Buscador';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { Skeleton } from '@/components/Skeleton';
import { Stepper } from '@/components/Stepper';
import { Button } from '@/components/ui/button';
import { toast } from '@/components/ui/toast-store';
import { PlanVersionDialogShell } from '@/features/academic-structure/components/plan-versions/PlanVersionDialogShell';
import { useAssociateSyllabus } from '@/features/academic-structure/hooks/useSyllabus';
import { useSyllabusSourceCandidates } from '@/features/academic-structure/hooks/useSyllabusSourceCandidates';
import { syllabusFilterCandidates } from '@/features/academic-structure/lib/syllabus';

const ASSOCIATE_STEPS = [
  { key: 'change', label: 'Cambios' },
  { key: 'confirm', label: 'Confirmar' },
];

function CandidateList({ candidates, selectedId, onSelect }) {
  return (
    <ul className="flex max-h-72 flex-col gap-1 overflow-y-auto">
      {candidates.map((candidate) => (
        <li key={candidate.id}>
          <Button type="button" variant="row" size="row" aria-pressed={selectedId === candidate.id} onClick={() => onSelect(candidate.id)}>
            <span className="flex min-w-0 flex-col gap-0.5 text-left">
              <span className="font-medium text-ink">{candidate.name}</span>
              {candidate.context && <span className="text-size-12 text-ink-faint">{candidate.context}</span>}
            </span>
          </Button>
        </li>
      ))}
    </ul>
  );
}

function CandidatePicker({ sources, selectedId, onSelect }) {
  const [search, setSearch] = useState('');
  if (sources.isLoading) return <Skeleton className="h-40 w-full" />;
  if (sources.isError) return <LoadErrorState onRetry={sources.refetch} resource="los programas disponibles" bare />;
  if (sources.candidates.length === 0) {
    return (
      <EmptyState
        variant="initial"
        title="No hay programas para asociar"
        description="Solo se pueden asociar programas ya publicados de otros elementos del mismo tipo."
      />
    );
  }
  const matches = syllabusFilterCandidates(sources.candidates, search);
  return (
    <div className="flex flex-col gap-3">
      <SearchInput value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Buscar programa" ariaLabel="Buscar programa" />
      {matches.length === 0 ? (
        <EmptyState variant="filtered" title="Ningún programa coincide con la búsqueda" />
      ) : (
        <CandidateList candidates={matches} selectedId={selectedId} onSelect={onSelect} />
      )}
    </div>
  );
}

export function SyllabusAssociateDialog({ owner, onClose }) {
  const [step, setStep] = useState('change');
  const [selectedSourceId, setSelectedSourceId] = useState(null);
  const sources = useSyllabusSourceCandidates(owner);
  const associate = useAssociateSyllabus(owner);
  const selectedSource = sources.candidates.find((candidate) => candidate.id === selectedSourceId) ?? null;

  async function confirmAssociation() {
    try {
      await associate.mutateAsync(selectedSource.id);
      toast.success(`Ahora usa el programa de «${selectedSource.name}»`);
      onClose();
    } catch (error) {
      toast.error(describeError(error).message);
    }
  }

  const footer =
    step === 'change' ? (
      <>
        <Button type="button" variant="outline" onClick={onClose}>
          Cancelar
        </Button>
        <Button type="button" variant="primary" disabled={!selectedSource} onClick={() => setStep('confirm')}>
          Siguiente
        </Button>
      </>
    ) : (
      <>
        <Button type="button" variant="outline" onClick={() => setStep('change')}>
          Volver
        </Button>
        <Button type="button" variant="primary" loading={associate.isPending} onClick={confirmAssociation}>
          Asociar programa
        </Button>
      </>
    );

  return (
    <PlanVersionDialogShell
      title="Asociar a otro programa"
      description={`${owner.ownerLabel} usará el programa de otra materia. Lo edita esa materia.`}
      busy={associate.isPending}
      onClose={onClose}
      footer={footer}
    >
      <Stepper
        pasos={ASSOCIATE_STEPS}
        pasoActual={step}
        pasosVisitados={step === 'confirm' ? ['change', 'confirm'] : ['change']}
        compact
      />
      {step === 'change' ? (
        <CandidatePicker sources={sources} selectedId={selectedSourceId} onSelect={setSelectedSourceId} />
      ) : (
        <div className="flex flex-col gap-4">
          <ChangesTable
            rows={[
              { key: 'program', label: 'Programa', today: 'Sin programa propio', next: selectedSource?.name ?? '—' },
              { key: 'editing', label: 'Edición', today: 'Editable aquí', next: 'Solo lectura: lo edita la materia de origen' },
            ]}
          />
          <Notice tone="neutral">Si esa materia publica una versión nueva, la vas a ver automáticamente.</Notice>
        </div>
      )}
    </PlanVersionDialogShell>
  );
}

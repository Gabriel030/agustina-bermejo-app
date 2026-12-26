import { useState } from 'react';
import { SearchInput } from '@/components/Buscador';
import { DisabledReason } from '@/components/DisabledReason';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { useSyllabusSourceCandidates } from '@/features/academic-structure/hooks/useSyllabusSourceCandidates';
import { syllabusFilterCandidates } from '@/features/academic-structure/lib/syllabus';
import { SyllabusAssociateDialog } from './SyllabusAssociateDialog';

const PICK_REASON = 'Elegí un programa de la lista para continuar.';

function CandidateList({ candidates, selectedId, onSelect }) {
  return (
    <ul role="radiogroup" aria-label="Programas disponibles" className="flex max-h-72 flex-col gap-1 overflow-y-auto">
      {candidates.map((candidate) => (
        <li key={candidate.id}>
          <Button type="button" role="radio" aria-checked={selectedId === candidate.id} variant="row" size="row" onClick={() => onSelect(candidate.id)}>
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

function CandidatesBody({ sources, search, selectedId, onSelect }) {
  if (sources.isLoading) return <Skeleton className="h-40 w-full" />;
  if (sources.isError) return <LoadErrorState onRetry={sources.refetch} resource="los programas disponibles" bare />;
  if (sources.candidates.length === 0) {
    return (
      <EmptyState
        variant="initial"
        title="No hay programas para usar"
        description="Solo se pueden usar programas ya publicados de otros elementos del mismo tipo."
      />
    );
  }
  const matches = syllabusFilterCandidates(sources.candidates, search);
  if (matches.length === 0) return <EmptyState variant="filtered" title="No hay programas que coincidan con tu búsqueda." />;
  return <CandidateList candidates={matches} selectedId={selectedId} onSelect={onSelect} />;
}

export function SyllabusSourcePicker({ owner, onCancel }) {
  const sources = useSyllabusSourceCandidates(owner);
  const [search, setSearch] = useState('');
  const [selectedId, setSelectedId] = useState(null);
  const [isConfirming, setIsConfirming] = useState(false);
  const selected = sources.candidates.find((candidate) => candidate.id === selectedId) ?? null;

  return (
    <div className="flex flex-col gap-3">
      <SearchInput
        value={search}
        onChange={(event) => setSearch(event.target.value)}
        placeholder={owner.kind === 'course-subject' ? 'Buscar un módulo con programa' : 'Buscar una materia con programa'}
        ariaLabel={owner.kind === 'course-subject' ? 'Buscar un módulo con programa' : 'Buscar una materia con programa'}
      />
      <CandidatesBody sources={sources} search={search} selectedId={selectedId} onSelect={setSelectedId} />
      <p className="text-size-12 text-ink-faint">
        Si cambia allá, cambia acá. Solo edita el programa quien lo creó; vos lo vas a ver en solo lectura.
      </p>
      <div className="flex flex-wrap justify-end gap-2">
        <Button type="button" variant="outline" onClick={onCancel}>
          Cancelar
        </Button>
        <DisabledReason reason={selected ? '' : PICK_REASON}>
          <Button type="button" variant="primary" disabled={!selected} onClick={() => setIsConfirming(true)}>
            Usar este programa
          </Button>
        </DisabledReason>
      </div>
      {isConfirming && selected && <SyllabusAssociateDialog owner={owner} source={selected} onClose={() => setIsConfirming(false)} />}
    </div>
  );
}

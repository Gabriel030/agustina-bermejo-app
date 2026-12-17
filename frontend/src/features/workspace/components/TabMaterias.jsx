import { Button } from '@/components/ui/button';
import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { ChevronRight } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { useMisInscripciones } from '@/features/enrollment';
import { ESTADOS_EN_CURSO, FINAL_GRADE_TYPE_LABEL } from '@/lib/notas';

const SUB_TABS = [
  { id: 'en-curso', label: 'En curso' },
  { id: 'cursadas', label: 'Cursadas' },
];

const ESTADO_PILL = {
  REGULAR: { label: 'Cursada regular · falta final', tone: 'warning' },
  IN_PROGRESS: { label: 'En curso', tone: 'accent' },
  WAITLISTED: { label: 'En lista de espera', tone: 'warning' },
  WAITLIST_EXPIRED: { label: 'Lista de espera vencida', tone: 'neutral' },
  APPROVAL_PENDING: { label: 'Promocionada · falta aprobar', tone: 'warning' },
  ENROLLED: { label: 'Inscripto', tone: 'accent' },
  APPROVED: { label: 'Aprobada', tone: 'success' },
  FAILED: { label: 'Desaprobada', tone: 'danger' },
  WITHDRAWN: { label: 'De baja', tone: 'neutral' },
};

export function TabMaterias({ carreraId }) {
  const navigate = useNavigate();
  const { data: inscripciones, isLoading, isError, error, refetch } = useMisInscripciones();
  const [subTab, setSubTab] = useState('en-curso');

  const deEstaCarrera = (inscripciones ?? []).filter((i) => !carreraId || i.programEnrollmentId === carreraId);
  const enCurso = deEstaCarrera.filter((i) => ESTADOS_EN_CURSO.has(i.status));
  // Un alumno puede haber cursado la misma materia más de una vez (recursada tras un FAILED o
  // WITHDRAWN) — cada intento es una fila de inscripción real distinta (attemptNumber), nunca
  // se pisan entre sí. Agrupadas por materia y ordenadas por intento para que se lean juntas
  // en vez de mezcladas con el resto — pedido explícito del usuario: "tenemos que tener
  // registro de que el alumno ya cursó una materia 2 o 3 veces... mostrarle 3 filas".
  const cursadas = deEstaCarrera
    .filter((i) => !ESTADOS_EN_CURSO.has(i.status))
    .sort((a, b) => a.subjectName.localeCompare(b.subjectName) || (a.attemptNumber ?? 1) - (b.attemptNumber ?? 1));
  const lista = subTab === 'en-curso' ? enCurso : cursadas;

  return (
    <div className="flex flex-col gap-5">
      <KpiSegmentedGroup label="Materias">
        {SUB_TABS.map(({ id, label }) => (
          <KpiFilterChip
            key={id}
            variant="segmented"
            label={label}
            count={id === 'en-curso' ? enCurso.length : cursadas.length}
            pressed={subTab === id}
            onClick={() => setSubTab(id)}
          />
        ))}
      </KpiSegmentedGroup>

      <div>
      {isLoading ? (
        <div className="flex flex-col gap-2">
          <Skeleton className="h-16" />
          <Skeleton className="h-16" />
        </div>
      ) : isError ? (
        <LoadErrorState error={error} onRetry={refetch} resource="tus materias" bare />
      ) : lista.length === 0 ? (
        <div className="rounded-card border border-border bg-surface p-8">
          <EmptyState
            title={subTab === 'en-curso' ? 'No tenés materias en curso' : 'Todavía no cursaste ninguna materia'}
            description={
              subTab === 'en-curso'
                ? 'Inscribite a una materia para empezar a cursarla.'
                : 'Las materias que termines de cursar van a aparecer acá.'
            }
          />
        </div>
      ) : (
        <div className="flex flex-col gap-2">
          {lista.map((inscripcion) => {
            const pill = ESTADO_PILL[inscripcion.status] ?? { label: inscripcion.status, tone: 'neutral' };
            return (
              <Button
                variant="row-card"
                size="row"
                key={inscripcion.id}
                type="button"
                onClick={() => navigate(`/alumno/mis-carreras/materias/${inscripcion.id}`)}
                className="gap-3 justify-start"
                >
                <span className="text-size-13 font-semibold text-ink-faint">{inscripcion.subjectCode ?? '—'}</span>
                <span className="flex-1 text-size-13-5 font-semibold text-ink">
                  {inscripcion.subjectName}
                  {inscripcion.attemptNumber > 1 && (
                    <span className="ml-1.5 text-size-12 font-semibold text-ink-faint">· {inscripcion.attemptNumber}° intento</span>
                  )}
                  {inscripcion.status === 'WAITLISTED' && (
                    <span className="block text-size-12 font-normal text-ink-soft">
                      Tu inscripción no está confirmada: quedaste en la lista de espera
                    </span>
                  )}
                </span>
                {inscripcion.curricularYear != null && (
                  <span className="hidden text-size-12 text-ink-faint sm:inline">{inscripcion.curricularYear}° año</span>
                )}
                <span className="hidden text-size-12 text-ink-faint md:inline">{inscripcion.sectionName}</span>
                <div className="flex flex-col items-end gap-0.5">
                  <StatusPill tone={pill.tone}>{pill.label}</StatusPill>
                  {inscripcion.status === 'APPROVED' && inscripcion.finalGradeType && (
                    <span className="text-size-12 text-ink-faint">{FINAL_GRADE_TYPE_LABEL[inscripcion.finalGradeType]}</span>
                  )}
                </div>
                <ChevronRight className="h-4 w-4 shrink-0 text-ink-faint" />
              </Button>
            );
          })}
        </div>
      )}
      </div>
    </div>
  );
}

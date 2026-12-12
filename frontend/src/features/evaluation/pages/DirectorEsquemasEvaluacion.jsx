import { useState } from 'react';
import { Card } from '@/components/Card';
import { PageContainer } from '@/components/PageContainer';
import { StatusPill } from '@/components/StatusPill';
import { Skeleton } from '@/components/Skeleton';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { EvaluationFields } from '@/features/evaluation/components/EvaluationFields';
import {
  defaultEvaluation,
  evaluationFromScheme,
  evaluationSchemeName,
  evaluationSchemePayload,
  isEvaluationValid,
} from '@/features/evaluation/evaluationRegime';
import {
  useEvaluationSchemes,
  useCrearEsquema,
  useEditarEsquema,
} from '@/features/evaluation/hooks/useEvaluationConfig';

const MENSAJES_ERROR_ESQUEMA = {
  INVALID_EVALUATION_SCHEME: 'El esquema tiene notas fuera de 1 a 10 o una nota de promoción menor que la de aprobación.',
  EVALUATION_SCHEME_IN_USE: 'Ese esquema ya está asignado a alguna materia o comisión y no se puede editar: creá uno nuevo.',
};

function regimeLabel(esquema) {
  if (!esquema.hasFinal) return 'Sin final';
  return esquema.promotionMinGrade != null ? `Promocional desde ${esquema.promotionMinGrade}` : 'Final obligatorio';
}

function Campo({ label, htmlFor, children }) {
  return (
    <div className="flex flex-col gap-1.5">
      <label htmlFor={htmlFor} className="text-size-12 font-semibold text-ink-soft">{label}</label>
      {children}
    </div>
  );
}

export function DirectorEsquemasEvaluacion() {
  const { data: esquemas, isLoading, isError, error: loadError, refetch } = useEvaluationSchemes();
  const crearEsquema = useCrearEsquema();
  const editarEsquema = useEditarEsquema();
  const [name, setName] = useState('');
  const [evaluation, setEvaluation] = useState(defaultEvaluation);
  const [editando, setEditando] = useState(null);
  const [error, setError] = useState(null);
  const valido = isEvaluationValid(evaluation);
  const guardando = crearEsquema.isPending || editarEsquema.isPending;

  function empezarEdicion(esquema) {
    setError(null);
    setEditando(esquema);
    setName(esquema.name);
    setEvaluation(evaluationFromScheme(esquema));
  }

  function cancelarEdicion() {
    setError(null);
    setEditando(null);
    setName('');
    setEvaluation(defaultEvaluation());
  }

  async function guardar() {
    setError(null);
    const payload = {
      ...evaluationSchemePayload(evaluation),
      name: name.trim() || evaluationSchemeName(evaluation),
      finalWeight: editando?.finalWeight ?? null,
      aggregationMethod: editando?.aggregationMethod ?? 'SIMPLE_AVERAGE',
      notes: editando?.notes ?? null,
    };
    try {
      if (editando) {
        await editarEsquema.mutateAsync({ id: editando.id, payload });
      } else {
        await crearEsquema.mutateAsync(payload);
      }
      setEditando(null);
      setName('');
      setEvaluation(defaultEvaluation());
    } catch (e) {
      setError(MENSAJES_ERROR_ESQUEMA[e.code] ?? e.message);
    }
  }

  return (
    <PageContainer
      title="Esquemas de evaluación"
      description="Política institucional: mínimos, promoción y régimen — se usan al definir cada materia; las comisiones los heredan"
    >
      <div className="flex flex-col gap-5 lg:flex-row">
        <Card className="flex-[1.4] p-2">
          <div className="grid grid-cols-2 gap-3 border-b border-border px-4 py-2.5 text-size-12 font-bold uppercase tracking-wide text-ink-faint md:grid-cols-7">
            <div>Nombre</div>
            <div>Parciales</div>
            <div>TPs</div>
            <div>Régimen</div>
            <div>Mínimos</div>
            <div>Recuperatorios</div>
            <div>Estado</div>
          </div>
          {isLoading ? (
            <div className="flex flex-col gap-2 p-4">
              <Skeleton className="h-8" />
              <Skeleton className="h-8" />
            </div>
          ) : isError ? (
            <LoadErrorState error={loadError} onRetry={refetch} resource="los esquemas" bare />
          ) : esquemas?.length === 0 ? (
            <EmptyState title="No hay esquemas todavía" description="Creá el primero con el formulario de al lado." className="p-6" />
          ) : (
            esquemas?.map((e) => (
              <div key={e.id} className="grid grid-cols-2 items-center gap-3 border-b border-border px-4 py-3 last:border-b-0 md:grid-cols-7">
                <div className="text-size-13-5 font-semibold text-ink">{e.name}</div>
                <div className="text-size-13 font-semibold text-ink">{e.examCountExpected}</div>
                <div className="text-size-13 font-semibold text-ink">{e.tpCountExpected ?? 0}</div>
                <div className="text-size-13 font-semibold text-ink">{regimeLabel(e)}</div>
                <div className="text-size-13 font-semibold text-ink">{e.hasFinal ? `${e.minRegularGrade} / ${e.minApprovalGrade}` : e.minApprovalGrade}</div>
                <div className="text-size-13 font-semibold text-ink">{e.recoveryQuota ?? 1}</div>
                <div className="flex flex-wrap items-center gap-2">
                  <StatusPill tone={e.inUse ? 'neutral' : 'success'}>{e.inUse ? 'En uso' : 'Editable'}</StatusPill>
                  {!e.inUse && (
                    <Button variant="outline" size="sm" aria-label={`Editar ${e.name}`} onClick={() => empezarEdicion(e)} className="min-h-11 md:min-h-7">
                      Editar
                    </Button>
                  )}
                </div>
              </div>
            ))
          )}
          <div className="px-4 py-3 text-size-12 text-ink-faint">
            Un esquema &ldquo;En uso&rdquo; ya está asignado a alguna materia o comisión y no se puede editar más — creá uno nuevo si cambia la normativa.
          </div>
        </Card>

        <Card className="flex flex-1 flex-col gap-4 p-5">
          <div className="font-heading text-size-15 font-semibold text-ink">{editando ? 'Editar esquema' : 'Nuevo esquema'}</div>

          <Campo label="Nombre (opcional)" htmlFor="esquema-nombre">
            <Input id="esquema-nombre" value={name} onChange={(e) => setName(e.target.value)} placeholder={evaluationSchemeName(evaluation)} />
          </Campo>

          <EvaluationFields value={evaluation} onChange={setEvaluation} schemes={esquemas ?? []} idPrefix="esquema" />

          <p className="text-size-12 text-ink-faint">Los esquemas también se crean al definir una materia; acá los ves y los reutilizás.</p>

          {error && <div className="text-size-14 font-semibold text-danger">{error}</div>}

          <div className="flex flex-wrap gap-2">
            {editando && (
              <Button variant="outline" onClick={cancelarEdicion} className="min-h-11 md:min-h-8">
                Cancelar
              </Button>
            )}
            <Button
              onClick={guardar}
              loading={guardando}
              disabled={guardando || !valido}
              className="min-h-11 md:min-h-8"
            >
              {editando ? 'Guardar cambios' : 'Crear esquema'}
            </Button>
          </div>
        </Card>
      </div>
    </PageContainer>
  );
}

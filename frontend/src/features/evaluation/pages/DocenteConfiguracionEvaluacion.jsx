import { useState } from 'react';
import { useParams } from 'react-router-dom';
import { Check } from 'lucide-react';
import { Card } from '@/components/Card';
import { Skeleton } from '@/components/Skeleton';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Notice } from '@/components/Notice';
import { cn } from '@/lib/utils';
import { CalendarioConfiguracion } from '@/features/evaluation/components/CalendarioConfiguracion';
import {
  useConfiguracionComision,
  useGuardarBorradorComision,
  useEnviarComisionAAprobacion,
  useHolidays,
} from '@/features/evaluation/hooks/useEvaluationConfig';
import { formatearDiaMes, formatearFecha } from '@/lib/comisiones';

function campoFecha(valor) {
  return valor ?? '';
}

const COLUMNAS_PARCIALES = { 1: 'sm:grid-cols-1', 2: 'sm:grid-cols-2', 3: 'sm:grid-cols-3', 4: 'sm:grid-cols-4' };

const MENSAJES_ERROR_CONFIGURACION = {
  EVALUATION_DATE_OUTSIDE_TERM: 'Una de las fechas cae fuera del cuatrimestre. Revisá las fechas marcadas.',
  EVALUATION_DATE_ON_HOLIDAY: 'Una de las fechas cae en un feriado. Revisá las fechas marcadas.',
  EVALUATION_DATE_ON_SUNDAY: 'Una de las fechas cae en domingo. Revisá las fechas marcadas.',
  FINAL_CALL_NOT_AFTER_LAST_EXAM: 'Los llamados a final tienen que ser posteriores al último parcial. Revisá las fechas marcadas.',
  INVALID_SECTION_EVALUATION_CONFIG_TRANSITION: 'La configuración ya no se puede modificar en su estado actual. Recargá la página.',
};

function soloDia(fechaIso) {
  return fechaIso ? fechaIso.slice(0, 10) : null;
}

function esDomingo(valor) {
  return new Date(`${valor}T00:00:00`).getDay() === 0;
}

function ultimoParcial(form) {
  return [form.exam1Date, form.exam2Date, form.exam3Date, form.exam4Date].filter(Boolean).sort().at(-1);
}

function problemaDeFecha(campo, form, config, feriados) {
  const valor = form[campo];
  if (!valor) return null;
  const inicio = soloDia(config.termStartDate);
  const fin = soloDia(config.termEndDate);
  if ((inicio && valor < inicio) || (fin && valor > fin)) return 'Fuera del cuatrimestre';
  if (feriados?.some((f) => f.date === valor)) return 'Cae en un feriado';
  if (esDomingo(valor)) return 'Es domingo. Elegí otro día.';
  const parcial = campo.startsWith('finalCall') ? ultimoParcial(form) : null;
  if (parcial && valor <= parcial) {
    return `El final tiene que ser posterior al último parcial (${formatearDiaMes(parcial)}).`;
  }
  return null;
}

function CampoFecha({ label, value, onChange, disabled, error, min, max }) {
  const completo = !!value && !error;
  return (
    <div className="flex flex-col gap-1.5">
      <label className="text-size-12 font-semibold text-ink-soft">{label}</label>
      <div className="relative">
        <Input
          type="date"
          aria-label={label}
          value={campoFecha(value)}
          min={min ?? undefined}
          max={max ?? undefined}
          onChange={(e) => onChange(e.target.value || null)}
          disabled={disabled}
          aria-invalid={!!error}
          className={cn(
            'pr-8',
            error && 'bg-danger-bg/30',
            !error && completo && !disabled && 'border-success bg-success-bg/30',
          )}
        />
        {completo && !disabled && <Check className="pointer-events-none absolute right-2.5 top-1/2 h-4 w-4 -translate-y-1/2 text-success" />}
      </div>
      {error && <span className="text-size-12 font-semibold text-danger">{error}</span>}
    </div>
  );
}

export function DocenteConfiguracionEvaluacion() {
  const { sectionId } = useParams();
  const { data: config, isLoading, isError, error: loadError, refetch } = useConfiguracionComision(sectionId);
  const { data: feriados } = useHolidays();
  const guardarBorrador = useGuardarBorradorComision(sectionId);
  const enviarAAprobacion = useEnviarComisionAAprobacion(sectionId);

  const [form, setForm] = useState(null);
  const [error, setError] = useState(null);

  const [syncedConfig, setSyncedConfig] = useState(undefined);
  if (config !== syncedConfig) {
    setSyncedConfig(config);
    if (config) {
      setForm({
        tpCount: config.tpCount,
        tp1DueDate: config.tp1DueDate,
        tp2DueDate: config.tp2DueDate,
        tp3DueDate: config.tp3DueDate,
        exam1Date: config.exam1Date,
        exam2Date: config.exam2Date,
        exam3Date: config.exam3Date,
        exam4Date: config.exam4Date,
        finalCall1Date: config.finalCall1Date,
        finalCall2Date: config.finalCall2Date,
      });
    }
  }

  if (isError) {
    return <LoadErrorState error={loadError} onRetry={refetch} resource="la configuración de evaluación" />;
  }

  if (isLoading || !form) {
    return (
      <>
        <Skeleton className="h-40" />
        <Skeleton className="h-80" />
      </>
    );
  }

  const cantidadParciales = config.examCountExpected ?? 2;
  const camposParcial = Array.from({ length: cantidadParciales }, (_, i) => i + 1);
  const soloLectura = !config.canEdit;
  const tieneFinal = config.hasFinal !== false;
  const minimo = soloDia(config.termStartDate);
  const maximo = soloDia(config.termEndDate);
  const errorDe = (campo) => (soloLectura ? null : problemaDeFecha(campo, form, config, feriados));
  const camposConFecha = [
    ...[1, 2, 3].slice(0, form.tpCount ?? 0).map((n) => `tp${n}DueDate`),
    ...camposParcial.map((n) => `exam${n}Date`),
    ...(tieneFinal ? ['finalCall1Date', 'finalCall2Date'] : []),
  ];
  const hayFechasInvalidas = camposConFecha.some((campo) => errorDe(campo));

  const camposTpFaltantes = [1, 2, 3].slice(0, form.tpCount ?? 0).filter((n) => !form[`tp${n}DueDate`]).length;
  const camposParcialFaltantes = camposParcial.filter((n) => !form[`exam${n}Date`]).length;
  const camposFinalFaltantes = tieneFinal ? [form.finalCall1Date, form.finalCall2Date].filter((v) => !v).length : 0;
  const faltantes = (form.tpCount ? camposTpFaltantes : 1) + camposParcialFaltantes + camposFinalFaltantes;
  const formularioCompleto = faltantes === 0;

  function mensajeDeError(e) {
    return MENSAJES_ERROR_CONFIGURACION[e.code] ?? e.message;
  }

  async function guardar() {
    setError(null);
    try {
      await guardarBorrador.mutateAsync(form);
    } catch (e) {
      setError(mensajeDeError(e));
    }
  }

  async function enviar() {
    setError(null);
    try {
      await guardarBorrador.mutateAsync(form);
      await enviarAAprobacion.mutateAsync();
    } catch (e) {
      setError(mensajeDeError(e));
    }
  }

  return (
    <>
      {config.rejectionReason && (
        <div className="text-size-14 font-semibold text-danger">Rechazada: &ldquo;{config.rejectionReason}&rdquo;</div>
      )}

      <Card className="flex flex-wrap items-center gap-7 p-4">
        <div>
          <div className="text-size-12 font-semibold uppercase text-ink-faint">Apertura del cuatrimestre</div>
          <div className="text-size-14 font-bold text-ink">{formatearFecha(config.termStartDate) ?? '—'}</div>
        </div>
        <div>
          <div className="text-size-12 font-semibold uppercase text-ink-faint">Cierre del cuatrimestre</div>
          <div className="text-size-14 font-bold text-ink">{formatearFecha(config.termEndDate) ?? '—'}</div>
        </div>
        <div>
          <div className="text-size-12 font-semibold uppercase text-warning">Apertura de inscripción</div>
          <div className="text-size-14 font-bold text-ink">{formatearFecha(config.termEnrollmentStart) ?? '—'}</div>
        </div>
      </Card>

      <Card className="p-5">
        <div className="mb-4 flex items-center gap-2 font-heading text-size-15 font-semibold text-ink">
          Esquema institucional vigente
          <span className="text-size-12 font-normal text-ink-faint">· {config.evaluationSchemeName ?? 'Sin asignar'}</span>
        </div>
        <div className="grid grid-cols-2 gap-4 sm:grid-cols-4">
          <div>
            <div className="text-size-12 font-semibold uppercase text-ink-faint">Mínimo para la cursada regular</div>
            <div className="font-heading text-size-20 font-bold text-ink">{config.minRegularGrade ?? '—'}</div>
          </div>
          <div>
            <div className="text-size-12 font-semibold uppercase text-ink-faint">Nota para aprobar el final</div>
            <div className="font-heading text-size-20 font-bold text-ink">{config.minApprovalGrade ?? '—'}</div>
          </div>
          <div>
            <div className="text-size-12 font-semibold uppercase text-ink-faint">¿Es promocional?</div>
            {config.promotionMinGrade ? (
              <div className="font-heading text-size-20 font-bold text-success">
                Sí <span className="text-size-14 font-semibold text-ink-faint">· corte {config.promotionMinGrade}</span>
              </div>
            ) : (
              <div className="font-heading text-size-20 font-bold text-ink-faint">No</div>
            )}
          </div>
          <div>
            <div className="text-size-12 font-semibold uppercase text-ink-faint">Parciales esperados</div>
            <div className="font-heading text-size-20 font-bold text-ink">{cantidadParciales}</div>
          </div>
        </div>
        <div className="mt-3.5 text-size-12 text-ink-faint">Estos valores los define Dirección y no se pueden editar desde acá.</div>
        <Notice tone="neutral" className="mt-2 text-size-12">
          <span className="font-semibold text-ink">Cómo se calcula la nota final:</span> por promoción, se promedian las notas
          de los parciales; por final regular, la nota del examen final es la nota de la materia.
        </Notice>
      </Card>

      <Card className="flex flex-col gap-5 p-5">
        <div className="font-heading text-size-15 font-semibold text-ink">Configuración de esta comisión</div>

        <div className="flex flex-col gap-3">
          <label className="text-size-12 font-semibold text-ink-soft">Trabajos prácticos</label>

          <div className="flex flex-col gap-1.5">
            <span className="text-size-12 font-semibold text-ink-faint">Cantidad</span>
            <div className="flex gap-2">
              {[1, 2, 3].map((n) => (
                <Button
                  key={n}
                  type="button"
                  variant="ghost"
                  disabled={soloLectura}
                  onClick={() => setForm((f) => ({ ...f, tpCount: n }))}
                  className={`min-h-11 min-w-11 rounded-control px-4 text-size-14 font-bold ${
                    form.tpCount === n
                      ? 'bg-primary text-on-accent ring-2 ring-success ring-offset-2 hover:bg-primary hover:text-on-accent disabled:text-on-accent'
                      : 'bg-neutral-bg text-ink-faint disabled:bg-(--disabled-bg) disabled:text-(--disabled-fg)'
                  } disabled:ring-0`}
                >
                  {n}
                </Button>
              ))}
            </div>
          </div>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
            {[1, 2, 3].slice(0, form.tpCount ?? 0).map((n) => (
              <CampoFecha
                key={n}
                label={`Fecha de entrega — TP ${n}`}
                value={form[`tp${n}DueDate`]}
                onChange={(v) => setForm((f) => ({ ...f, [`tp${n}DueDate`]: v }))}
                disabled={soloLectura}
                error={errorDe(`tp${n}DueDate`)}
                min={minimo}
                max={maximo}
              />
            ))}
          </div>
        </div>

        <div className="h-px bg-border" />

        <div className="flex flex-col gap-3">
          <label className="text-size-12 font-semibold text-ink-soft">Parciales</label>
          <div className={`grid grid-cols-1 gap-4 ${COLUMNAS_PARCIALES[Math.min(cantidadParciales, 4)]}`}>
            {camposParcial.map((n) => (
              <CampoFecha
                key={n}
                label={`Fecha ${n}° parcial`}
                value={form[`exam${n}Date`]}
                onChange={(v) => setForm((f) => ({ ...f, [`exam${n}Date`]: v }))}
                disabled={soloLectura}
                error={errorDe(`exam${n}Date`)}
                min={minimo}
                max={maximo}
              />
            ))}
          </div>
        </div>

        <div className="h-px bg-border" />

        {tieneFinal && (
          <>
            <div className="flex flex-col gap-3">
              <label className="text-size-12 font-semibold text-ink-soft">Finales</label>
              <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                <CampoFecha
                  label="1er llamado a final"
                  value={form.finalCall1Date}
                  onChange={(v) => setForm((f) => ({ ...f, finalCall1Date: v }))}
                  disabled={soloLectura}
                  error={errorDe('finalCall1Date')}
                  min={minimo}
                  max={maximo}
                />
                <CampoFecha
                  label="2do llamado a final"
                  value={form.finalCall2Date}
                  onChange={(v) => setForm((f) => ({ ...f, finalCall2Date: v }))}
                  disabled={soloLectura}
                  error={errorDe('finalCall2Date')}
                  min={minimo}
                  max={maximo}
                />
              </div>
            </div>

            <div className="h-px bg-border" />
          </>
        )}

        <div>
          <div className="mb-3 text-size-12 font-semibold text-ink-soft">Vista de calendario</div>
          <CalendarioConfiguracion config={config} form={form} feriados={feriados} />
        </div>

        {error && <div className="text-size-14 font-semibold text-danger">{error}</div>}

        {config.submissionWouldBeLate && (
          <Notice tone="warning" className="text-size-12">
            El plazo venció el {formatearDiaMes(config.evaluationConfigDeadline)}. Podés enviarla igual: Dirección la va a ver
            marcada como fuera de plazo.
          </Notice>
        )}

        {!soloLectura && (
          <div className="flex flex-wrap items-center justify-end gap-3">
            {!formularioCompleto && <span className="text-size-12 font-semibold text-warning">Faltan {faltantes} datos para poder enviar</span>}
            <Button variant="outline" onClick={guardar} disabled={guardarBorrador.isPending} className="min-h-11 md:min-h-8">
              Guardar borrador
            </Button>
            <Button
              variant="primary"
              onClick={enviar}
              disabled={
                !formularioCompleto || hayFechasInvalidas || !config.canSubmit || guardarBorrador.isPending || enviarAAprobacion.isPending
              }
              className="min-h-11 md:min-h-8"
            >
              {config.status === 'REJECTED' ? 'Reenviar a aprobación' : 'Enviar a aprobación'}
            </Button>
          </div>
        )}
      </Card>
    </>
  );
}

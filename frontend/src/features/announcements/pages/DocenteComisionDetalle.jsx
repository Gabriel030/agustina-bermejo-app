import { SearchX } from 'lucide-react';
import { useState } from 'react';
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { StatusPill } from '@/components/StatusPill';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { Tabs, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { DocenteConfiguracionEvaluacion, TeacherGradeGrid } from '@/features/evaluation';
import { useComisionesDictadas } from '@/features/academic-structure';
import { useConfiguracionComision } from '@/features/evaluation';
import { TabAlumnos } from '@/features/attendance';
import { comisionCerrada, ESTADO_CONFIG_LABEL, ROL_INSTRUCTOR_LABEL } from '@/lib/comisiones';
import { TablaAvisos } from '../components/TablaAvisos';
import { useAvisos } from '../hooks/useAvisos';
import { useEliminarAviso } from '../hooks/useEliminarAviso';

export function DocenteComisionDetalle() {
  const { sectionId } = useParams();
  const navigate = useNavigate();
  const [searchParams, setSearchParams] = useSearchParams();
  const tipo = searchParams.get('type') === 'COURSE' ? 'COURSE' : 'PROGRAM';
  const esCurso = tipo === 'COURSE';
  const requestedTab = searchParams.get('tab');
  const tab = esCurso
    ? (['alumnos', 'notas'].includes(requestedTab) ? requestedTab : 'avisos')
    : (['evaluacion', 'avisos', 'alumnos', 'notas'].includes(requestedTab) ? requestedTab : 'evaluacion');
  const [gradesDirty, setGradesDirty] = useState(false);

  const { data: config, isLoading: cargandoConfig, isError: sinConfig } = useConfiguracionComision(esCurso ? undefined : sectionId);
  const { data: dictadas, isLoading: cargandoDictadas } = useComisionesDictadas();
  const avisos = useAvisos(sectionId, tipo);
  const eliminarAviso = useEliminarAviso(sectionId, tipo);

  const dictada = (dictadas ?? []).find((s) => s.type === tipo && String(s.id) === sectionId);
  const cargandoEncabezado = esCurso ? cargandoDictadas : cargandoConfig || (sinConfig && cargandoDictadas);

  if (cargandoEncabezado) {
    return (
      <PageContainer>
        <Skeleton className="h-10" />
        <Skeleton className="h-40" />
      </PageContainer>
    );
  }

  const encabezado = esCurso || sinConfig ? dictada : config;

  if (!encabezado) {
    return (
      <PageContainer>
        <Card className="p-4">
          <EmptyState
            icon={SearchX}
            title="No encontramos esta comisión"
            description="Puede que no exista o que no esté asignada a vos."
            action={
              <Button variant="outline" className="min-h-11" asChild>
                <Link to="/mis-comisiones">Volver a Mis comisiones</Link>
              </Button>
            }
          />
        </Card>
      </PageContainer>
    );
  }

  const nombre = [encabezado.subjectName, encabezado.sectionName, encabezado.code ?? encabezado.sectionCode].filter(Boolean).join(' · ');
  const pill = esCurso || sinConfig ? null : (ESTADO_CONFIG_LABEL[config.status] ?? { label: config.status, tone: 'neutral' });
  const cerrada = esCurso ? false : comisionCerrada(encabezado.termEndDate);

  const sufijoTipo = esCurso ? '?type=COURSE' : '';

  function irANuevoAviso() {
    navigate(`/mis-comisiones/${sectionId}/avisos/nuevo${sufijoTipo}`);
  }

  function irAEditar(aviso) {
    navigate(`/mis-comisiones/${sectionId}/avisos/${aviso.id}/editar${sufijoTipo}`);
  }

  function cambiarTab(nuevoTab) {
    if (gradesDirty && !window.confirm('Tenés notas sin guardar. Si cambiás de pestaña las perdés.')) return;
    setGradesDirty(false);
    searchParams.set('tab', nuevoTab);
    setSearchParams(searchParams, { replace: true });
  }

  return (
    <PageContainer
      title={nombre}
      description={
        (pill || config?.instructors?.length > 0) && (
          <span className="flex flex-wrap items-center gap-2">
            {pill && <StatusPill tone={pill.tone}>{pill.label}</StatusPill>}
            {config?.instructors?.length > 0 && (
              <>
                <span className="text-size-12 font-semibold text-ink-faint">Instructores:</span>
                {config.instructors.map((i) => (
                  <StatusPill key={i.name} tone="accent" className="text-size-12">
                    {i.name} <span className="font-semibold opacity-75">· {ROL_INSTRUCTOR_LABEL[i.role] ?? i.role}</span>
                  </StatusPill>
                ))}
              </>
            )}
          </span>
        )
      }
      action={
        <div className="flex flex-wrap items-center gap-3">
          <Button variant="outline" className="min-h-11" asChild>
            <Link to={`/libro-de-temas/${sectionId}${sufijoTipo}`}>Libro de temas</Link>
          </Button>
          <Button variant="outline" className="min-h-11" asChild>
            <Link to={`/mis-comisiones/${sectionId}/cierre${sufijoTipo}`}>Cierre</Link>
          </Button>
          {tab === 'avisos' && !cerrada && (
            <Button variant="primary" className="min-h-11" onClick={irANuevoAviso}>
              Nuevo aviso
            </Button>
          )}
        </div>
      }
    >
      <Tabs value={tab} onValueChange={cambiarTab}>
        <TabsList variant="line">
          {!esCurso && <TabsTrigger value="evaluacion">Evaluación</TabsTrigger>}
          <TabsTrigger value="avisos">Avisos</TabsTrigger>
          <TabsTrigger value="alumnos">Alumnos</TabsTrigger>
          <TabsTrigger value="notas">Notas</TabsTrigger>
        </TabsList>
      </Tabs>

      {tab === 'alumnos' ? (
        <TabAlumnos type={tipo} sectionId={sectionId} />
      ) : tab === 'notas' ? (
        <TeacherGradeGrid sectionId={sectionId} kind={tipo} onDirtyChange={setGradesDirty} />
      ) : tab === 'evaluacion' ? (
        sinConfig ? (
          <Card className="p-4">
            <EmptyState
              title="Esta comisión no tiene configuración de evaluación"
              description="Las comisiones de ciclos anteriores quedan como registro, sin fechas de evaluación cargadas en el sistema."
            />
          </Card>
        ) : (
          <DocenteConfiguracionEvaluacion />
        )
      ) : (
        <>
          {cerrada && (
            <div className="nota-fila flex items-start gap-2.5 py-1 pl-3 text-size-12-5 leading-relaxed text-ink-soft">
              El cuatrimestre de esta comisión ya cerró: los avisos quedan como registro y no se pueden crear, editar ni
              eliminar.
            </div>
          )}
          <TablaAvisos
            avisos={avisos.data}
            isLoading={avisos.isLoading}
            isError={avisos.isError}
            onReintentar={avisos.refetch}
            soloLectura={cerrada}
            onNuevoAviso={irANuevoAviso}
            onEditar={irAEditar}
            onEliminar={(aviso) => eliminarAviso.mutateAsync(aviso.id)}
            eliminando={eliminarAviso.isPending}
            sectionId={sectionId}
            type={tipo}
          />
        </>
      )}
    </PageContainer>
  );
}

import { useMemo } from 'react';
import { useSearchParams } from 'react-router-dom';
import { PageContainer } from '@/components/PageContainer';
import { Tabs, TabsList, TabsTrigger, TabsContent } from '@/components/ui/tabs';
import { NextYearBlock } from '../advance-enrollment-fee/NextYearBlock';
import { useMisCursos, useMisMatriculaciones } from '@/features/enrollment';
import { AdmissionInvoicePendingCard } from '../components/AdmissionInvoicePendingCard';
import { MyInstallments } from '../components/MyInstallments';
import { AnnualUpfrontCards } from '../annual-upfront/AnnualUpfrontCards';
import { MyDiscountsTab } from '../discounts/MyDiscountsTab';

export function AlumnoPagos() {
  const [searchParams, setSearchParams] = useSearchParams();
  const tab = searchParams.get('tab') === 'descuentos' ? 'descuentos' : 'cuotas';

  const { data: cursos, isLoading: cargandoCursos, isError: cursosFallaron, refetch: recargarCursos } = useMisCursos();
  const {
    data: carreras,
    isLoading: cargandoCarreras,
    isError: carrerasFallaron,
    refetch: recargarCarreras,
  } = useMisMatriculaciones();

  function recargarTodo() {
    if (cursosFallaron) recargarCursos();
    if (carrerasFallaron) recargarCarreras();
  }

  const enrollments = useMemo(
    () => [
      ...(cursos ?? []).map((c) => ({ type: 'curso', id: c.id, name: c.courseName ?? `Curso #${c.courseId}` })),
      ...(carreras ?? []).map((m) => ({ type: 'carrera', id: m.id, name: m.programName ?? `Carrera #${m.programId}` })),
    ],
    [cursos, carreras],
  );

  return (
    <PageContainer title="Cuenta corriente">
      <Tabs value={tab} onValueChange={(next) => setSearchParams(next === 'cuotas' ? {} : { tab: next }, { replace: true })} className="gap-4">
        <TabsList variant="line">
          <TabsTrigger value="cuotas">Cuenta</TabsTrigger>
          <TabsTrigger value="descuentos">Mis descuentos</TabsTrigger>
        </TabsList>
        <TabsContent value="cuotas" className="flex flex-col gap-6">
          <AdmissionInvoicePendingCard />

          <AnnualUpfrontCards enrollments={(carreras ?? []).filter((m) => ['ENROLLED', 'IN_PROGRESS'].includes(m.status))} />

          {(carreras ?? []).map((m) => (
            <NextYearBlock key={m.id} enrollmentId={m.id} productName={m.programName} />
          ))}

          <MyInstallments
            enrollments={enrollments}
            enrollmentsLoading={cargandoCursos || cargandoCarreras}
            enrollmentsError={cursosFallaron || carrerasFallaron}
            onRetryEnrollments={recargarTodo}
          />
        </TabsContent>
        <TabsContent value="descuentos">
          <MyDiscountsTab />
        </TabsContent>
      </Tabs>
    </PageContainer>
  );
}

import { Calculator, Lock } from 'lucide-react';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { Tooltip, TooltipContent, TooltipProvider, TooltipTrigger } from '@/components/ui/tooltip';
import { MonthPicker } from '@/features/billing/components/MonthPicker';
import { FormField } from '@/features/billing/discounts/FormField';
import { currentMonth } from '@/features/billing/discounts/grantForm';
import { FeeSimulationResult } from './FeeSimulationResult';
import { StudentSearchCombobox } from './StudentSearchCombobox';
import { useFeeSimulatorForm } from './useFeeSimulatorForm';

function EnrollmentField({ form }) {
  if (form.enrollmentsLoading) return <Skeleton className="h-11 w-full rounded-control md:h-9" />;
  if (form.enrollmentsError) {
    return <LoadErrorState error={form.enrollmentsError} resource="las inscripciones" onRetry={form.retryEnrollments} bare />;
  }
  if (form.enrollmentsEmpty) {
    return <EmptyState title="Este alumno no tiene inscripciones" />;
  }
  return (
    <NativeSelect id="fee-enrollment" value={form.enrollmentKey} disabled={!form.student} onChange={(event) => form.chooseEnrollment(event.target.value)} className="min-h-11 md:min-h-9">
      <NativeSelectOption value="">{form.student ? 'Elegí la inscripción' : 'Elegí primero un alumno'}</NativeSelectOption>
      {form.enrollmentOptions.map((option) => (
        <NativeSelectOption key={option.key} value={option.key}>
          {option.label}
        </NativeSelectOption>
      ))}
    </NativeSelect>
  );
}

function SimulationOutcome({ form }) {
  const { simulation } = form;
  if (simulation.isPending) {
    return (
      <Card role="status" className="flex flex-col gap-3 p-5">
        <p className="text-sm text-ink-soft">Calculando la cuota…</p>
        <Skeleton className="h-4 w-2/3 rounded-control" />
        <Skeleton className="h-4 w-1/2 rounded-control" />
      </Card>
    );
  }
  if (simulation.isError) {
    if (simulation.error?.status === 403) {
      return (
        <Card role="alert" className="p-6">
          <EmptyState
            icon={Lock}
            title="No tenés permiso para ver esta pantalla"
            description="Pedile acceso de lectura a facturación a Dirección."
          />
        </Card>
      );
    }
    return <LoadErrorState error={simulation.error} resource="la simulación" onRetry={form.simulate} />;
  }
  if (simulation.isSuccess && form.result) {
    return (
      <FeeSimulationResult
        simulation={simulation.data}
        studentName={form.result.studentName}
        stale={form.stale}
        invoicesPath={form.result.invoicesPath}
      />
    );
  }
  return (
    <Card className="p-2">
      <EmptyState
        icon={Calculator}
        title={form.student ? 'Listo para simular' : 'Elegí un alumno para simular'}
        description={form.student ? 'Tocá «Simular» para ver los descuentos.' : 'El resultado muestra el descuento que gana y cuánto paga, sin emitir ni cobrar.'}
      />
    </Card>
  );
}

function SimulateButton({ form }) {
  const blocked = !form.canSimulate && form.blockedReason;
  const button = (
    <Button type="submit" variant="primary" disabled={!form.canSimulate} loading={form.simulation.isPending} className="min-h-11 md:min-h-0">
      {blocked ? <Lock /> : <Calculator />}
      Simular
    </Button>
  );
  if (!blocked) return button;
  return (
    <TooltipProvider>
      <Tooltip>
        <TooltipTrigger asChild>
          <span tabIndex={0} className="inline-flex">
            {button}
          </span>
        </TooltipTrigger>
        <TooltipContent>{form.blockedReason}</TooltipContent>
      </Tooltip>
    </TooltipProvider>
  );
}

export function FeeSimulatorPage() {
  const form = useFeeSimulatorForm();

  function handleSubmit(event) {
    event.preventDefault();
    form.simulate();
  }

  return (
    <PageContainer title="Simulador de cuota" description="Mirá qué descuento gana y cuánto paga el alumno, sin emitir ni cobrar.">
      <Card className="w-full max-w-2xl p-4 md:p-5">
        <form onSubmit={handleSubmit} noValidate className="grid gap-4 sm:grid-cols-2">
          <FormField id="fee-student" label="Alumno" hint="Escribí al menos 2 letras y elegí una opción de la lista." className="sm:col-span-2">
            <StudentSearchCombobox
              id="fee-student"
              value={form.query}
              onValueChange={form.changeQuery}
              open={form.searchOpen}
              loading={form.searchLoading}
              students={form.students}
              onSelect={form.chooseStudent}
            />
          </FormField>
          <FormField id="fee-enrollment" label="Inscripción">
            <EnrollmentField form={form} />
          </FormField>
          <FormField id="fee-period" label="Período">
            <MonthPicker value={form.period} onChange={form.changePeriod} currentMonth={currentMonth()} />
          </FormField>
          <div className="flex justify-end sm:col-span-2">
            <SimulateButton form={form} />
          </div>
        </form>
      </Card>
      <SimulationOutcome form={form} />
    </PageContainer>
  );
}

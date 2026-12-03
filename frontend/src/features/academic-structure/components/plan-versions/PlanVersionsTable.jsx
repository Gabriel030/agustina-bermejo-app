import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { PlanVersionActions } from '@/features/academic-structure/components/plan-versions/PlanVersionActions';
import { PlanVersionStatusCell } from '@/features/academic-structure/components/plan-versions/PlanVersionStatusCell';
import { describeGraduationDeadline, describeValidity } from '@/features/academic-structure/lib/curriculumPlans';

export function PlanVersionsTable({ plans, subjectCounts, today, actions }) {
  return (
    <Table className="table-fixed">
      <colgroup>
        <col className="w-[22%]" />
        <col className="w-[16%]" />
        <col className="w-[17%]" />
        <col className="w-[11%]" />
        <col className="w-[8%]" />
        <col className="w-[26%]" />
      </colgroup>
      <TableHeader>
        <TableRow>
          <TableHead>Versión</TableHead>
          <TableHead>Estado</TableHead>
          <TableHead>Vigencia</TableHead>
          <TableHead>Límite de egreso</TableHead>
          <TableHead>Materias</TableHead>
          <TableHead>
            <span className="sr-only">Acciones</span>
          </TableHead>
        </TableRow>
      </TableHeader>
      <TableBody>
        {plans.map((plan) => {
          const count = subjectCounts.get(plan.id);
          return (
            <TableRow key={plan.id} className="align-top">
              <TableCell className="whitespace-normal">
                <span className="block font-semibold text-ink">{plan.name}</span>
                <span className="text-size-12 text-ink-faint">v{plan.versionNumber}</span>
              </TableCell>
              <TableCell className="whitespace-normal">
                <PlanVersionStatusCell plan={plan} today={today} />
              </TableCell>
              <TableCell className="whitespace-normal tabular-nums">{describeValidity(plan)}</TableCell>
              <TableCell className="whitespace-normal tabular-nums">{describeGraduationDeadline(plan)}</TableCell>
              <TableCell className="whitespace-normal tabular-nums">
                {count ?? '—'}
                {count === 0 && <span className="block text-size-12 text-ink-faint">Sin materias</span>}
              </TableCell>
              <TableCell className="whitespace-normal">
                <div className="flex flex-wrap items-start justify-end gap-2">
                  <PlanVersionActions plan={plan} subjectCount={count} {...actions} />
                </div>
              </TableCell>
            </TableRow>
          );
        })}
      </TableBody>
    </Table>
  );
}

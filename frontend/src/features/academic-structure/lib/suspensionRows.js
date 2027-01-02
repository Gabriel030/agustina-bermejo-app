import { formatAmount, formatMoney } from '@/lib/utils';

const zero = formatAmount(0, 'ARS');

export function suspensionRows(preview) {
  const rows = [
    { key: 'course', label: 'Comisión', today: 'Aprobada', next: 'Suspendida' },
    { key: 'enrolled', label: 'Inscriptos', today: preview.enrolledStudents, next: 0, difference: `−${preview.enrolledStudents}` },
    { key: 'waitlisted', label: 'Lista de espera', today: preview.waitlistedStudents, next: 0, difference: `−${preview.waitlistedStudents}` },
  ];
  if (!preview.billingEnabled) return rows;
  return [
    ...rows,
    {
      key: 'installments',
      label: `Cuotas por dictar sin pagar (${preview.installmentsToCancel})`,
      today: formatMoney(preview.amountToCancel),
      next: zero,
      difference: `−${formatMoney(preview.amountToCancel)}`,
    },
    {
      key: 'credit',
      label: `Saldo a favor (${preview.studentsWithCredit} ${preview.studentsWithCredit === 1 ? 'alumno' : 'alumnos'})`,
      today: zero,
      next: formatMoney(preview.amountToCredit),
      difference: `+${formatMoney(preview.amountToCredit)}`,
    },
  ];
}

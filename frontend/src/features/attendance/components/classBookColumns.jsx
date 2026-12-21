import { ChevronRight } from 'lucide-react';
import { ClassBookTopicCell } from '@/features/attendance/components/ClassBookTopicCell';
import { Button } from '@/components/ui/button';
import { formatClassDate, formatClassTime } from '@/features/attendance/lib/classBook';

export function buildClassBookColumns(onOpen) {
  return [
    {
      id: 'classDate',
      header: 'Fecha',
      accessorFn: (entry) => entry.classDate,
      meta: { cardTitle: true },
      cell: ({ row }) => (
        <Button
          type="button"
          variant="link"
          className="h-auto p-0 tabular-nums max-md:h-11"
          aria-label={`Abrir clase del ${formatClassDate(row.original.classDate)}`}
          onClick={() => onOpen(row.original)}
        >
          {formatClassDate(row.original.classDate)}
        </Button>
      ),
    },
    {
      id: 'schedule',
      header: 'Horario y aula',
      enableSorting: false,
      accessorFn: (entry) => `${formatClassTime(entry)} ${entry.classroom}`,
      cell: ({ row }) => (
        <span className="flex flex-col">
          <span className="tabular-nums">{formatClassTime(row.original)}</span>
          <span className="text-size-12 text-ink-faint">{row.original.classroom}</span>
        </span>
      ),
    },
    {
      id: 'instructor',
      header: 'Docente',
      accessorFn: (entry) => entry.instructorName,
      cell: ({ row }) => <span>{row.original.instructorName}</span>,
    },
    {
      id: 'topic',
      header: 'Tema y observaciones',
      enableSorting: false,
      accessorFn: (entry) => entry.topic ?? '',
      meta: { headerClassName: 'min-w-[260px]' },
      cell: ({ row }) => <ClassBookTopicCell entry={row.original} />,
    },
    {
      id: 'open',
      header: () => <span className="sr-only">Abrir</span>,
      enableSorting: false,
      cell: () => <ChevronRight aria-hidden="true" className="size-4 text-ink-faint" />,
    },
  ];
}

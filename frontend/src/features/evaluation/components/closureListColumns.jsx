import { SectionCode } from '@/components/SectionCode';
import { Link } from 'react-router-dom';
import { ChevronRight } from 'lucide-react';
import { InfoTip } from '@/components/charts/InfoTip';
import { ClosureStatusPill } from './ClosureStatusPill';
import {
  CLOSURE_NO_DATE_TITLE,
  CLOSURE_STATUS_FACT,
  closureSheetLinkLabel,
  closureSheetPath,
  firstInstructorLabel,
  relativeStatusDate,
  reportLabel,
} from '../lib/closureList';

const EMPTY = <span className="text-ink-faint">—</span>;

function countOrDash(value) {
  return value == null ? EMPTY : value;
}

export function buildClosureListColumns(role, from) {
  return [
    {
      id: 'subject',
      header: 'Materia',
      enableSorting: false,
      meta: { rowHeader: true, headerClassName: 'w-[22%]' },
      cell: ({ row }) => (
        <div className="flex min-w-0 flex-col whitespace-normal">
          <Link
            to={closureSheetPath(role, row.original)}
            state={{ from }}
            aria-label={closureSheetLinkLabel(row.original)}
            className="font-bold text-ink hover:underline"
          >
            {row.original.subjectName}
          </Link>
          <span className="text-size-12 text-ink-soft">{row.original.sectionName}</span>
          <SectionCode code={row.original.code} className="text-size-12" />
          {row.original.termLabel && <span className="text-size-12 text-ink-faint">{row.original.termLabel}</span>}
        </div>
      ),
    },
    {
      id: 'instructor',
      header: 'Docente',
      enableSorting: false,
      meta: { headerClassName: 'w-[12%]' },
      cell: ({ row }) => (
        <span className="block truncate" title={row.original.instructorNames.join(', ')}>
          {firstInstructorLabel(row.original.instructorNames)}
        </span>
      ),
    },
    {
      id: 'students',
      header: 'Alumnos',
      enableSorting: false,
      meta: { align: 'right', headerClassName: 'w-[8%]' },
      cell: ({ row }) => <span className="tabular-nums">{row.original.studentCount}</span>,
    },
    {
      id: 'promote',
      header: 'Promocionan',
      enableSorting: false,
      meta: { align: 'right', headerClassName: 'w-[10%]' },
      cell: ({ row }) => <span className="tabular-nums">{countOrDash(row.original.promoteCount)}</span>,
    },
    {
      id: 'toReview',
      header: () => (
        <span className="inline-flex items-center gap-1">
          A revisar
          <InfoTip label="Qué es A revisar">
            Alumnos con alertas (por ejemplo, correlativa sin aprobar) o con promoción condicionada. El detalle está en la planilla.
          </InfoTip>
        </span>
      ),
      enableSorting: false,
      meta: { align: 'right', headerClassName: 'w-[9%]' },
      cell: ({ row }) => {
        const value = row.original.toReviewCount;
        if (value == null) return EMPTY;
        return <span className={value > 0 ? 'font-bold tabular-nums' : 'tabular-nums text-ink-faint'}>{value}</span>;
      },
    },
    {
      id: 'status',
      header: 'Estado',
      enableSorting: false,
      meta: { headerClassName: 'w-[17%]' },
      cell: ({ row }) => <ClosureStatusPill status={row.original.status} />,
    },
    {
      id: 'lastNews',
      header: 'Última novedad',
      enableSorting: false,
      meta: { headerClassName: 'w-[11%]' },
      cell: ({ row }) => {
        const news = relativeStatusDate(row.original.statusDate);
        return (
          <div className="flex flex-col">
            {news ? (
              <time dateTime={row.original.statusDate} title={news.fullDate} className="font-semibold">
                {news.text}
              </time>
            ) : (
              <span title={CLOSURE_NO_DATE_TITLE} className="text-ink-faint">
                —
              </span>
            )}
            <span className="text-size-12 text-ink-faint">{CLOSURE_STATUS_FACT[row.original.statusFact]}</span>
          </div>
        );
      },
    },
    {
      id: 'report',
      header: 'Acta',
      enableSorting: false,
      meta: { headerClassName: 'w-[9%]' },
      cell: ({ row }) => {
        const report = reportLabel(row.original);
        if (!report) return EMPTY;
        return (
          <div className="flex flex-col whitespace-normal">
            <span>{report.number}</span>
            <span className="text-size-12 text-ink-soft">{report.location}</span>
          </div>
        );
      },
    },
    {
      id: 'open',
      header: '',
      enableSorting: false,
      meta: { align: 'right', headerClassName: 'w-[2%]' },
      cell: () => <ChevronRight aria-hidden="true" className="size-4 text-ink-faint" />,
    },
  ];
}

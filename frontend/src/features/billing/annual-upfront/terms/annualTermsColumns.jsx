import { Link } from 'react-router-dom';
import { StatusPill } from '@/components/StatusPill';
import { formatDate } from '@/lib/billing';
import { publisherLabelOf, termsPathOf } from './annualTerms';

const STATUS_LABEL = { true: 'Vigente', false: 'Anterior' };

function timeOf(value) {
  return value?.includes('T') ? value.split('T')[1].slice(0, 5) : '';
}

export function buildTermsVersionColumns() {
  return [
    {
      id: 'version',
      header: 'Versión',
      accessorFn: (version) => version.version,
      sortingFn: (a, b) => a.original.versionNumber - b.original.versionNumber,
      meta: { cardTitle: true, filterable: true, filterTitle: 'versión' },
      cell: ({ row }) => (
        <Link
          to={termsPathOf(row.original.versionNumber)}
          target="_blank"
          rel="noopener noreferrer"
          className="font-semibold text-ink underline underline-offset-2"
        >
          {row.original.version}
        </Link>
      ),
    },
    {
      id: 'publishedAt',
      header: 'Publicada',
      accessorFn: (version) => version.publishedAt,
      meta: { filterable: true, filterType: 'range', rangeKind: 'date', filterTitle: 'fecha' },
      cell: ({ row }) => (
        <span className="flex flex-col text-size-13 text-ink">
          <span>{formatDate(row.original.publishedAt)}</span>
          <span className="text-ink-faint">{timeOf(row.original.publishedAt)}</span>
        </span>
      ),
    },
    {
      id: 'publisher',
      header: 'Publicó',
      accessorFn: publisherLabelOf,
      meta: { filterable: true, filterTitle: 'autor' },
      cell: ({ row }) => <span className="text-size-13 text-ink">{publisherLabelOf(row.original)}</span>,
    },
    {
      id: 'status',
      header: 'Estado',
      accessorFn: (version) => STATUS_LABEL[version.current],
      meta: { filterable: true, filterTitle: 'estado' },
      cell: ({ row }) => (
        <StatusPill tone={row.original.current ? 'success' : 'neutral'}>{STATUS_LABEL[row.original.current]}</StatusPill>
      ),
    },
  ];
}

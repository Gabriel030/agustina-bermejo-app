import { useState } from 'react';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { EmptyState } from '@/components/EmptyState';
import { StatusPill } from '@/components/StatusPill';
import { VERIFICATION_PILLS, formatBackupMoment, formatBytes, pillFor, tierLabel } from '@/features/backups/lib/backupFormat';

const verificationLabel = (code) => pillFor(VERIFICATION_PILLS, code).label;

function buildColumns(showFileNames) {
  return [
    {
      id: 'tier',
      header: 'Nivel',
      accessorFn: (tier) => tierLabel(tier.tier),
      cell: ({ row }) => (
        <span>
          <span className="font-semibold">{tierLabel(row.original.tier)}</span>
          {row.original.label && <span className="block text-size-12 text-ink-soft">{row.original.label}</span>}
        </span>
      ),
      meta: { cardTitle: true, filterable: true, filterTitle: 'nivel' },
    },
    {
      id: 'takenAt',
      header: 'Fecha y hora',
      accessorFn: (tier) => tier.takenAt,
      cell: ({ row }) => (
        <span className="tabular-nums">
          {formatBackupMoment(row.original.takenAt)}
          {showFileNames &&
            row.original.fileNames?.map((fileName) => (
              <span key={fileName} className="mt-0.5 block font-mono text-size-12 break-all text-ink-soft">
                {fileName}
              </span>
            ))}
        </span>
      ),
    },
    {
      id: 'size',
      header: 'Tamaño (base + archivos)',
      accessorFn: (tier) => tier.dumpSizeBytes + tier.filesSizeBytes,
      cell: ({ row }) => <span className="tabular-nums">{`${formatBytes(row.original.dumpSizeBytes)} + ${formatBytes(row.original.filesSizeBytes)}`}</span>,
      meta: { align: 'right' },
    },
    {
      id: 'verification',
      header: 'Verificación',
      accessorFn: (tier) => tier.verification,
      cell: ({ row }) => {
        const pill = pillFor(VERIFICATION_PILLS, row.original.verification);
        return <StatusPill tone={pill.tone}>{pill.label}</StatusPill>;
      },
      meta: { filterable: true, filterTitle: 'verificación', filterLabel: verificationLabel },
    },
    {
      id: 'kept',
      header: 'Se conservan',
      accessorFn: (tier) => tier.kept,
      cell: ({ row }) => <span className="tabular-nums">{row.original.kept}</span>,
      meta: { align: 'right' },
    },
  ];
}

function matchesSearch(tier, query) {
  return [tierLabel(tier.tier), tier.label, verificationLabel(tier.verification)]
    .filter(Boolean)
    .some((text) => text.toLowerCase().includes(query));
}

export function BackupTiersTable({ tiers, isPlatformAdmin }) {
  const [search, setSearch] = useState('');
  const query = search.trim().toLowerCase();
  const visibleTiers = query ? tiers.filter((tier) => matchesSearch(tier, query)) : tiers;
  const hasUnverified = tiers.some((tier) => tier.verification === 'UNVERIFIED');
  const emptyState = query ? (
    <EmptyState variant="filtered" title="Ningún nivel coincide" description="Probá con otra búsqueda." />
  ) : (
    <EmptyState title="Todavía no hay backups" />
  );
  return (
    <section aria-labelledby="backup-tiers-heading" className="flex flex-col gap-3">
      <h2 id="backup-tiers-heading" className="font-heading text-size-16 font-bold text-ink">
        Último backup por nivel
      </h2>
      <TableToolbar search={search} onSearchChange={setSearch} searchLabel="Buscar en los niveles" searchPlaceholder="Buscar por nivel o estado" />
      <DataTable
        caption="Último backup por nivel"
        columns={buildColumns(isPlatformAdmin)}
        data={visibleTiers}
        getRowId={(tier) => `${tier.tier}-${tier.takenAt}`}
        minWidth={720}
        emptyState={emptyState}
      />
      {hasUnverified && (
        <p className="text-size-12-5 text-ink-soft">
          <b className="text-ink">Sin verificar:</b> la copia existe, pero todavía no se comprobó que esté completa.
        </p>
      )}
    </section>
  );
}

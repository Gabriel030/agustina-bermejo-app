import { FileCheck } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { GlassCard } from '@/components/GlassCard';
import { LoadErrorState } from '@/components/LoadErrorState';
import { StatusPill } from '@/components/StatusPill';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { useMediaQuery } from '@/hooks/useMediaQuery';
import { formatDate } from '@/lib/billing';
import { languageLabel, templateStatus, templateTitle } from './whatsAppApi';

function TemplateRow({ mapping, messageTemplates }) {
  const status = templateStatus(mapping.status);
  return (
    <TableRow>
      <TableCell>
        <div className="truncate font-semibold text-ink">{mapping.providerTemplateName}</div>
        <div className="truncate text-size-12 text-ink-faint">{templateTitle(mapping, messageTemplates)}</div>
      </TableCell>
      <TableCell>{languageLabel(mapping.languageCode)}</TableCell>
      <TableCell>
        <StatusPill tone={status.tone}>{status.label}</StatusPill>
      </TableCell>
      <TableCell className="tabular-nums">{formatDate(mapping.updatedAt)}</TableCell>
    </TableRow>
  );
}

function TemplateCard({ mapping, messageTemplates }) {
  const status = templateStatus(mapping.status);
  return (
    <li className="flex flex-col gap-1 px-4 py-3">
      <div className="flex items-center justify-between gap-2">
        <span className="min-w-0 truncate font-semibold text-ink">{mapping.providerTemplateName}</span>
        <StatusPill tone={status.tone}>{status.label}</StatusPill>
      </div>
      <span className="text-size-12 text-ink-faint">
        {templateTitle(mapping, messageTemplates)} · {languageLabel(mapping.languageCode)} · <span className="tabular-nums">{formatDate(mapping.updatedAt)}</span>
      </span>
    </li>
  );
}

export function WhatsAppTemplatesPanel({ query, messageTemplates }) {
  const compact = useMediaQuery('(max-width: 767px)');
  if (query.isError) return <GlassCard><LoadErrorState bare error={query.error} onRetry={() => query.refetch()} resource="las plantillas" /></GlassCard>;
  if (query.isPending) return <GlassCard className="h-40" aria-busy="true" aria-label="Cargando plantillas" />;
  if (query.data.length === 0) {
    return (
      <GlassCard>
        <EmptyState
          icon={<FileCheck className="mx-auto size-6 text-ink-faint" aria-hidden="true" />}
          title="Sin plantillas vinculadas"
          description="Sin una plantilla aprobada, WhatsApp no puede enviar nada. Pedile a soporte que las vincule."
        />
      </GlassCard>
    );
  }
  if (compact) {
    return (
      <GlassCard className="overflow-hidden p-0">
        <ul className="divide-y divide-border">
          {query.data.map((mapping) => (
            <TemplateCard key={mapping.id} mapping={mapping} messageTemplates={messageTemplates} />
          ))}
        </ul>
      </GlassCard>
    );
  }
  return (
    <GlassCard className="overflow-hidden p-0">
      <Table className="table-fixed">
        <colgroup>
          <col className="w-[38%]" />
          <col className="w-[22%]" />
          <col className="w-[20%]" />
          <col className="w-[20%]" />
        </colgroup>
        <TableHeader>
          <TableRow>
            <TableHead>Plantilla</TableHead>
            <TableHead>Idioma</TableHead>
            <TableHead>Estado</TableHead>
            <TableHead>Actualizada</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {query.data.map((mapping) => (
            <TemplateRow key={mapping.id} mapping={mapping} messageTemplates={messageTemplates} />
          ))}
        </TableBody>
      </Table>
    </GlassCard>
  );
}

import { useState } from 'react';
import { toast } from '@/components/ui/toast-store';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { PageContainer } from '@/components/PageContainer';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { Label } from '@/components/ui/label';
import { Textarea } from '@/components/ui/textarea';
import { TermsDocument } from './TermsDocument';
import { TERMS_MAX_LENGTH, TERMS_MIN_LENGTH, isTermsTextValid, publisherLabelOf } from './annualTerms';
import { buildTermsVersionColumns } from './annualTermsColumns';
import { usePublishTerms, useTermsVersions } from './useAnnualUpfrontTerms';

const VERSION_COLUMNS = buildTermsVersionColumns();
const PUBLISH_FALLBACK = 'No pudimos publicar la versión. Probá de nuevo.';

function TermsEditor({ initialText }) {
  const [text, setText] = useState(initialText);
  const [confirming, setConfirming] = useState(false);
  const [message, setMessage] = useState('');
  const mutation = usePublishTerms();
  const length = text.trim().length;
  const valid = isTermsTextValid(text);
  const changed = text.trim() !== initialText.trim();
  const outOfRange = length < TERMS_MIN_LENGTH || length > TERMS_MAX_LENGTH;

  function publish() {
    setMessage('');
    mutation.mutate(text.trim(), {
      onSuccess: (published) => {
        setConfirming(false);
        toast.success(`Publicaste la versión ${published.version}.`);
      },
      onError: (error) => {
        setConfirming(false);
        setMessage(error?.message ?? PUBLISH_FALLBACK);
      },
    });
  }

  return (
    <Card className="flex flex-col gap-4 p-5">
      <Tabs defaultValue="edit" className="gap-3">
        <TabsList variant="line">
          <TabsTrigger value="edit">Editar</TabsTrigger>
          <TabsTrigger value="preview">Vista previa</TabsTrigger>
        </TabsList>
        <TabsContent value="edit" className="flex flex-col gap-1.5">
          <Label htmlFor="terms-text">Texto que ve el alumno</Label>
          <Textarea
            id="terms-text"
            aria-describedby="terms-counter"
            value={text}
            maxLength={TERMS_MAX_LENGTH}
            rows={18}
            onChange={(event) => {
              setText(event.target.value);
              setMessage('');
            }}
          />
          <span id="terms-counter" className={outOfRange ? 'text-xs text-danger' : 'text-xs text-ink-faint'}>
            {length} caracteres
            {outOfRange && ` (de ${TERMS_MIN_LENGTH} a ${TERMS_MAX_LENGTH})`}
          </span>
        </TabsContent>
        <TabsContent value="preview">
          <TermsDocument text={text} />
        </TabsContent>
      </Tabs>
      {message && (
        <p role="alert" className="text-sm text-danger">
          {message}
        </p>
      )}
      <div className="flex flex-wrap items-center justify-end gap-3">
        {!changed && <span className="text-sm text-ink-faint">Cambiá el texto para publicar una nueva versión.</span>}
        <Button variant="primary" disabled={!valid || !changed} onClick={() => setConfirming(true)}>
          Publicar nueva versión
        </Button>
      </div>
      <ConfirmActionDialog
        open={confirming}
        onOpenChange={setConfirming}
        title="¿Publicar la nueva versión?"
        description="Rige desde que la publicás y no se puede deshacer. Las versiones publicadas son inmutables: para corregir algo hay que publicar otra."
        confirmLabel="Publicar"
        confirmVariant="default"
        pending={mutation.isPending}
        onConfirm={publish}
      />
    </Card>
  );
}

function VersionsTable({ versions }) {
  const [search, setSearch] = useState('');
  const term = search.trim().toLowerCase();
  const visible = term
    ? versions.filter((version) => `${version.version} ${publisherLabelOf(version)}`.toLowerCase().includes(term))
    : versions;

  return (
    <div className="flex flex-col gap-3">
      <TableToolbar
        search={search}
        onSearchChange={setSearch}
        searchLabel="Buscar versiones"
        searchPlaceholder="Buscar por versión o autor"
        activeFilters={term ? 1 : 0}
        onClearFilters={() => setSearch('')}
      />
      <DataTable
        columns={VERSION_COLUMNS}
        data={visible}
        getRowId={(version) => String(version.versionNumber)}
        initialSorting={[{ id: 'publishedAt', desc: true }]}
        minWidth={560}
        emptyState={<EmptyState title="Sin versiones para esa búsqueda" />}
      />
    </div>
  );
}

function LoadingTerms() {
  return (
    <Card className="flex flex-col gap-3 p-5" aria-busy="true" aria-label="Cargando los términos">
      {[0, 1, 2, 3].map((line) => (
        <Skeleton key={line} className="h-5 w-full" />
      ))}
    </Card>
  );
}

export function AnnualTermsAdminPage() {
  const query = useTermsVersions();
  const versions = [...(query.data ?? [])].sort((a, b) => b.versionNumber - a.versionNumber);
  const latest = versions.find((version) => version.current) ?? versions[0];

  return (
    <PageContainer title="Términos del pago anual" description="Lo que aceptan los alumnos al pedir el año completo.">
      {query.isPending && <LoadingTerms />}
      {query.isError && <LoadErrorState error={query.error} onRetry={() => query.refetch()} resource="los términos" />}
      {query.data && (
        <>
          <TermsEditor key={latest?.versionNumber ?? 0} initialText={latest?.text ?? ''} />
          <h2 className="font-heading text-lg font-semibold text-ink">Versiones publicadas</h2>
          <VersionsTable versions={versions} />
        </>
      )}
    </PageContainer>
  );
}

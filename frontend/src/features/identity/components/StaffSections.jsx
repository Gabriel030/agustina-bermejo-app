import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { useStaffSections } from '@/features/identity/hooks/useStaffSections';

const ROLE_LABEL = { TEACHER: 'Docente', PRECEPTOR: 'Preceptor' };

const KIND_LABEL = {
  SUBJECT_SECTION: 'Comisión',
  COURSE_SECTION: 'Comisión de curso',
  PROGRAM_COHORT: 'Cohorte',
  COURSE: 'Curso',
};

function SectionList({ title, sections, emptyText }) {
  return (
    <div className="flex flex-col gap-2">
      <h4 className="text-size-13 font-semibold text-ink-soft">{title}</h4>
      {sections.length === 0 ? (
        <p className="text-size-13 text-ink-faint">{emptyText}</p>
      ) : (
        <ul aria-label={`Comisiones ${title.toLowerCase()}`} className="flex flex-col divide-y divide-border rounded-control border border-border">
          {sections.map((section) => (
            <li key={`${section.role}-${section.kind}-${section.targetId}`} className="flex items-center justify-between gap-3 px-4 py-3">
              <div className="flex min-w-0 flex-col gap-0.5">
                <span className="text-size-14 font-medium text-ink">{section.name}</span>
                <span className="text-size-12 text-ink-faint">
                  {[KIND_LABEL[section.kind], section.context].filter(Boolean).join(' · ')}
                  {section.code && <> · <span className="whitespace-nowrap">{section.code}</span></>}
                </span>
              </div>
              <StatusPill tone="neutral">{ROLE_LABEL[section.role] ?? section.role}</StatusPill>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}

function SectionsContent({ personId }) {
  const { data, isLoading, isError, error, refetch } = useStaffSections(personId);

  if (isLoading) return <Skeleton className="h-10 w-64" />;
  if (isError) return <LoadErrorState error={error} onRetry={refetch} resource="las comisiones" bare />;
  if (data.current.length === 0 && data.past.length === 0) {
    return <EmptyState title="Sin comisiones" description="Todavía no tiene comisiones a cargo como docente ni como preceptor." />;
  }
  return (
    <div className="flex flex-col gap-4">
      <SectionList title="Vigentes" sections={data.current} emptyText="No tiene comisiones vigentes." />
      <SectionList title="Anteriores" sections={data.past} emptyText="No tiene comisiones anteriores." />
    </div>
  );
}

export function StaffSections({ personId }) {
  return (
    <div>
      <h3 className="mb-2 text-size-12 font-semibold uppercase tracking-wider text-ink-faint">Comisiones</h3>
      <SectionsContent personId={personId} />
    </div>
  );
}

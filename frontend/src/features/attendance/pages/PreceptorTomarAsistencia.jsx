import { useState } from 'react';
import { AlertTriangle, Info, Lock } from 'lucide-react';
import { useParams } from 'react-router-dom';
import { describeError } from '@/api/describeError';
import { Breadcrumb } from '@/components/Breadcrumb';
import { Buscador } from '@/components/Buscador';
import { Card } from '@/components/Card';
import { DatePicker } from '@/components/DatePicker';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { PageContainer } from '@/components/PageContainer';
import { PageTitle } from '@/components/PageTitle';
import { Skeleton } from '@/components/Skeleton';
import { StickyActionBar } from '@/components/StickyActionBar';
import { Checkbox } from '@/components/ui/checkbox';
import { Label } from '@/components/ui/label';
import { toast } from '@/components/ui/toast-store';
import { useStaffSectionContext } from '@/features/announcements';
import { AttendanceSaveBar } from '@/features/attendance/components/AttendanceSaveBar';
import { AttendanceBanner, SavedStatePill } from '@/features/attendance/components/AttendanceStatusIndicators';
import { AttendanceSummaryCard } from '@/features/attendance/components/AttendanceSummaryCard';
import { CoveringRosterTable } from '@/features/attendance/components/CoveringRosterTable';
import { TeacherAttendanceForm } from '@/features/attendance/components/TeacherAttendanceBlock';
import {
  useCoveringAttendance,
  useRecordCoveringTeacher,
  useSaveCoveringAttendance,
} from '@/features/attendance/hooks/useCoveringAttendance';
import { useDraftExitGuard } from '@/features/attendance/hooks/useDraftExitGuard';
import { EDITABLE_SAVED_STATUSES, saveErrorMessage } from '@/features/attendance/lib/attendanceStatuses';
import { localIsoDate } from '@/lib/calendario';

const BANNERS = {
  TEACHER_NOT_ABSENT: { icon: Lock, text: 'Para tomar la lista, primero registrá al docente como ausente o justificado.' },
  TAKEN_BY_TEACHER: { icon: Info, text: 'El docente ya tomó la asistencia de esta clase. Solo lectura.' },
  ALLOWED: { icon: Info, text: 'Vas a tomar la asistencia en lugar del docente. Queda registrado con tu nombre.' },
};

function matches(student, term) {
  return `${student.studentName} ${student.dni}`.toLowerCase().includes(term.trim().toLowerCase());
}

function countOf(statuses, value) {
  return Object.values(statuses).filter((status) => status === value).length;
}

function CoveringForm({ type, sectionId, classDate, data }) {
  const [changes, setChanges] = useState({});
  const [selected, setSelected] = useState(() => new Set());
  const [search, setSearch] = useState('');
  const [error, setError] = useState(null);
  const teacherMutation = useRecordCoveringTeacher(type, sectionId, classDate);
  const save = useSaveCoveringAttendance(type, sectionId, classDate);

  const saved = Object.fromEntries(data.entries.map((entry) => [entry.enrollmentId, entry.status]));
  const statuses = { ...saved, ...changes };
  const students = data.roster;
  const visible = students.filter((student) => matches(student, search));
  const allowed = data.access === 'ALLOWED';
  const changedCount = Object.keys(changes).length;
  const markedCount = students.filter((student) => statuses[student.enrollmentId]).length;
  const { leaveDialog } = useDraftExitGuard(changedCount, changedCount > 0);

  const isLocked = (enrollmentId) => {
    if (!allowed) return true;
    if (saved[enrollmentId] == null) return false;
    return classDate !== localIsoDate() || !EDITABLE_SAVED_STATUSES.includes(saved[enrollmentId]);
  };
  const selectable = visible.filter((student) => !isLocked(student.enrollmentId));

  function mark(ids, value) {
    setError(null);
    setChanges((current) => {
      const next = { ...current };
      ids.forEach((id) => {
        if (saved[id] === value) delete next[id];
        else next[id] = value;
      });
      return next;
    });
  }

  function markSelected(value) {
    mark([...selected], value);
    setSelected(new Set());
  }

  function toggle(id) {
    setSelected((current) => {
      const next = new Set(current);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  }

  async function submit() {
    setError(null);
    try {
      await save.mutateAsync(Object.entries(changes).map(([enrollmentId, status]) => ({ enrollmentId: Number(enrollmentId), status })));
      setChanges({});
      toast.success('Asistencia guardada.');
    } catch (failure) {
      setError(saveErrorMessage(failure));
      toast.error(describeError(failure, { fallback: 'No pudimos guardar la asistencia. Probá de nuevo.' }).message);
    }
  }

  const banner = BANNERS[data.access];
  const teachers = data.teachers.map((teacher) => ({
    instructorId: teacher.instructorId,
    instructorName: teacher.fullName,
    record: teacher.status ? { status: teacher.status } : undefined,
  }));

  return (
    <>
      {teachers.length > 0 && data.access !== 'TAKEN_BY_TEACHER' && (
        <Card className="p-4">
          <TeacherAttendanceForm
            teachers={teachers}
            record={teacherMutation.mutateAsync}
            isSaving={teacherMutation.isPending}
            saveLabel="Guardar docente"
          />
        </Card>
      )}

      {banner && <AttendanceBanner tone="neutral" icon={banner.icon}>{banner.text}</AttendanceBanner>}
      {error && <AttendanceBanner tone="danger" role="alert" icon={AlertTriangle}>{error}</AttendanceBanner>}

      <AttendanceSummaryCard
        enrolled={students.length}
        present={countOf(statuses, 'PRESENT')}
        late={countOf(statuses, 'LATE')}
        absent={countOf(statuses, 'ABSENT')}
        marked={markedCount}
      />

      <Card role="region" aria-label="Lista de alumnos" className="flex flex-col gap-3 p-3 md:p-5">
        <Buscador value={search} onChange={setSearch} placeholder="Buscar por nombre o DNI" />
        {allowed && selectable.length > 0 && (
          <Label className="flex min-h-11 items-center gap-2">
            <Checkbox
              checked={selectable.every((student) => selected.has(student.enrollmentId))}
              onCheckedChange={(checked) => setSelected(new Set(checked ? selectable.map((student) => student.enrollmentId) : []))}
            />
            Seleccionar todos
          </Label>
        )}
        {visible.length === 0 ? (
          <EmptyState title="No hay alumnos para mostrar" description="La comisión no tiene alumnos activos, o ninguno coincide con la búsqueda." />
        ) : (
          <CoveringRosterTable
            students={visible}
            statuses={statuses}
            selected={selected}
            isLocked={isLocked}
            onToggle={toggle}
            onChangeStatus={(id, value) => mark([id], value)}
          />
        )}
      </Card>

      {selected.size > 0 ? (
        <StickyActionBar
          compact="menu"
          aria-label="Alumnos seleccionados"
          summary={<span className="text-size-14 font-semibold text-ink">{selected.size === 1 ? '1 alumno seleccionado' : `${selected.size} alumnos seleccionados`}</span>}
          compactSummary={`${selected.size} elegidos`}
          primary={{ label: 'Marcar presentes', onClick: () => markSelected('PRESENT') }}
          secondary={[
            { key: 'late', label: 'Marcar tarde', onSelect: () => markSelected('LATE') },
            { key: 'absent', label: 'Marcar ausentes', onSelect: () => markSelected('ABSENT') },
            { key: 'clear', label: 'Quitar selección', onSelect: () => setSelected(new Set()) },
          ]}
        />
      ) : (
        allowed && (
          <AttendanceSaveBar
            hasPendingChanges={changedCount > 0}
            changedCount={changedCount}
            saved={data.entries.length > 0}
            canceled={false}
            hasError={Boolean(error)}
            unmarkedCount={students.length - markedCount}
            saving={save.isPending}
            onSave={submit}
            onDiscard={() => setChanges({})}
          />
        )
      )}
      {leaveDialog}
    </>
  );
}

export function PreceptorTomarAsistencia() {
  const { cycleId, sectionId } = useParams();
  const { sectionType, sectionLabel, breadcrumb } = useStaffSectionContext(cycleId, sectionId);
  const [classDate, setClassDate] = useState(() => localIsoDate());
  const query = useCoveringAttendance(sectionType, sectionId, classDate);
  const data = query.data;

  return (
    <PageContainer className="gap-3 md:gap-4">
      <div className="flex flex-col gap-1.5">
        <Breadcrumb items={[...breadcrumb, { label: 'Tomar asistencia' }]} />
        <PageTitle>Tomar asistencia</PageTitle>
        {sectionLabel && <p className="text-size-12-5 text-ink-faint">{sectionLabel}</p>}
      </div>

      <div className="flex flex-wrap items-end justify-between gap-3">
        <div className="flex flex-col gap-1">
          <Label htmlFor="class-date" className="text-size-12-5 font-bold text-ink-soft">Fecha de la clase</Label>
          <DatePicker id="class-date" value={classDate} onChange={(value) => value && setClassDate(value)} />
        </div>
        {data && <SavedStatePill saved={data.entries.length > 0} />}
      </div>

      {query.isError ? (
        <LoadErrorState error={query.error} onRetry={() => query.refetch()} resource="la asistencia de la comisión" distinguishForbidden />
      ) : !data ? (
        <div className="flex flex-col gap-2" aria-busy="true" aria-label="Cargando">
          <Skeleton className="h-24" />
          <Skeleton className="h-40" />
        </div>
      ) : (
        <CoveringForm key={classDate} type={sectionType} sectionId={sectionId} classDate={classDate} data={data} />
      )}
    </PageContainer>
  );
}

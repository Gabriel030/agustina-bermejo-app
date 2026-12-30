import { useMemo } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { ChevronRight } from 'lucide-react';
import { Card } from '@/components/Card';
import { LoadErrorState } from '@/components/LoadErrorState';
import { EmptyState } from '@/components/EmptyState';
import { Skeleton } from '@/components/Skeleton';
import { DataTable } from '@/components/table/DataTable';
import { EstadoSolicitudBadge } from '@/features/enrollment/components/EstadoSolicitudBadge';
import { useMisSolicitudesCarrera, useMisSolicitudesCurso } from '@/features/enrollment/hooks/useCatalogo';

const emptyState = (
  <EmptyState
    title="Todavía no tenés solicitudes"
    description="Cuando pidas el alta en una carrera o te inscribas a un curso, vas a ver acá el estado de cada trámite. Elegí uno en las otras pestañas para empezar."
  />
);

const COLUMNS = [
  {
    id: 'type',
    header: 'Tipo',
    accessorFn: (fila) => fila.tipo,
    cell: ({ row }) => <span className="text-size-12 font-semibold text-ink-faint">{row.original.tipo}</span>,
    enableSorting: false,
  },
  {
    id: 'name',
    header: 'Nombre',
    accessorFn: (fila) => fila.nombre,
    cell: ({ row }) =>
      row.original.href ? (
        <Link to={row.original.href} className="flex max-w-full items-center justify-between gap-2 font-bold text-ink hover:underline">
          <span className="truncate">{row.original.nombre}</span>
          <ChevronRight size={16} className="shrink-0 text-ink-faint" aria-hidden="true" />
        </Link>
      ) : (
        <span className="font-bold text-ink">{row.original.nombre}</span>
      ),
    meta: { cardTitle: true },
    enableSorting: false,
  },
  {
    id: 'status',
    header: 'Estado',
    accessorFn: (fila) => fila.solicitud.status,
    cell: ({ row }) => <EstadoSolicitudBadge solicitud={row.original.solicitud} />,
    enableSorting: false,
  },
];

// Combina solicitudes de carrera (ProgramEnrollmentApplication, status propio)
// y de curso (CourseEnrollmentApplication, paymentStatus del PaymentReceipt) en
// una sola bandeja — dos vocabularios de estado distintos, un mismo componente
// visual (EstadoSolicitudBadge ya sabe mapear ambos). Solo las filas de carrera
// navegan a un detalle: no existe pantalla de detalle de solicitud de curso
// (no hace falta — no tiene documentación que subir, ver spec funcional).
export function TabMisSolicitudes() {
  const navigate = useNavigate();
  const { data: solicitudesCarrera, isLoading: cargandoCarrera, isError: errorCarrera, refetch: refetchCarrera } = useMisSolicitudesCarrera();
  const { data: solicitudesCurso, isLoading: cargandoCurso, isError: errorCurso, refetch: refetchCurso } = useMisSolicitudesCurso();

  const filas = useMemo(() => {
    const carrera = (solicitudesCarrera ?? []).map((s) => ({
      key: `carrera-${s.id}`,
      tipo: 'Carrera',
      nombre: s.programName,
      solicitud: s,
      href: `/mis-solicitudes/${s.id}`,
    }));
    const curso = (solicitudesCurso ?? []).map((s) => ({
      key: `curso-${s.id}`,
      tipo: 'Curso',
      nombre: s.courseName,
      solicitud: { status: s.courseEnrollmentStatus === 'WAITLISTED' ? 'WAITLISTED' : s.paymentStatus },
      href: null,
    }));
    return [...carrera, ...curso];
  }, [solicitudesCarrera, solicitudesCurso]);

  if (errorCarrera || errorCurso) {
    return (
      <LoadErrorState
        onRetry={() => {
          refetchCarrera();
          refetchCurso();
        }}
        resource="tus solicitudes"
      />
    );
  }
  if (cargandoCarrera || cargandoCurso) {
    return (
      <Card className="flex flex-col gap-3 p-5" aria-busy="true">
        <Skeleton className="h-6 w-full" />
        <Skeleton className="h-6 w-full" />
        <Skeleton className="h-6 w-full" />
      </Card>
    );
  }
  return (
    <Card className="p-2">
      <DataTable
        columns={COLUMNS}
        data={filas}
        onRowClick={(fila) => navigate(fila.href)}
        isRowClickable={(fila) => Boolean(fila.href)}
        getRowId={(fila) => fila.key}
        caption="Mis solicitudes"
        emptyState={emptyState}
        minWidth={420}
      />
    </Card>
  );
}

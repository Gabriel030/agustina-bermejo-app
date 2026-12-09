import { useEffect, useState } from 'react';
import { useActiveRole } from '@/hooks/useActiveRole';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { Search, ChevronRight } from 'lucide-react';
import { toast } from '@/components/ui/toast-store';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { Input } from '@/components/ui/input';
import { Skeleton } from '@/components/Skeleton';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Button } from '@/components/ui/button';
import { usePersonal } from '@/features/identity/hooks/usePersonal';
import { useCrearPersonal } from '@/features/identity/hooks/useAccionesPersonal';
import { AltaPersonalModal } from '@/features/identity/components/AltaPersonalModal';

const TABS = [
  { id: 'activos', label: 'Activos', params: { status: 'ACTIVE' } },
  { id: 'bajas', label: 'Bajas', params: { status: 'INACTIVE' } },
];

const ETIQUETA_ROL = {
  DOCENTE: 'Docente',
  PRECEPTOR: 'Preceptor',
  ADMINISTRATIVO: 'Administrativo',
  SUBDIRECTOR: 'Subdirector',
};

function createStaffErrorMessage(err) {
  if (err?.code === 'DNI_ALREADY_EXISTS') return 'Ya existe una persona con ese DNI o ese email.';
  if (err?.status === 403) return 'No tenés permiso para dar de alta personal con ese rol.';
  if (err?.status === 400) return 'Revisá los datos: completá los campos obligatorios y usá un email válido.';
  return 'No se pudo dar de alta al personal. Intentá de nuevo.';
}

function useDebounce(value, delay) {
  const [debounced, setDebounced] = useState(value);
  useEffect(() => {
    const timer = setTimeout(() => setDebounced(value), delay);
    return () => clearTimeout(timer);
  }, [value, delay]);
  return debounced;
}

function FilaPersonal({ persona, onClick }) {
  return (
    <Button
      variant="row"
      size="row"
      type="button"
      onClick={onClick}
      >
      <div className="flex min-w-0 flex-col">
        <span className="truncate text-size-14 font-medium text-ink">
          {persona.apellido}, {persona.nombre}
        </span>
        <span className="text-size-12 text-ink-faint">{persona.email}</span>
      </div>
      <div className="flex shrink-0 items-center gap-3">
        <div className="flex flex-col items-end gap-0.5">
          <span className="font-mono text-size-13 text-ink-soft">{persona.dni}</span>
          <span className="text-size-12 text-ink-faint">
            {ETIQUETA_ROL[persona.role] ?? persona.role}
          </span>
        </div>
        <ChevronRight className="h-4 w-4 shrink-0 text-ink-faint" />
      </div>
    </Button>
  );
}

function ListaPersonal({ personal, isLoading, isError, error, onRetry, navigate, rolBase, tabActivo }) {
  if (isLoading) {
    return (
      <div className="flex flex-col gap-1">
        {Array.from({ length: 5 }).map((_, i) => (
          <Skeleton key={i} className="h-[60px] w-full rounded-control" />
        ))}
      </div>
    );
  }

  if (isError) {
    return <LoadErrorState bare error={error} onRetry={onRetry} resource="el personal" />;
  }

  if (!personal?.length) {
    return (
      <div className="flex min-h-[160px] items-center justify-center text-size-13 text-ink-faint">
        No se encontraron miembros del personal que coincidan.
      </div>
    );
  }

  return (
    <div className="flex flex-col gap-1">
      {personal.map((persona) => (
        <FilaPersonal
          key={persona.id}
          persona={persona}
          onClick={() => navigate(`/${rolBase}/personal/${persona.id}?tab=${tabActivo}`)}
        />
      ))}
    </div>
  );
}

export function GestionPersonal() {
  const navigate = useNavigate();
  const [searchParams, setSearchParams] = useSearchParams();
  const { roleBase: rolBase } = useActiveRole();

  const tabDesdeUrl = searchParams.get('tab');
  const tabInicial = TABS.find((t) => t.id === tabDesdeUrl) ? tabDesdeUrl : 'activos';
  const [tabActivo, setTabActivo] = useState(tabInicial);
  const [searchInput, setSearchInput] = useState('');
  const searchDebounced = useDebounce(searchInput, 300);
  const [altaOpen, setAltaOpen] = useState(false);
  const [altaSession, setAltaSession] = useState(0);

  function handleTabChange(tab) {
    setTabActivo(tab);
    setSearchParams((prev) => { prev.set('tab', tab); return prev; }, { replace: true });
  }

  const tabParams = TABS.find((t) => t.id === tabActivo)?.params ?? {};
  const { data: personal, isLoading, isError, error, refetch } = usePersonal({ ...tabParams, search: searchDebounced || undefined });
  const crearMutation = useCrearPersonal();

  return (
    <PageContainer
      title="Gestión de personal"
      action={
        <Button
          variant="primary"
          onClick={() => {
            setAltaSession((n) => n + 1);
            setAltaOpen(true);
          }}
        >
          Nuevo personal
        </Button>
      }
    >
      <KpiSegmentedGroup label="Filtrar por estado">
        {TABS.map((tab) => (
          <KpiFilterChip
            key={tab.id}
            variant="segmented"
            label={tab.label}
            pressed={tabActivo === tab.id}
            onClick={() => handleTabChange(tab.id)}
          />
        ))}
      </KpiSegmentedGroup>

      <Card className="flex flex-col gap-3 p-4">
        <div className="relative">
          <Search size={15} className="absolute left-3 top-1/2 -translate-y-1/2 text-ink-faint" />
          <Input
            placeholder="Buscar por nombre, apellido o DNI…"
            value={searchInput}
            onChange={(e) => setSearchInput(e.target.value)}
            className="pl-9"
          />
        </div>

        <ListaPersonal
          personal={personal}
          isLoading={isLoading}
          isError={isError}
          error={error}
          onRetry={refetch}
          navigate={navigate}
          rolBase={rolBase}
          tabActivo={tabActivo}
        />
      </Card>

      <AltaPersonalModal
        key={altaSession}
        open={altaOpen}
        onClose={() => setAltaOpen(false)}
        onConfirmar={(data) =>
          crearMutation.mutate(data, {
            onSuccess: (created) => {
              setAltaOpen(false);
              toast.success(
                `${created?.apellido ?? data.apellido}, ${created?.nombre ?? data.nombre} quedó dado de alta. Le enviamos un email para que elija su contraseña.`,
              );
            },
            onError: (err) => toast.error(createStaffErrorMessage(err)),
          })
        }
        isPending={crearMutation.isPending}
      />
    </PageContainer>
  );
}

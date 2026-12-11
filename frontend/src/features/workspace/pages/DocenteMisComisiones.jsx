import { useRef, useState } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";
import { Card } from "@/components/Card";
import { PageContainer } from "@/components/PageContainer";
import { StatusPill } from "@/components/StatusPill";
import { EmptyState } from "@/components/EmptyState";
import { LoadErrorState } from "@/components/LoadErrorState";
import { Buscador } from "@/components/Buscador";
import { Paginador } from "@/components/Paginador";
import { TabCount } from "@/components/TabCount";
import { Button } from "@/components/ui/button";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { DataTable } from "@/components/table/DataTable";
import { useMediaQuery } from "@/hooks/useMediaQuery";
import {
  TEACHER_SECTIONS_PAGE_SIZE,
  useTeacherCurrentSections,
  useTeacherHistorySections,
} from "@/features/evaluation";
import {
  FilterSelects,
  MobileFilterSheet,
} from "../components/TeacherSectionFilters";
import {
  CURRENT_COLUMNS,
  HISTORY_COLUMNS,
} from "../components/teacherSectionColumns";
import { StudentsSortContext } from "../lib/studentsSortContext";
import {
  nextStudentsSort,
  readTeacherFilters,
  sectionDetailPath,
  writeTeacherFilters,
} from "../lib/teacherSections";

const NO_CAREERS = [];

function useTeacherFilters() {
  const [searchParams, setSearchParams] = useSearchParams();
  const filters = readTeacherFilters(searchParams);
  const update = (changes) => {
    setSearchParams(writeTeacherFilters({ ...filters, page: 1, ...changes }), {
      replace: true,
    });
  };
  return { filters, update };
}

function EmptyList({ tab, hasFilters, onClear }) {
  if (hasFilters) {
    return (
      <EmptyState
        title="No hay comisiones para mostrar"
        description="Probá con otra búsqueda o limpiá los filtros."
        action={
          <Button
            variant="outline"
            onClick={onClear}
            className="min-h-11 md:min-h-8"
          >
            Limpiar filtros
          </Button>
        }
      />
    );
  }
  return tab === "current" ? (
    <EmptyState
      title="Todavía no tenés comisiones en curso"
      description="Las comisiones aparecen acá cuando Dirección te las asigna y el ciclo se aprueba."
    />
  ) : (
    <EmptyState
      title="Todavía no tenés comisiones en el historial"
      description="Las comisiones cuyo período terminó aparecen acá."
    />
  );
}

export function DocenteMisComisiones() {
  const navigate = useNavigate();
  const isMobile = useMediaQuery("(max-width: 767px)");
  const { filters, update } = useTeacherFilters();
  const [searchText, setSearchText] = useState(filters.q);
  const [sheetOpen, setSheetOpen] = useState(false);
  const searchTimer = useRef(null);
  const isCurrent = filters.tab === "current";

  const current = useTeacherCurrentSections(filters, isCurrent);
  const history = useTeacherHistorySections(filters, !isCurrent);
  const active = isCurrent ? current : history;
  const summary =
    active.data?.summary ?? current.data?.summary ?? history.data?.summary;

  const sortControl = {
    sort: filters.sort,
    onToggleSort: () => update({ sort: nextStudentsSort(filters.sort) }),
  };

  const changeSearch = (text) => {
    setSearchText(text);
    clearTimeout(searchTimer.current);
    searchTimer.current = setTimeout(() => update({ q: text.trim() }), 300);
  };

  const hasFilters = Boolean(
    filters.q ||
    (isCurrent && (filters.career || filters.pending || filters.sort)),
  );
  const activeFilterCount = isCurrent
    ? [filters.career, filters.pending, filters.sort].filter(Boolean).length
    : 0;
  const clearFilters = () => {
    clearTimeout(searchTimer.current);
    setSearchText("");
    update({ q: "", career: "", pending: "", sort: "" });
  };

  const changeTab = (tab) => {
    clearTimeout(searchTimer.current);
    update({ tab, q: searchText.trim(), career: "", pending: "", sort: "" });
  };

  const failed = active.isError && !active.data;

  const total = active.data?.totalElements ?? 0;
  const totalPages = Math.max(1, Math.ceil(total / TEACHER_SECTIONS_PAGE_SIZE));
  const attention = summary?.attentionCount ?? 0;

  return (
    <PageContainer title="Mis comisiones">
      <Tabs value={filters.tab} onValueChange={changeTab}>
        <TabsList variant="line">
          <TabsTrigger value="current">
            En curso
            {summary && <TabCount count={summary.currentCount} />}
          </TabsTrigger>
          <TabsTrigger value="history">
            Historial
            {summary && <TabCount count={summary.historyCount} />}
          </TabsTrigger>
        </TabsList>
        <TabsContent value={filters.tab}>
          {failed ? (
            <LoadErrorState
              error={active.error}
              resource="tus comisiones"
              onRetry={active.refetch}
              distinguishForbidden
            />
          ) : (
            <Card className="flex flex-col gap-3 p-4">
              <div className="flex flex-wrap items-center gap-3">
                <Buscador
                  value={searchText}
                  onChange={changeSearch}
                  ariaLabel="Buscar por materia o código"
                  placeholder="Buscar por materia o código"
                  className="w-full basis-full max-md:min-h-11 md:w-72 md:basis-auto"
                />
                {isCurrent && !isMobile && (
                  <FilterSelects
                    filters={filters}
                    careers={summary?.careers ?? NO_CAREERS}
                    onChange={update}
                    showSort={false}
                  />
                )}
                {isCurrent && attention > 0 && (
                  <StatusPill tone="warning">
                    {attention} {attention === 1 ? "requiere" : "requieren"} tu
                    atención
                  </StatusPill>
                )}
                {isCurrent && isMobile && (
                  <MobileFilterSheet
                    open={sheetOpen}
                    onOpenChange={setSheetOpen}
                    activeCount={activeFilterCount}
                    filters={filters}
                    careers={summary?.careers ?? NO_CAREERS}
                    onChange={update}
                    onClear={clearFilters}
                  />
                )}
                {hasFilters &&
                  !isMobile &&
                  Boolean(active.data?.items?.length) && (
                    <Button variant="link" type="button" onClick={clearFilters}>
                      Limpiar filtros
                    </Button>
                  )}
                <span
                  role="status"
                  aria-live="polite"
                  className="text-size-14 text-ink-soft sm:ml-auto"
                >
                  {active.data
                    ? `${total} ${total === 1 ? "comisión" : "comisiones"}`
                    : ""}
                </span>
              </div>
              <StudentsSortContext.Provider value={sortControl}>
                <DataTable
                  columns={isCurrent ? CURRENT_COLUMNS : HISTORY_COLUMNS}
                  data={active.data?.items}
                  getRowId={(item) => `${item.kind}-${item.sectionId}`}
                  isLoading={active.isLoading}
                  minWidth={980}
                  className="table-fixed"
                  onRowClick={(item) => navigate(sectionDetailPath(item, null))}
                  emptyState={
                    <EmptyList
                      tab={filters.tab}
                      hasFilters={hasFilters}
                      onClear={clearFilters}
                    />
                  }
                />
              </StudentsSortContext.Provider>
              <Paginador
                page={filters.page}
                totalPages={totalPages}
                onChange={(page) => update({ page })}
              />
            </Card>
          )}
        </TabsContent>
      </Tabs>
    </PageContainer>
  );
}

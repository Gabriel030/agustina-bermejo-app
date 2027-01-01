import { useSearchParams } from 'react-router-dom';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { CourseListingTable } from '@/features/academic-structure/components/CourseListingTable';
import { CourseStartCalendar } from '@/features/academic-structure/components/CourseStartCalendar';

const VIEW_PARAM = 'vista';
const CALENDAR_VIEW = 'calendario';

export function CoursesOverview({ detailPath, emptyAction }) {
  const [searchParams, setSearchParams] = useSearchParams();
  const view = searchParams.get(VIEW_PARAM) === CALENDAR_VIEW ? CALENDAR_VIEW : 'cursos';

  function selectView(next) {
    setSearchParams(
      (current) => {
        const params = new URLSearchParams(current);
        if (next === CALENDAR_VIEW) params.set(VIEW_PARAM, next);
        else params.delete(VIEW_PARAM);
        return params;
      },
      { replace: true },
    );
  }

  return (
    <Tabs value={view} onValueChange={selectView} className="flex flex-col gap-3">
      <TabsList variant="line">
        <TabsTrigger value="cursos">Cursos</TabsTrigger>
        <TabsTrigger value={CALENDAR_VIEW}>Calendario de inicios</TabsTrigger>
      </TabsList>
      <TabsContent value="cursos">
        <CourseListingTable detailPath={detailPath} emptyAction={emptyAction} />
      </TabsContent>
      <TabsContent value={CALENDAR_VIEW}>
        <CourseStartCalendar detailPath={detailPath} />
      </TabsContent>
    </Tabs>
  );
}

import { useContext } from 'react';
import { Link } from 'react-router-dom';
import { ChevronDown, ChevronUp, ChevronsUpDown } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { roleLabel, sectionDetailPath } from '../lib/teacherSections';
import { StudentsSortContext } from '../lib/studentsSortContext';

export function CommissionCell({ row, tab }) {
  return (
    <div className="flex min-w-0 flex-col whitespace-normal">
      <Link to={sectionDetailPath(row, null)} className="font-bold text-ink hover:underline">
        {row.subjectName} · {row.sectionName}
      </Link>
      <span className="text-size-12 text-ink-faint">
        {row.code && <span className="font-semibold tabular-nums text-ink-soft">{row.code}</span>}
        {row.code && tab === 'current' && ' · '}
        {tab === 'current' && roleLabel(row.role)}
      </span>
    </div>
  );
}

export function StudentsHeader() {
  const { sort, onToggleSort } = useContext(StudentsSortContext);
  const Icon = sort === 'STUDENTS_DESC' ? ChevronDown : sort === 'STUDENTS_ASC' ? ChevronUp : ChevronsUpDown;
  return (
    <Button
      type="button"
      variant="ghost"
      size="inline"
      onClick={onToggleSort}
      className="text-size-12 font-bold tracking-wide text-ink-faint uppercase hover:bg-transparent hover:text-foreground"
    >
      Alumnos
      <Icon aria-hidden="true" className={sort ? 'size-3.5 text-primary' : 'size-3.5 opacity-30'} />
    </Button>
  );
}


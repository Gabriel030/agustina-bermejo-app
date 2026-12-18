export const EXAM_BOARD_STATUS = {
  SCHEDULED: { label: 'Agendada', tone: 'accent' },
  CLOSED: { label: 'Cerrada', tone: 'neutral' },
  CANCELED: { label: 'Cancelada', tone: 'danger' },
};

export const EXAM_BOARD_SEGMENTS = [
  { value: 'ALL', label: 'Todas' },
  { value: 'SCHEDULED', label: 'Agendadas' },
  { value: 'CLOSED', label: 'Cerradas' },
  { value: 'CANCELED', label: 'Canceladas' },
];

export const EXAM_BOARD_EMPTY_TITLE = {
  ALL: 'Todavía no hay mesas de examen',
  SCHEDULED: 'Todavía no hay mesas agendadas',
  CLOSED: 'Todavía no hay mesas cerradas',
  CANCELED: 'Todavía no hay mesas canceladas',
};

export function examBoardSubject(board) {
  return board.subjectName ?? board.courseSubjectName ?? 'Materia';
}

export function examBoardSegment(value) {
  return EXAM_BOARD_SEGMENTS.some((segment) => segment.value === value) ? value : 'ALL';
}

export function countExamBoardsByStatus(boards) {
  const counts = { ALL: boards.length, SCHEDULED: 0, CLOSED: 0, CANCELED: 0 };
  boards.forEach((board) => {
    if (board.status in counts) counts[board.status] += 1;
  });
  return counts;
}

function normalized(text) {
  return text.normalize('NFD').replace(/\p{Diacritic}/gu, '').toLowerCase();
}

export function filterExamBoards(boards, segment, query) {
  const needle = normalized(query.trim());
  return boards.filter(
    (board) =>
      (segment === 'ALL' || board.status === segment) && (!needle || normalized(examBoardSubject(board)).includes(needle)),
  );
}

export const ATTENTION_LIMIT = 5;

function startOfDay(date) {
  return new Date(date.getFullYear(), date.getMonth(), date.getDate());
}

function parseDay(isoDay) {
  const [year, month, day] = String(isoDay).slice(0, 10).split('-').map(Number);
  return new Date(year, month - 1, day);
}

function boardName(board) {
  return board.subjectName ?? board.courseSubjectName ?? 'Mesa de examen';
}

export function boardsNeedingAttention(boards, now = new Date()) {
  const today = startOfDay(now);
  return boards
    .map((board) => {
      const date = parseDay(board.examDate);
      const hasTribunal = (board.tribunal?.length ?? board.tribunalInstructorIds?.length ?? 0) > 0;
      if (date < today) return { id: board.id, date: board.examDate, title: boardName(board), subtitle: 'Acta lista para cerrar', kind: 'close' };
      if (!hasTribunal) return { id: board.id, date: board.examDate, title: boardName(board), subtitle: 'Todavía no tiene tribunal', kind: 'noTribunal' };
      return null;
    })
    .filter(Boolean)
    .sort((a, b) => a.date.localeCompare(b.date));
}

export function evaluationName(evaluation, courseworkCount) {
  if (evaluation.kind === 'EXAM') return `Parcial ${evaluation.sequence}`;
  return courseworkCount > 1 ? `Trabajo práctico ${evaluation.sequence}` : 'Trabajo práctico';
}

export function formatScore(score) {
  return Number(score).toLocaleString('es-AR', { maximumFractionDigits: 2 });
}

export function unreachableMessage(goal, courseworkCount) {
  const blocker = goal.blockedBy.length === 1 ? goal.blockedBy[0] : null;
  const cause = blocker ? `Con la nota del ${evaluationName(blocker, courseworkCount)}` : 'Con las notas cargadas';
  if (goal.kind === 'PROMOTION') return `${cause} ya no llegás a promocionar.`;
  if (blocker?.kind === 'TP') return `${cause} ya no llegás a aprobar la cursada.`;
  return `${cause} ya no llegás a aprobar la cursada sin ${blocker ? 'recuperarlo' : 'recuperar'}.`;
}

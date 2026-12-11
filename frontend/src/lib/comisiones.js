export const ESTADO_CONFIG_LABEL = {
  DRAFT: { label: 'Borrador', tone: 'neutral' },
  PENDING_APPROVAL: { label: 'Pendiente', tone: 'warning' },
  APPROVED: { label: 'Aprobado', tone: 'success' },
  REJECTED: { label: 'Rechazado', tone: 'danger' },
};

export const ROL_INSTRUCTOR_LABEL = {
  LEAD: 'Titular',
  ASSISTANT: 'Adjunto',
  PRACTICAL: 'Práctico',
  LAB: 'Laboratorio',
  GUEST: 'Invitado',
};

function hoy() {
  return new Date();
}

export function comisionCerrada(termEndDate) {
  return !!termEndDate && hoy() > new Date(termEndDate);
}

export function parsearFecha(fechaIso) {
  if (!fechaIso) return null;
  const soloDia = /^(\d{4})-(\d{2})-(\d{2})$/.exec(fechaIso);
  if (soloDia) return new Date(Number(soloDia[1]), Number(soloDia[2]) - 1, Number(soloDia[3]));
  return new Date(fechaIso);
}

export function formatearFecha(fechaIso) {
  if (!fechaIso) return null;
  return parsearFecha(fechaIso).toLocaleDateString('es-AR', { day: 'numeric', month: 'short', year: 'numeric' });
}

export function formatearDiaMes(fechaIso) {
  if (!fechaIso) return null;
  const fecha = parsearFecha(fechaIso);
  const dia = String(fecha.getDate()).padStart(2, '0');
  const mes = String(fecha.getMonth() + 1).padStart(2, '0');
  return `${dia}/${mes}`;
}

export function plazoConfiguracionVencido(fechaIso) {
  const limite = parsearFecha(fechaIso);
  const ahora = hoy();
  const inicioDeHoy = new Date(ahora.getFullYear(), ahora.getMonth(), ahora.getDate());
  return inicioDeHoy > limite;
}

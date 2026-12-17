const BACKUP_STATES = {
  OK: { tone: 'success', status: 'Al día' },
  ATTENTION: { tone: 'danger', status: 'Requiere atención' },
  STALE: { tone: 'warning', status: 'Sin novedades' },
  NOT_CONFIGURED: { tone: 'neutral', status: 'Sin configurar' },
};

export function backupStatus(status, formatMoment) {
  const state = BACKUP_STATES[status.state] ?? BACKUP_STATES.NOT_CONFIGURED;
  const lastBackup = status.summary?.lastCompleteBackupAt;
  if (status.state === 'NOT_CONFIGURED') return { ...state, detail: 'Los backups todavía no están activos en el servidor.' };
  return { ...state, detail: lastBackup ? `Último backup completo: ${formatMoment(lastBackup)}` : 'Todavía no hay un backup completo registrado.' };
}

export function whatsAppStatus(setting) {
  const unavailable = !setting.providerConfigured || (setting.pendingRequirements ?? []).length > 0;
  if (unavailable && setting.enabled) return { tone: 'warning', status: 'Encendido sin envío', detail: 'Falta completar la configuración para que salgan los mensajes.' };
  if (unavailable) return { tone: 'neutral', status: 'Sin configurar', detail: 'Falta completar la configuración del proveedor.' };
  if (setting.enabled) return { tone: 'success', status: 'Activo', detail: 'Los avisos masivos salen también por WhatsApp.' };
  return { tone: 'neutral', status: 'Detenido', detail: 'Los envíos masivos por WhatsApp están detenidos.' };
}

export function debtBlockStatus(rules, contextLabels) {
  const active = rules.filter((rule) => rule.blocks && rule.effective);
  if (active.length === 0) return { tone: 'neutral', status: 'Desactivado', detail: 'No se bloquea a nadie por deuda.' };
  return { tone: 'success', status: 'Activo', detail: `Bloquea: ${active.map((rule) => contextLabels[rule.context] ?? rule.context).join(' y ')}` };
}

export function monthlyRunStatus(runs, statusLabels, statusTones, formatPeriod) {
  const latest = runs.filter((run) => run.mode !== 'SIMULATION').sort((a, b) => String(b.period).localeCompare(String(a.period)) || String(b.startedAt).localeCompare(String(a.startedAt)))[0];
  if (!latest) return { tone: 'neutral', status: 'Sin corridas', detail: 'Todavía no se emitió ningún mes.' };
  return { tone: statusTones[latest.status] ?? 'neutral', status: statusLabels[latest.status] ?? 'Sin dato', detail: `Período ${formatPeriod(latest.period)}` };
}

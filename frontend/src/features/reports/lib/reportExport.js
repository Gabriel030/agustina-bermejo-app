export const EXPORT_FORMAT_LABELS = {
  PDF: { option: 'PDF con membrete', description: 'Con logo, filtros, fecha de emisión y firmas', busy: 'Generando PDF…', noun: 'el PDF' },
  XLSX: { option: 'Planilla', description: 'Archivo .xlsx para seguir trabajando los datos', busy: 'Generando planilla…', noun: 'la planilla' },
};

export function exportStateOf(exportMutation) {
  if (exportMutation.isPending) return 'busy';
  if (exportMutation.isError) return 'error';
  if (exportMutation.isSuccess) return 'done';
  return 'idle';
}

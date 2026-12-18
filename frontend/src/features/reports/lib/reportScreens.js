const REPORT_SCREEN_SLUGS = {
  STATUS_MATRIX: 'matriz-de-estados',
};

export function reportScreenSlugOf(type) {
  return REPORT_SCREEN_SLUGS[type] ?? null;
}

const REPORT_SCREEN_SLUGS = {};

export function reportScreenSlugOf(type) {
  return REPORT_SCREEN_SLUGS[type] ?? null;
}

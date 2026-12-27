const USER_AGENT_FAMILIES = [
  { family: 'Edge', pattern: /Edg\/(\d+)/ },
  { family: 'Opera', pattern: /OPR\/(\d+)/ },
  { family: 'Firefox', pattern: /Firefox\/(\d+)/ },
  { family: 'Chrome', pattern: /(?:Chrome|CriOS)\/(\d+)/ },
  { family: 'Safari', pattern: /Version\/(\d+).*Safari/ },
];

const NON_BRAND_PATTERN = /Not|Chromium/i;

function roundToTens(value) {
  return Math.round(value / 10) * 10;
}

function browserFromBrands(userAgentData) {
  const brand = userAgentData?.brands?.find((entry) => !NON_BRAND_PATTERN.test(entry.brand));
  if (!brand) return null;
  return { family: brand.brand, majorVersion: brand.version.split('.')[0] };
}

function browserFromUserAgent(userAgent = '') {
  const match = USER_AGENT_FAMILIES.map(({ family, pattern }) => ({ family, found: pattern.exec(userAgent) })).find(
    ({ found }) => found,
  );
  if (!match) return { family: 'Other', majorVersion: null };
  return { family: match.family, majorVersion: match.found[1] };
}

function browserOf({ userAgentData, userAgent }) {
  return browserFromBrands(userAgentData) ?? browserFromUserAgent(userAgent);
}

export function buildFeedbackContext(source) {
  return {
    viewport: { width: roundToTens(source.innerWidth), height: roundToTens(source.innerHeight) },
    devicePixelRatio: Math.round(source.devicePixelRatio * 10) / 10,
    pwa: source.standalone === true,
    theme: source.theme === 'dark' ? 'dark' : 'light',
    online: source.online === true,
    browser: browserOf(source),
  };
}

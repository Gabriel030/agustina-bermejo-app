import { describe, expect, it } from 'vitest';
import { buildFeedbackContext } from './feedbackContext';

const CHROME_ON_ANDROID =
  'Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.6778.85 Mobile Safari/537.36';
const EDGE_ON_WINDOWS =
  'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36 Edg/131.0.2903.70';
const SAFARI_ON_IPHONE =
  'Mozilla/5.0 (iPhone; CPU iPhone OS 17_2 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.2 Mobile/15E148 Safari/604.1';

function sourceWith(overrides = {}) {
  return {
    innerWidth: 393,
    innerHeight: 851,
    devicePixelRatio: 2.625,
    standalone: false,
    theme: 'light',
    online: true,
    userAgent: CHROME_ON_ANDROID,
    userAgentData: undefined,
    ...overrides,
  };
}

describe('buildFeedbackContext', () => {
  it('roundsViewportToTensAndKeepsTheClosedList', () => {
    const context = buildFeedbackContext(sourceWith());

    expect(context.viewport).toEqual({ width: 390, height: 850 });
    expect(context.devicePixelRatio).toBe(2.6);
    expect(Object.keys(context).sort()).toEqual(['browser', 'devicePixelRatio', 'online', 'pwa', 'theme', 'viewport']);
  });

  it('reportsPwaThemeAndConnection', () => {
    const context = buildFeedbackContext(sourceWith({ standalone: true, theme: 'dark', online: false }));

    expect(context).toMatchObject({ pwa: true, theme: 'dark', online: false });
  });

  it('browserFromUserAgentDataBrands', () => {
    const context = buildFeedbackContext(
      sourceWith({
        userAgentData: {
          brands: [
            { brand: 'Not:A-Brand', version: '99' },
            { brand: 'Chromium', version: '131' },
            { brand: 'Google Chrome', version: '131' },
          ],
        },
      }),
    );

    expect(context.browser).toEqual({ family: 'Google Chrome', majorVersion: '131' });
  });

  it('browserFromUserAgentStringWithoutBrands', () => {
    expect(buildFeedbackContext(sourceWith({ userAgent: EDGE_ON_WINDOWS })).browser).toEqual({ family: 'Edge', majorVersion: '131' });
    expect(buildFeedbackContext(sourceWith({ userAgent: SAFARI_ON_IPHONE })).browser).toEqual({ family: 'Safari', majorVersion: '17' });
    expect(buildFeedbackContext(sourceWith({ userAgent: CHROME_ON_ANDROID })).browser).toEqual({ family: 'Chrome', majorVersion: '131' });
  });
});

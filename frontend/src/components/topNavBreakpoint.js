export const TOP_NAV_BREAKPOINTS = {
  standard: {
    barVisible: 'lg:flex',
    mobileHidden: 'lg:hidden',
    compact: false,
  },
  wide: {
    barVisible: 'min-[1220px]:flex',
    mobileHidden: 'min-[1220px]:hidden',
    compact: false,
  },
  wideDirector: {
    barVisible: 'min-[1280px]:flex',
    mobileHidden: 'min-[1280px]:hidden',
    compact: true,
  },
};

export function topNavBreakpointFor(topNav) {
  if (topNav === 'wideDirector') return TOP_NAV_BREAKPOINTS.wideDirector;
  return topNav === 'wide' ? TOP_NAV_BREAKPOINTS.wide : TOP_NAV_BREAKPOINTS.standard;
}

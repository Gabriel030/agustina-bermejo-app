export const TOP_NAV_BREAKPOINTS = {
  standard: {
    barVisible: 'lg:flex',
    mobileHidden: 'lg:hidden',
  },
  wide: {
    barVisible: 'min-[1220px]:flex',
    mobileHidden: 'min-[1220px]:hidden',
  },
};

export function topNavBreakpointFor(topNav) {
  return topNav === 'wide' ? TOP_NAV_BREAKPOINTS.wide : TOP_NAV_BREAKPOINTS.standard;
}

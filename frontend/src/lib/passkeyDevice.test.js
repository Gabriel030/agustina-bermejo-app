import { afterEach, describe, expect, it } from 'vitest';
import {
  dismissPasskeyOfferOnThisDevice,
  forgetPasskeyDeviceIfRemoved,
  isPasskeyDevice,
  markPasskeyDevice,
  recordPasswordLogin,
  shouldOfferPasskey,
  snoozePasskeyOffer,
} from '@/lib/passkeyDevice';

const DAY = 24 * 60 * 60 * 1000;

function signInTwice() {
  recordPasswordLogin();
  recordPasswordLogin();
}

describe('passkey device memory', () => {
  afterEach(() => localStorage.clear());

  it('offersOnlyFromTheSecondPasswordLogin', () => {
    recordPasswordLogin();
    expect(shouldOfferPasskey()).toBe(false);
    recordPasswordLogin();
    expect(shouldOfferPasskey()).toBe(true);
  });

  it('offersAgainThirtyDaysAfterNotNow', () => {
    signInTwice();
    snoozePasskeyOffer(0);
    expect(shouldOfferPasskey(29 * DAY)).toBe(false);
    expect(shouldOfferPasskey(31 * DAY)).toBe(true);
  });

  it('neverOffersAgainOnADismissedDevice', () => {
    signInTwice();
    dismissPasskeyOfferOnThisDevice();
    expect(shouldOfferPasskey(Number.MAX_SAFE_INTEGER)).toBe(false);
  });

  it('forgetsTheDeviceOnlyWhenItsPasskeyIsRemoved', () => {
    markPasskeyDevice(7);
    forgetPasskeyDeviceIfRemoved(8, 1);
    expect(isPasskeyDevice()).toBe(true);
    forgetPasskeyDeviceIfRemoved(7, 1);
    expect(isPasskeyDevice()).toBe(false);
  });
});

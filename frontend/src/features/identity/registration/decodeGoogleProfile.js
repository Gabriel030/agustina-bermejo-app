export function decodeGoogleProfile(idToken) {
  try {
    const payload = idToken.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
    const bytes = Uint8Array.from(atob(payload), (char) => char.charCodeAt(0));
    const { name, email } = JSON.parse(new TextDecoder().decode(bytes));
    return email ? { name, email } : null;
  } catch {
    return null;
  }
}

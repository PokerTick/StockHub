const LOCAL_INDONESIAN_PHONE_REGEX = /^8\d{8,11}$/;
const ALLOWED_PHONE_CHARS_REGEX = /^[+\d\s\-().]+$/;

/**
 * Normalizes Indonesian mobile numbers into canonical E.164 (+628xxxxxxxxx).
 * Matches Android AuthValidator rules (9-12 local digits starting with 8).
 * Returns null if the input is not a valid Indonesian mobile number.
 */
export function normalizeIndonesianPhone(raw: string): string | null {
  const trimmed = raw.trim();
  if (!trimmed || !ALLOWED_PHONE_CHARS_REGEX.test(trimmed)) {
    return null;
  }

  let digits = trimmed.replace(/\D/g, '');
  if (digits.startsWith('62')) {
    digits = digits.slice(2);
  } else if (digits.startsWith('0')) {
    digits = digits.slice(1);
  }

  if (!LOCAL_INDONESIAN_PHONE_REGEX.test(digits)) {
    return null;
  }

  return `+62${digits}`;
}

/**
 * Builds a deterministic internal email for phone-only accounts in Supabase Auth,
 * allowing phone + password login without requiring paid SMS OTP providers.
 */
export function phoneToAuthEmail(normalizedE164Phone: string): string {
  const digits = normalizedE164Phone.replace(/\D/g, '');
  return `${digits}@phone.stockhub.app`;
}

export function isEmailIdentifier(value: string): boolean {
  return value.includes('@');
}

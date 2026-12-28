import {
  isEmailIdentifier,
  normalizeIndonesianPhone,
  phoneToAuthEmail,
} from '../src/common/utils/phone.util';

describe('phone.util', () => {
  it('normalizes valid Indonesian mobile formats into E.164 (+628...)', () => {
    expect(normalizeIndonesianPhone('081234567890')).toBe('+6281234567890');
    expect(normalizeIndonesianPhone('81234567890')).toBe('+6281234567890');
    expect(normalizeIndonesianPhone('+62 812-3456-7890')).toBe('+6281234567890');
    expect(normalizeIndonesianPhone('6281234567890')).toBe('+6281234567890');
    expect(normalizeIndonesianPhone('0812345678')).toBe('+62812345678');
  });

  it('rejects invalid phone numbers', () => {
    expect(normalizeIndonesianPhone('')).toBeNull();
    expect(normalizeIndonesianPhone('07123456789')).toBeNull();
    expect(normalizeIndonesianPhone('081234567')).toBeNull();
    expect(normalizeIndonesianPhone('08123456789012')).toBeNull();
    expect(normalizeIndonesianPhone('0812abc45678')).toBeNull();
  });

  it('generates deterministic synthetic Supabase auth email from E.164 phone', () => {
    expect(phoneToAuthEmail('+6281234567890')).toBe(
      '6281234567890@phone.stockhub.app',
    );
  });

  it('detects email vs phone identifiers', () => {
    expect(isEmailIdentifier('budi@umkm.id')).toBe(true);
    expect(isEmailIdentifier('081234567890')).toBe(false);
  });
});

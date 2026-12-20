import { Transform } from 'class-transformer';
import {
  Equals,
  IsBoolean,
  IsEmail,
  IsOptional,
  IsString,
  MaxLength,
  MinLength,
} from 'class-validator';

export class RegisterDto {
  @Transform(({ value }) => (typeof value === 'string' ? value.trim() : value))
  @IsString({ message: 'Nama lengkap wajib diisi.' })
  @MinLength(3, { message: 'Nama lengkap minimal 3 karakter.' })
  @MaxLength(100, { message: 'Nama lengkap maksimal 100 karakter.' })
  fullName: string;

  @IsOptional()
  @Transform(({ value }) =>
    typeof value === 'string' ? value.trim().toLowerCase() : value,
  )
  @IsEmail({}, { message: 'Format email tidak valid.' })
  email?: string;

  @IsOptional()
  @Transform(({ value }) => (typeof value === 'string' ? value.trim() : value))
  @IsString({ message: 'Format nomor HP tidak valid.' })
  @MaxLength(20, { message: 'Nomor HP terlalu panjang.' })
  phone?: string;

  @IsString({ message: 'Kata sandi wajib diisi.' })
  @MinLength(8, { message: 'Kata sandi minimal 8 karakter.' })
  @MaxLength(72, { message: 'Kata sandi maksimal 72 karakter.' })
  password: string;

  @IsOptional()
  @Transform(({ value }) => (typeof value === 'string' ? value.trim() : value))
  @IsString({ message: 'Nama usaha tidak valid.' })
  @MinLength(2, { message: 'Nama usaha minimal 2 karakter.' })
  @MaxLength(120, { message: 'Nama usaha maksimal 120 karakter.' })
  businessName?: string;

  @IsBoolean({ message: 'Persetujuan Kebijakan Privasi (UU PDP) wajib diisi.' })
  @Equals(true, {
    message: 'Anda harus menyetujui Kebijakan Privasi (UU PDP) untuk mendaftar.',
  })
  pdpConsent: boolean;
}

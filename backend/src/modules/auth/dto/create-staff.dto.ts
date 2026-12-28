import { Transform } from 'class-transformer';
import {
  IsEmail,
  IsOptional,
  IsString,
  MaxLength,
  MinLength,
} from 'class-validator';

export class CreateStaffDto {
  @Transform(({ value }) => (typeof value === 'string' ? value.trim() : value))
  @IsString({ message: 'Nama lengkap staf wajib diisi.' })
  @MinLength(3, { message: 'Nama lengkap staf minimal 3 karakter.' })
  @MaxLength(100, { message: 'Nama lengkap staf maksimal 100 karakter.' })
  fullName: string;

  @IsOptional()
  @Transform(({ value }) =>
    typeof value === 'string' ? value.trim().toLowerCase() : value,
  )
  @IsEmail({}, { message: 'Format email staf tidak valid.' })
  email?: string;

  @IsOptional()
  @Transform(({ value }) => (typeof value === 'string' ? value.trim() : value))
  @IsString({ message: 'Format nomor HP staf tidak valid.' })
  @MaxLength(20, { message: 'Nomor HP staf terlalu panjang.' })
  phone?: string;

  @IsString({ message: 'Kata sandi sementara wajib diisi.' })
  @MinLength(8, { message: 'Kata sandi sementara minimal 8 karakter.' })
  @MaxLength(72, { message: 'Kata sandi sementara maksimal 72 karakter.' })
  tempPassword: string;
}

import { Transform } from 'class-transformer';
import {
  IsOptional,
  IsString,
  IsUrl,
  MaxLength,
  MinLength,
} from 'class-validator';

export class UpdateProfileDto {
  @IsOptional()
  @Transform(({ value }) => (typeof value === 'string' ? value.trim() : value))
  @IsString({ message: 'Nama lengkap tidak valid.' })
  @MinLength(3, { message: 'Nama lengkap minimal 3 karakter.' })
  @MaxLength(100, { message: 'Nama lengkap maksimal 100 karakter.' })
  fullName?: string;

  @IsOptional()
  @Transform(({ value }) => (typeof value === 'string' ? value.trim() : value))
  @IsString({ message: 'Nama usaha tidak valid.' })
  @MinLength(2, { message: 'Nama usaha minimal 2 karakter.' })
  @MaxLength(120, { message: 'Nama usaha maksimal 120 karakter.' })
  businessName?: string;

  @IsOptional()
  @IsUrl(
    { protocols: ['https'], require_protocol: true },
    { message: 'URL avatar harus berupa tautan HTTPS yang valid.' },
  )
  @MaxLength(500, { message: 'URL avatar terlalu panjang.' })
  avatarUrl?: string;

  @IsOptional()
  @IsString({ message: 'Token notifikasi tidak valid.' })
  @MaxLength(512, { message: 'Token notifikasi terlalu panjang.' })
  fcmToken?: string;
}

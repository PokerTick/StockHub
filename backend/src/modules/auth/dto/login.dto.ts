import { Transform } from 'class-transformer';
import { IsNotEmpty, IsOptional, IsString } from 'class-validator';

export class LoginDto {
  @IsOptional()
  @Transform(({ value }) => (typeof value === 'string' ? value.trim() : value))
  @IsString()
  @IsNotEmpty({ message: 'Nomor HP atau email wajib diisi.' })
  identifier?: string;

  @IsOptional()
  @Transform(({ value }) => (typeof value === 'string' ? value.trim() : value))
  @IsString()
  @IsNotEmpty({ message: 'Nomor HP wajib diisi.' })
  phone?: string;

  @IsOptional()
  @Transform(({ value }) => (typeof value === 'string' ? value.trim() : value))
  @IsString()
  @IsNotEmpty({ message: 'Email wajib diisi.' })
  email?: string;

  @IsString({ message: 'Kata sandi wajib diisi.' })
  @IsNotEmpty({ message: 'Kata sandi wajib diisi.' })
  password: string;
}

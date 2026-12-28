import { Transform } from 'class-transformer';
import { IsBoolean, IsEnum, IsOptional, IsUUID } from 'class-validator';

export enum ExpiryLevelFilter {
  DANGER = 'DANGER',
  WARNING = 'WARNING',
  SAFE = 'SAFE',
}

const EXPIRY_LEVEL_ALIASES: Record<string, ExpiryLevelFilter> = {
  danger: ExpiryLevelFilter.DANGER,
  merah: ExpiryLevelFilter.DANGER,
  expired: ExpiryLevelFilter.DANGER,
  warning: ExpiryLevelFilter.WARNING,
  kuning: ExpiryLevelFilter.WARNING,
  safe: ExpiryLevelFilter.SAFE,
  hijau: ExpiryLevelFilter.SAFE,
  aman: ExpiryLevelFilter.SAFE,
};

export class ListBatchesQueryDto {
  @IsOptional()
  @IsUUID('4', { message: 'ID produk tidak valid.' })
  productId?: string;

  @IsOptional()
  @Transform(({ value }) => {
    if (typeof value !== 'string') return value;
    const key = value.trim().toLowerCase();
    return EXPIRY_LEVEL_ALIASES[key] ?? value.trim().toUpperCase();
  })
  @IsEnum(ExpiryLevelFilter, {
    message: 'Level kedaluwarsa harus salah satu dari: DANGER, WARNING, atau SAFE.',
  })
  expiryLevel?: ExpiryLevelFilter;

  @IsOptional()
  @Transform(({ value }) => value === true || value === 'true')
  @IsBoolean()
  includeEmpty?: boolean;
}

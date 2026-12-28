import { Transform } from 'class-transformer';
import { IsEnum, IsOptional, IsString, MaxLength } from 'class-validator';

export enum StockStatusFilter {
  OUT = 'OUT',
  LOW = 'LOW',
  SAFE = 'SAFE',
}

const STATUS_ALIASES: Record<string, StockStatusFilter> = {
  out: StockStatusFilter.OUT,
  habis: StockStatusFilter.OUT,
  low: StockStatusFilter.LOW,
  menipis: StockStatusFilter.LOW,
  safe: StockStatusFilter.SAFE,
  aman: StockStatusFilter.SAFE,
};

export class ListProductsQueryDto {
  @IsOptional()
  @Transform(({ value }) => (typeof value === 'string' ? value.trim() : value))
  @IsString()
  @MaxLength(100)
  search?: string;

  @IsOptional()
  @Transform(({ value }) => (typeof value === 'string' ? value.trim() : value))
  @IsString()
  @MaxLength(80)
  category?: string;

  @IsOptional()
  @Transform(({ value }) => (typeof value === 'string' ? value.trim() : value))
  @IsString()
  @MaxLength(120)
  supplier?: string;

  @IsOptional()
  @Transform(({ value }) => {
    if (typeof value !== 'string') return value;
    const key = value.trim().toLowerCase();
    return STATUS_ALIASES[key] ?? value.trim().toUpperCase();
  })
  @IsEnum(StockStatusFilter, {
    message: 'Status stok harus salah satu dari: OUT, LOW, atau SAFE.',
  })
  status?: StockStatusFilter;
}

import { Transform } from 'class-transformer';
import { IsDateString, IsEnum, IsOptional } from 'class-validator';

export enum ExportType {
  STOCK = 'stock',
  TRANSACTIONS = 'transactions',
}

export class ExportCsvQueryDto {
  @Transform(({ value }) =>
    typeof value === 'string' ? value.trim().toLowerCase() : value,
  )
  @IsEnum(ExportType, {
    message: 'Tipe ekspor harus stock atau transactions.',
  })
  type: ExportType;

  @IsOptional()
  @IsDateString({}, { message: 'Format tanggal from tidak valid (YYYY-MM-DD).' })
  from?: string;

  @IsOptional()
  @IsDateString({}, { message: 'Format tanggal to tidak valid (YYYY-MM-DD).' })
  to?: string;
}

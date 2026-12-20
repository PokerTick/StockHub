import { Transform, Type } from 'class-transformer';
import {
  IsDateString,
  IsInt,
  IsOptional,
  IsString,
  IsUUID,
  MaxLength,
  Min,
} from 'class-validator';

export class InventoryRestockDto {
  @IsUUID('4', { message: 'ID produk tidak valid.' })
  productId: string;

  @Type(() => Number)
  @IsInt({ message: 'Jumlah restok harus berupa bilangan bulat.' })
  @Min(1, { message: 'Jumlah restok minimal 1.' })
  quantity: number;

  @IsOptional()
  @IsDateString({}, { message: 'Format tanggal kedaluwarsa tidak valid (YYYY-MM-DD).' })
  expiryDate?: string;

  @IsOptional()
  @Transform(({ value }) => (typeof value === 'string' ? value.trim() : value))
  @IsString({ message: 'Kode batch tidak valid.' })
  @MaxLength(64, { message: 'Kode batch maksimal 64 karakter.' })
  batchCode?: string;
}

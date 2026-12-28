import { Transform, Type } from 'class-transformer';
import {
  IsInt,
  IsOptional,
  IsString,
  IsUUID,
  MaxLength,
  Min,
} from 'class-validator';

export class CreateSaleDto {
  @IsUUID('4', { message: 'ID produk tidak valid.' })
  productId: string;

  @Type(() => Number)
  @IsInt({ message: 'Jumlah penjualan harus berupa bilangan bulat.' })
  @Min(1, { message: 'Jumlah penjualan minimal 1.' })
  quantity: number;

  @IsOptional()
  @Transform(({ value }) => (typeof value === 'string' ? value.trim() : value))
  @IsString({ message: 'Catatan penjualan tidak valid.' })
  @MaxLength(300, { message: 'Catatan maksimal 300 karakter.' })
  note?: string;
}

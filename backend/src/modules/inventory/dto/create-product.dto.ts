import { Transform, Type } from 'class-transformer';
import {
  IsDateString,
  IsInt,
  IsNumber,
  IsOptional,
  IsString,
  IsUrl,
  MaxLength,
  Min,
  MinLength,
} from 'class-validator';

export class CreateProductDto {
  @Transform(({ value }) => (typeof value === 'string' ? value.trim() : value))
  @IsString({ message: 'Nama produk wajib diisi.' })
  @MinLength(2, { message: 'Nama produk minimal 2 karakter.' })
  @MaxLength(150, { message: 'Nama produk maksimal 150 karakter.' })
  name: string;

  @IsOptional()
  @Transform(({ value }) => (typeof value === 'string' ? value.trim() : value))
  @IsString({ message: 'Deskripsi produk tidak valid.' })
  @MaxLength(500, { message: 'Deskripsi produk maksimal 500 karakter.' })
  description?: string;

  @IsOptional()
  @Transform(({ value }) => (typeof value === 'string' ? value.trim() : value))
  @IsString({ message: 'Kategori produk tidak valid.' })
  @MaxLength(80, { message: 'Kategori produk maksimal 80 karakter.' })
  category?: string;

  @IsOptional()
  @Transform(({ value }) => (typeof value === 'string' ? value.trim() : value))
  @IsString({ message: 'Nama pemasok tidak valid.' })
  @MaxLength(120, { message: 'Nama pemasok maksimal 120 karakter.' })
  supplierName?: string;

  @Type(() => Number)
  @IsNumber({ maxDecimalPlaces: 2 }, { message: 'Harga beli harus berupa angka.' })
  @Min(0, { message: 'Harga beli tidak boleh negatif.' })
  buyPrice: number;

  @Type(() => Number)
  @IsNumber({ maxDecimalPlaces: 2 }, { message: 'Harga jual harus berupa angka.' })
  @Min(0, { message: 'Harga jual tidak boleh negatif.' })
  sellPrice: number;

  @IsOptional()
  @Type(() => Number)
  @IsInt({ message: 'Batas stok minimum harus berupa bilangan bulat.' })
  @Min(0, { message: 'Batas stok minimum tidak boleh negatif.' })
  lowStockThreshold?: number;

  @IsOptional()
  @IsUrl(
    { protocols: ['https'], require_protocol: true },
    { message: 'URL gambar produk harus berupa tautan HTTPS yang valid.' },
  )
  @MaxLength(500, { message: 'URL gambar terlalu panjang.' })
  imageUrl?: string;

  @IsOptional()
  @Type(() => Number)
  @IsInt({ message: 'Stok awal harus berupa bilangan bulat.' })
  @Min(0, { message: 'Stok awal tidak boleh negatif.' })
  initialStock?: number;

  @IsOptional()
  @IsDateString({}, { message: 'Format tanggal kedaluwarsa tidak valid (YYYY-MM-DD).' })
  initialExpiryDate?: string;

  @IsOptional()
  @Transform(({ value }) => (typeof value === 'string' ? value.trim() : value))
  @IsString({ message: 'Kode batch tidak valid.' })
  @MaxLength(64, { message: 'Kode batch maksimal 64 karakter.' })
  initialBatchCode?: string;
}

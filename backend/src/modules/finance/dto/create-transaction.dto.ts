import { TransactionType } from '@prisma/client';
import { Transform, Type } from 'class-transformer';
import {
  IsDateString,
  IsEnum,
  IsNumber,
  IsOptional,
  IsString,
  MaxLength,
  Min,
  MinLength,
} from 'class-validator';

export class CreateTransactionDto {
  @Transform(({ value }) =>
    typeof value === 'string' ? value.trim().toUpperCase() : value,
  )
  @IsEnum(TransactionType, {
    message: 'Tipe transaksi harus INCOME atau EXPENSE.',
  })
  type: TransactionType;

  @Transform(({ value }) => (typeof value === 'string' ? value.trim() : value))
  @IsString({ message: 'Kategori transaksi wajib diisi.' })
  @MinLength(2, { message: 'Kategori minimal 2 karakter.' })
  @MaxLength(80, { message: 'Kategori maksimal 80 karakter.' })
  category: string;

  @Type(() => Number)
  @IsNumber({ maxDecimalPlaces: 2 }, { message: 'Nominal harus berupa angka.' })
  @Min(1, { message: 'Nominal transaksi harus lebih dari 0.' })
  amount: number;

  @IsOptional()
  @IsDateString({}, { message: 'Format tanggal transaksi tidak valid.' })
  date?: string;

  @IsOptional()
  @IsDateString({}, { message: 'Format tanggal transaksi tidak valid.' })
  transactionDate?: string;

  @IsOptional()
  @Transform(({ value }) => (typeof value === 'string' ? value.trim() : value))
  @IsString({ message: 'Catatan transaksi tidak valid.' })
  @MaxLength(300, { message: 'Catatan maksimal 300 karakter.' })
  note?: string;
}

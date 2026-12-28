import { Type } from 'class-transformer';
import { IsEnum, IsInt, IsOptional, Min } from 'class-validator';

export enum BatchAdjustmentReason {
  ADJUSTMENT = 'ADJUSTMENT',
  EXPIRED = 'EXPIRED',
}

export class AdjustBatchDto {
  @Type(() => Number)
  @IsInt({ message: 'Sisa stok batch harus berupa bilangan bulat.' })
  @Min(0, { message: 'Sisa stok batch tidak boleh negatif.' })
  newQtyRemaining: number;

  @IsOptional()
  @IsEnum(BatchAdjustmentReason, {
    message: 'Alasan penyesuaian harus ADJUSTMENT atau EXPIRED.',
  })
  reason?: BatchAdjustmentReason;
}

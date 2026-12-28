import { MovementType } from '@prisma/client';
import { Transform, Type } from 'class-transformer';
import { IsEnum, IsInt, IsOptional, IsUUID, Max, Min } from 'class-validator';

export class ListMovementsQueryDto {
  @IsOptional()
  @IsUUID('4', { message: 'ID produk tidak valid.' })
  productId?: string;

  @IsOptional()
  @Transform(({ value }) =>
    typeof value === 'string' ? value.trim().toUpperCase() : value,
  )
  @IsEnum(MovementType, {
    message: 'Tipe pergerakan stok harus RESTOCK, SALE, ADJUSTMENT, atau EXPIRED.',
  })
  type?: MovementType;

  @IsOptional()
  @Type(() => Number)
  @IsInt()
  @Min(1)
  @Max(100)
  limit?: number;
}

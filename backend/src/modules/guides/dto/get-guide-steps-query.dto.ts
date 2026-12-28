import { BusinessType } from '@prisma/client';
import { Transform } from 'class-transformer';
import { IsEnum, IsOptional } from 'class-validator';

const BUSINESS_TYPE_ALIASES: Record<string, BusinessType> = {
  food: BusinessType.FOOD,
  kuliner: BusinessType.FOOD,
  makanan: BusinessType.FOOD,
  grocery: BusinessType.GROCERY,
  retail: BusinessType.GROCERY,
  kelontong: BusinessType.GROCERY,
  sembako: BusinessType.GROCERY,
  fashion: BusinessType.FASHION,
  service: BusinessType.SERVICE,
  jasa: BusinessType.SERVICE,
  other: BusinessType.OTHER,
  lainnya: BusinessType.OTHER,
};

export class GetGuideStepsQueryDto {
  @IsOptional()
  @Transform(({ value }) => {
    if (typeof value !== 'string') return value;
    const key = value.trim().toLowerCase();
    return BUSINESS_TYPE_ALIASES[key] ?? value.trim().toUpperCase();
  })
  @IsEnum(BusinessType, {
    message: 'Jenis usaha tidak valid.',
  })
  businessType?: BusinessType;
}

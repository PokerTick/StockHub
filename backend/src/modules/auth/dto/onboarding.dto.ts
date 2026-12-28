import { BusinessType } from '@prisma/client';
import { Transform } from 'class-transformer';
import {
  IsBoolean,
  IsEnum,
  IsOptional,
  IsString,
  MaxLength,
  MinLength,
} from 'class-validator';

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

export class OnboardingDto {
  @IsBoolean({ message: 'Status kepemilikan usaha wajib diisi.' })
  hasExistingBusiness: boolean;

  @Transform(({ value }) => {
    if (typeof value !== 'string') return value;
    const normalized = value.trim().toLowerCase();
    return BUSINESS_TYPE_ALIASES[normalized] ?? value.trim().toUpperCase();
  })
  @IsEnum(BusinessType, {
    message:
      'Jenis usaha tidak valid. Pilih salah satu: FOOD, GROCERY, FASHION, SERVICE, atau OTHER.',
  })
  businessType: BusinessType;

  @IsOptional()
  @Transform(({ value }) => (typeof value === 'string' ? value.trim() : value))
  @IsString({ message: 'Nama usaha tidak valid.' })
  @MinLength(2, { message: 'Nama usaha minimal 2 karakter.' })
  @MaxLength(120, { message: 'Nama usaha maksimal 120 karakter.' })
  businessName?: string;
}

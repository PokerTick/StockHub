import { GuideItemType, GuideStatus } from '@prisma/client';
import { Transform } from 'class-transformer';
import { IsEnum, IsNotEmpty, IsString, MaxLength } from 'class-validator';

export class UpdateGuideProgressDto {
  @Transform(({ value }) =>
    typeof value === 'string' ? value.trim().toUpperCase() : value,
  )
  @IsEnum(GuideItemType, {
    message: 'itemType harus STEP atau ARTICLE.',
  })
  itemType: GuideItemType;

  @Transform(({ value }) => (typeof value === 'string' ? value.trim() : value))
  @IsString({ message: 'itemKey wajib diisi.' })
  @IsNotEmpty({ message: 'itemKey wajib diisi.' })
  @MaxLength(64)
  itemKey: string;

  @Transform(({ value }) =>
    typeof value === 'string' ? value.trim().toUpperCase() : value,
  )
  @IsEnum(GuideStatus, {
    message: 'Status harus salah satu dari: BELUM, SEDANG, atau SELESAI.',
  })
  status: GuideStatus;
}

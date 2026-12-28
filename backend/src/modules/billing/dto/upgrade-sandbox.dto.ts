import { Transform } from 'class-transformer';
import { IsEnum, IsOptional } from 'class-validator';

export enum BillingPlan {
  PREMIUM_MONTHLY = 'PREMIUM_MONTHLY',
  PREMIUM_YEARLY = 'PREMIUM_YEARLY',
}

export class UpgradeSandboxDto {
  @IsOptional()
  @Transform(({ value }) =>
    typeof value === 'string' ? value.trim().toUpperCase() : value,
  )
  @IsEnum(BillingPlan, {
    message: 'Paket harus PREMIUM_MONTHLY atau PREMIUM_YEARLY.',
  })
  plan?: BillingPlan;
}

import { Transform } from 'class-transformer';
import { IsEnum, IsOptional } from 'class-validator';

export enum AnalyticsPeriod {
  WEEKLY = 'weekly',
  MONTHLY = 'monthly',
}

export class AnalyticsOverviewQueryDto {
  @IsOptional()
  @Transform(({ value }) =>
    typeof value === 'string' ? value.trim().toLowerCase() : value,
  )
  @IsEnum(AnalyticsPeriod, {
    message: 'Periode analitik harus weekly atau monthly.',
  })
  period?: AnalyticsPeriod;
}

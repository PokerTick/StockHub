import { Type } from 'class-transformer';
import { IsInt, IsOptional, Max, Min } from 'class-validator';

export class AnalyticsForecastQueryDto {
  @IsOptional()
  @Type(() => Number)
  @IsInt({ message: 'windowWeeks harus berupa bilangan bulat (4–8).' })
  @Min(4, { message: 'windowWeeks minimal 4 minggu.' })
  @Max(8, { message: 'windowWeeks maksimal 8 minggu.' })
  windowWeeks?: number;
}

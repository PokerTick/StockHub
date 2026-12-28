import { Controller, Get, Query } from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import { UserRole } from '@prisma/client';
import { CurrentUser } from '../../common/decorators/current-user.decorator';
import { ResponseMessage } from '../../common/decorators/response-message.decorator';
import { Roles } from '../../common/decorators/roles.decorator';
import { AuthUser } from '../../common/interfaces/auth-user.interface';
import { AnalyticsService } from './analytics.service';
import { AnalyticsForecastQueryDto } from './dto/analytics-forecast-query.dto';
import { AnalyticsOverviewQueryDto } from './dto/analytics-overview-query.dto';

@ApiTags('Analytics & Forecasting')
@ApiBearerAuth('bearer')
@Roles(UserRole.OWNER)
@Controller('analytics')
export class AnalyticsController {
  constructor(private readonly analyticsService: AnalyticsService) {}

  @Get('overview')
  @ResponseMessage('Ringkasan analitik berhasil dimuat')
  getOverview(
    @CurrentUser() user: AuthUser,
    @Query() query: AnalyticsOverviewQueryDto,
  ) {
    return this.analyticsService.getOverview(user, query);
  }

  @Get('forecast')
  @ResponseMessage('Perkiraan stok berhasil dimuat')
  getForecast(
    @CurrentUser() user: AuthUser,
    @Query() query: AnalyticsForecastQueryDto,
  ) {
    return this.analyticsService.getForecast(user, query);
  }
}

import { Controller, Get } from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import { CurrentUser } from '../../common/decorators/current-user.decorator';
import { ResponseMessage } from '../../common/decorators/response-message.decorator';
import { AuthUser } from '../../common/interfaces/auth-user.interface';
import { AlertsService } from './alerts.service';

@ApiTags('Alerts')
@ApiBearerAuth('bearer')
@Controller('alerts')
export class AlertsController {
  constructor(private readonly alertsService: AlertsService) {}

  @Get('summary')
  @ResponseMessage('Ringkasan notifikasi stok berhasil dimuat')
  getSummary(@CurrentUser() user: AuthUser) {
    return this.alertsService.getSummary(user);
  }
}

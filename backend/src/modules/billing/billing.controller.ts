import { Body, Controller, Get, HttpCode, HttpStatus, Post } from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import { UserRole } from '@prisma/client';
import { CurrentUser } from '../../common/decorators/current-user.decorator';
import { ResponseMessage } from '../../common/decorators/response-message.decorator';
import { Roles } from '../../common/decorators/roles.decorator';
import { AuthUser } from '../../common/interfaces/auth-user.interface';
import { BillingService } from './billing.service';
import { UpgradeSandboxDto } from './dto/upgrade-sandbox.dto';

@ApiTags('Billing & Subscription')
@ApiBearerAuth('bearer')
@Controller('billing')
export class BillingController {
  constructor(private readonly billingService: BillingService) {}

  @Get('status')
  @ResponseMessage('Status langganan berhasil dimuat')
  getStatus(@CurrentUser() user: AuthUser) {
    return this.billingService.getStatus(user);
  }

  @Post('upgrade-sandbox')
  @Roles(UserRole.OWNER)
  @HttpCode(HttpStatus.OK)
  @ResponseMessage('Upgrade ke akun Premium (Sandbox) berhasil')
  upgradeSandbox(
    @CurrentUser() user: AuthUser,
    @Body() dto: UpgradeSandboxDto,
  ) {
    return this.billingService.upgradeSandbox(user, dto);
  }
}

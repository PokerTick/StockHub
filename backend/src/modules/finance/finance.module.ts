import { Module } from '@nestjs/common';
import { FreemiumTierGuard } from '../../common/guards/freemium-tier.guard';
import { FinanceController } from './finance.controller';
import { FinanceService } from './finance.service';

@Module({
  controllers: [FinanceController],
  providers: [FinanceService, FreemiumTierGuard],
  exports: [FinanceService],
})
export class FinanceModule {}

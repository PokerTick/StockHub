import { Module } from '@nestjs/common';
import { FreemiumTierGuard } from '../../common/guards/freemium-tier.guard';
import { InventoryController } from './inventory.controller';
import { InventoryService } from './inventory.service';
import { ProductsController } from './products.controller';
import { SalesController } from './sales.controller';

@Module({
  controllers: [ProductsController, InventoryController, SalesController],
  providers: [InventoryService, FreemiumTierGuard],
  exports: [InventoryService],
})
export class InventoryModule {}

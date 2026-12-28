import {
  Body,
  Controller,
  HttpCode,
  HttpStatus,
  Post,
  UseGuards,
} from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import { CurrentUser } from '../../common/decorators/current-user.decorator';
import { ResponseMessage } from '../../common/decorators/response-message.decorator';
import { FreemiumTierGuard } from '../../common/guards/freemium-tier.guard';
import { AuthUser } from '../../common/interfaces/auth-user.interface';
import { CreateSaleDto } from './dto/create-sale.dto';
import { InventoryService } from './inventory.service';

@ApiTags('Sales (FIFO)')
@ApiBearerAuth('bearer')
@Controller('sales')
export class SalesController {
  constructor(private readonly inventoryService: InventoryService) {}

  @Post()
  @UseGuards(FreemiumTierGuard)
  @HttpCode(HttpStatus.CREATED)
  @ResponseMessage('Penjualan tercatat dan stok dikurangi otomatis (FIFO)')
  recordSale(
    @CurrentUser() user: AuthUser,
    @Body() dto: CreateSaleDto,
  ) {
    return this.inventoryService.recordSale(user, dto);
  }
}

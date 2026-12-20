import {
  Body,
  Controller,
  Get,
  HttpCode,
  HttpStatus,
  Param,
  ParseUUIDPipe,
  Patch,
  Post,
  Query,
} from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import { UserRole } from '@prisma/client';
import { CurrentUser } from '../../common/decorators/current-user.decorator';
import { ResponseMessage } from '../../common/decorators/response-message.decorator';
import { Roles } from '../../common/decorators/roles.decorator';
import { AuthUser } from '../../common/interfaces/auth-user.interface';
import { AdjustBatchDto } from './dto/adjust-batch.dto';
import { InventoryRestockDto } from './dto/inventory-restock.dto';
import { ListBatchesQueryDto } from './dto/list-batches-query.dto';
import { ListMovementsQueryDto } from './dto/list-movements-query.dto';
import { InventoryService } from './inventory.service';

@ApiTags('Inventory & FIFO Batches')
@ApiBearerAuth('bearer')
@Controller('inventory')
export class InventoryController {
  constructor(private readonly inventoryService: InventoryService) {}

  @Post('restock')
  @HttpCode(HttpStatus.CREATED)
  @ResponseMessage('Stok batch berhasil ditambahkan')
  restock(
    @CurrentUser() user: AuthUser,
    @Body() dto: InventoryRestockDto,
  ) {
    return this.inventoryService.restockProduct(user, dto.productId, {
      quantity: dto.quantity,
      expiryDate: dto.expiryDate,
      batchCode: dto.batchCode,
    });
  }

  @Get('batches')
  @ResponseMessage('Daftar batch persediaan berhasil dimuat')
  listAllBatches(
    @CurrentUser() user: AuthUser,
    @Query() query: ListBatchesQueryDto,
  ) {
    return this.inventoryService.listAllBatches(user, query);
  }

  @Patch('batches/:batchId/adjust')
  @Roles(UserRole.OWNER)
  @ResponseMessage('Stok batch berhasil disesuaikan')
  adjustBatch(
    @CurrentUser() user: AuthUser,
    @Param('batchId', new ParseUUIDPipe()) batchId: string,
    @Body() dto: AdjustBatchDto,
  ) {
    return this.inventoryService.adjustBatch(user, batchId, dto);
  }

  @Get('movements')
  @ResponseMessage('Riwayat pergerakan stok berhasil dimuat')
  listMovements(
    @CurrentUser() user: AuthUser,
    @Query() query: ListMovementsQueryDto,
  ) {
    return this.inventoryService.listMovements(user, query);
  }
}

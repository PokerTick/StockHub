import {
  Body,
  Controller,
  Delete,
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
import { CreateProductDto } from './dto/create-product.dto';
import { ListProductsQueryDto } from './dto/list-products-query.dto';
import { RestockProductDto } from './dto/restock-product.dto';
import { UpdateProductDto } from './dto/update-product.dto';
import { InventoryService } from './inventory.service';

@ApiTags('Products & Stock')
@ApiBearerAuth('bearer')
@Controller('products')
export class ProductsController {
  constructor(private readonly inventoryService: InventoryService) {}

  @Get()
  @ResponseMessage('Daftar produk berhasil dimuat')
  listProducts(
    @CurrentUser() user: AuthUser,
    @Query() query: ListProductsQueryDto,
  ) {
    return this.inventoryService.listProducts(user, query);
  }

  @Get(':id')
  @ResponseMessage('Detail produk berhasil dimuat')
  getProduct(
    @CurrentUser() user: AuthUser,
    @Param('id', new ParseUUIDPipe()) productId: string,
  ) {
    return this.inventoryService.getProduct(user, productId);
  }

  @Post()
  @Roles(UserRole.OWNER)
  @HttpCode(HttpStatus.CREATED)
  @ResponseMessage('Produk berhasil ditambahkan')
  createProduct(
    @CurrentUser() user: AuthUser,
    @Body() dto: CreateProductDto,
  ) {
    return this.inventoryService.createProduct(user, dto);
  }

  @Patch(':id')
  @Roles(UserRole.OWNER)
  @ResponseMessage('Produk berhasil diperbarui')
  updateProduct(
    @CurrentUser() user: AuthUser,
    @Param('id', new ParseUUIDPipe()) productId: string,
    @Body() dto: UpdateProductDto,
  ) {
    return this.inventoryService.updateProduct(user, productId, dto);
  }

  @Delete(':id')
  @Roles(UserRole.OWNER)
  @ResponseMessage('Produk berhasil dihapus')
  deleteProduct(
    @CurrentUser() user: AuthUser,
    @Param('id', new ParseUUIDPipe()) productId: string,
  ) {
    return this.inventoryService.softDeleteProduct(user, productId);
  }

  @Post(':id/restock')
  @HttpCode(HttpStatus.CREATED)
  @ResponseMessage('Stok berhasil ditambahkan')
  restockProduct(
    @CurrentUser() user: AuthUser,
    @Param('id', new ParseUUIDPipe()) productId: string,
    @Body() dto: RestockProductDto,
  ) {
    return this.inventoryService.restockProduct(user, productId, dto);
  }

  @Get(':id/batches')
  @ResponseMessage('Daftar batch produk berhasil dimuat')
  listBatches(
    @CurrentUser() user: AuthUser,
    @Param('id', new ParseUUIDPipe()) productId: string,
  ) {
    return this.inventoryService.listProductBatches(user, productId);
  }
}

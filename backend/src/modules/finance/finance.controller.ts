import {
  Body,
  Controller,
  Delete,
  Get,
  HttpCode,
  HttpStatus,
  Param,
  ParseUUIDPipe,
  Post,
  Query,
  UseGuards,
} from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import { UserRole } from '@prisma/client';
import { CurrentUser } from '../../common/decorators/current-user.decorator';
import { ResponseMessage } from '../../common/decorators/response-message.decorator';
import { Roles } from '../../common/decorators/roles.decorator';
import { FreemiumTierGuard } from '../../common/guards/freemium-tier.guard';
import { AuthUser } from '../../common/interfaces/auth-user.interface';
import { CreateTransactionDto } from './dto/create-transaction.dto';
import { ListTransactionsQueryDto } from './dto/list-transactions-query.dto';
import { FinanceService } from './finance.service';

@ApiTags('Finance')
@ApiBearerAuth('bearer')
@Controller('transactions')
export class FinanceController {
  constructor(private readonly financeService: FinanceService) {}

  @Get()
  @Roles(UserRole.OWNER)
  @ResponseMessage('Ringkasan keuangan berhasil dimuat')
  listTransactions(
    @CurrentUser() user: AuthUser,
    @Query() query: ListTransactionsQueryDto,
  ) {
    return this.financeService.listTransactions(user, query);
  }

  @Post()
  @UseGuards(FreemiumTierGuard)
  @HttpCode(HttpStatus.CREATED)
  @ResponseMessage('Transaksi berhasil dicatat')
  createTransaction(
    @CurrentUser() user: AuthUser,
    @Body() dto: CreateTransactionDto,
  ) {
    return this.financeService.createTransaction(user, dto);
  }

  @Delete(':id')
  @Roles(UserRole.OWNER)
  @ResponseMessage('Transaksi berhasil dihapus')
  deleteTransaction(
    @CurrentUser() user: AuthUser,
    @Param('id', new ParseUUIDPipe()) transactionId: string,
  ) {
    return this.financeService.deleteTransaction(user, transactionId);
  }
}

import { HttpStatus, Injectable } from '@nestjs/common';
import {
  BusinessTier,
  Prisma,
  Transaction,
  TransactionType,
  UserRole,
} from '@prisma/client';
import { AppException } from '../../common/exceptions/app.exception';
import { AuthUser } from '../../common/interfaces/auth-user.interface';
import { PrismaService } from '../../prisma/prisma.service';
import { CreateTransactionDto } from './dto/create-transaction.dto';
import {
  FinancePeriod,
  ListTransactionsQueryDto,
} from './dto/list-transactions-query.dto';

const JAKARTA_OFFSET_MS = 7 * 60 * 60 * 1000;
const MS_PER_DAY = 24 * 60 * 60 * 1000;
const FREE_RETENTION_MONTHS = 5;

const ALLOWED_STAFF_EXPENSE_KEYWORDS = [
  'shift',
  'kas kecil',
  'operasional harian',
  'kemasan',
  'plastik',
];

interface AggregateRow {
  total_income: string | number | null;
  total_expense: string | number | null;
}

type TransactionWithCreator = Transaction & {
  creator?: { id: string; fullName: string } | null;
};

@Injectable()
export class FinanceService {
  constructor(private readonly prisma: PrismaService) {}

  async listTransactions(
    currentUser: AuthUser,
    query: ListTransactionsQueryDto,
  ) {
    const period = query.period ?? FinancePeriod.MONTHLY;
    const page = query.page ?? 1;
    const limit = query.limit ?? 20;
    const skip = (page - 1) * limit;

    const { startUtc, endUtc, retentionClamped } = this.resolveDateRange(
      currentUser.business.tier,
      period,
      query.startDate,
      query.endDate,
    );

    const where: Prisma.TransactionWhereInput = {
      businessId: currentUser.businessId,
      transactionDate: {
        gte: startUtc,
        lte: endUtc,
      },
      ...(query.type ? { type: query.type } : {}),
      ...(query.category
        ? { category: { equals: query.category, mode: 'insensitive' } }
        : {}),
    };

    const [aggregateRows, items, total] = await Promise.all([
      this.getSqlAggregates(
        currentUser.businessId,
        startUtc,
        endUtc,
        query.type,
        query.category,
      ),
      this.prisma.transaction.findMany({
        where,
        include: {
          creator: {
            select: { id: true, fullName: true },
          },
        },
        orderBy: [{ transactionDate: 'desc' }, { createdAt: 'desc' }],
        skip,
        take: limit,
      }),
      this.prisma.transaction.count({ where }),
    ]);

    const agg = aggregateRows[0];
    const totalIncome = Number(agg?.total_income ?? 0);
    const totalExpense = Number(agg?.total_expense ?? 0);
    const grossProfit = Number((totalIncome - totalExpense).toFixed(2));

    return {
      period: query.startDate || query.endDate ? 'custom' : period,
      range: {
        startDate: startUtc.toISOString(),
        endDate: endUtc.toISOString(),
        retentionClamped,
      },
      totalIncome,
      totalExpense,
      grossProfit,
      pagination: {
        page,
        limit,
        total,
        totalPages: Math.max(1, Math.ceil(total / limit)),
      },
      items: items.map((tx) => this.serializeTransaction(tx)),
    };
  }

  async createTransaction(currentUser: AuthUser, dto: CreateTransactionDto) {
    if (
      currentUser.role === UserRole.STAFF &&
      dto.type === TransactionType.EXPENSE &&
      !this.isAllowedStaffExpenseCategory(dto.category)
    ) {
      throw new AppException(
        HttpStatus.FORBIDDEN,
        'STAFF_EXPENSE_RESTRICTED',
        'Staf hanya dapat mencatat pemasukan atau pengeluaran operasional shift.',
      );
    }

    const rawDate = dto.date ?? dto.transactionDate;
    const transactionDate = rawDate ? new Date(rawDate) : new Date();

    if (Number.isNaN(transactionDate.getTime())) {
      throw new AppException(
        HttpStatus.BAD_REQUEST,
        'INVALID_DATE',
        'Format tanggal transaksi tidak valid.',
      );
    }

    const created = await this.prisma.transaction.create({
      data: {
        businessId: currentUser.businessId,
        createdBy: currentUser.id,
        type: dto.type,
        category: dto.category,
        amount: dto.amount,
        note: dto.note ?? null,
        transactionDate,
        isAutoFromSale: false,
      },
      include: {
        creator: {
          select: { id: true, fullName: true },
        },
      },
    });

    return this.serializeTransaction(created);
  }

  async deleteTransaction(currentUser: AuthUser, transactionId: string) {
    const existing = await this.prisma.transaction.findFirst({
      where: {
        id: transactionId,
        businessId: currentUser.businessId,
      },
    });

    if (!existing) {
      throw new AppException(
        HttpStatus.NOT_FOUND,
        'TRANSACTION_NOT_FOUND',
        'Transaksi tidak ditemukan.',
      );
    }

    if (existing.isAutoFromSale) {
      throw new AppException(
        HttpStatus.CONFLICT,
        'AUTO_SALE_TRANSACTION_LOCKED',
        'Transaksi penjualan otomatis (FIFO) tidak dapat dihapus langsung agar stok tetap sinkron.',
      );
    }

    await this.prisma.transaction.delete({
      where: { id: existing.id },
    });

    return { deletedId: existing.id };
  }

  private async getSqlAggregates(
    businessId: string,
    startUtc: Date,
    endUtc: Date,
    type?: TransactionType,
    category?: string,
  ): Promise<AggregateRow[]> {
    const typeFilter = type
      ? Prisma.sql`AND type = ${type}::"TransactionType"`
      : Prisma.empty;

    const categoryFilter = category
      ? Prisma.sql`AND LOWER(category) = LOWER(${category})`
      : Prisma.empty;

    return this.prisma.$queryRaw<AggregateRow[]>(Prisma.sql`
      SELECT
        COALESCE(SUM(CASE WHEN type = 'INCOME'::"TransactionType" THEN amount ELSE 0 END), 0) AS total_income,
        COALESCE(SUM(CASE WHEN type = 'EXPENSE'::"TransactionType" THEN amount ELSE 0 END), 0) AS total_expense
      FROM transactions
      WHERE business_id = ${businessId}::uuid
        AND transaction_date >= ${startUtc}
        AND transaction_date <= ${endUtc}
        ${typeFilter}
        ${categoryFilter}
    `);
  }

  private resolveDateRange(
    tier: BusinessTier,
    period: FinancePeriod,
    startDate?: string,
    endDate?: string,
  ): { startUtc: Date; endUtc: Date; retentionClamped: boolean } {
    const now = new Date();
    const jakartaNow = new Date(now.getTime() + JAKARTA_OFFSET_MS);
    const startOfTodayJakartaMs = Date.UTC(
      jakartaNow.getUTCFullYear(),
      jakartaNow.getUTCMonth(),
      jakartaNow.getUTCDate(),
      0,
      0,
      0,
      0,
    );
    const endOfTodayJakartaMs = startOfTodayJakartaMs + MS_PER_DAY - 1;

    let startUtc: Date;
    let endUtc: Date;

    if (startDate || endDate) {
      startUtc = startDate
        ? this.parseStartDateJakartaUtc(startDate)
        : new Date(startOfTodayJakartaMs - 29 * MS_PER_DAY - JAKARTA_OFFSET_MS);
      endUtc = endDate
        ? this.parseEndDateJakartaUtc(endDate)
        : new Date(endOfTodayJakartaMs - JAKARTA_OFFSET_MS);
    } else {
      endUtc = new Date(endOfTodayJakartaMs - JAKARTA_OFFSET_MS);
      switch (period) {
        case FinancePeriod.DAILY:
          startUtc = new Date(startOfTodayJakartaMs - JAKARTA_OFFSET_MS);
          break;
        case FinancePeriod.WEEKLY:
          startUtc = new Date(
            startOfTodayJakartaMs - 6 * MS_PER_DAY - JAKARTA_OFFSET_MS,
          );
          break;
        case FinancePeriod.MONTHLY:
        default:
          startUtc = new Date(
            Date.UTC(
              jakartaNow.getUTCFullYear(),
              jakartaNow.getUTCMonth(),
              1,
              0,
              0,
              0,
              0,
            ) - JAKARTA_OFFSET_MS,
          );
          break;
      }
    }

    if (startUtc.getTime() > endUtc.getTime()) {
      throw new AppException(
        HttpStatus.BAD_REQUEST,
        'INVALID_DATE_RANGE',
        'Tanggal mulai tidak boleh lebih besar dari tanggal akhir.',
      );
    }

    let retentionClamped = false;
    if (tier === BusinessTier.FREE) {
      const retentionCutoffUtc = new Date(
        Date.UTC(
          jakartaNow.getUTCFullYear(),
          jakartaNow.getUTCMonth() - FREE_RETENTION_MONTHS,
          jakartaNow.getUTCDate(),
          0,
          0,
          0,
          0,
        ) - JAKARTA_OFFSET_MS,
      );

      if (startUtc.getTime() < retentionCutoffUtc.getTime()) {
        startUtc = retentionCutoffUtc;
        retentionClamped = true;
        if (endUtc.getTime() < startUtc.getTime()) {
          endUtc = startUtc;
        }
      }
    }

    return { startUtc, endUtc, retentionClamped };
  }

  private parseStartDateJakartaUtc(raw: string): Date {
    if (/^\d{4}-\d{2}-\d{2}$/.test(raw)) {
      return new Date(`${raw}T00:00:00.000+07:00`);
    }
    return new Date(raw);
  }

  private parseEndDateJakartaUtc(raw: string): Date {
    if (/^\d{4}-\d{2}-\d{2}$/.test(raw)) {
      return new Date(`${raw}T23:59:59.999+07:00`);
    }
    return new Date(raw);
  }

  private isAllowedStaffExpenseCategory(category: string): boolean {
    const normalized = category.trim().toLowerCase();
    return ALLOWED_STAFF_EXPENSE_KEYWORDS.some((kw) => normalized.includes(kw));
  }

  private serializeTransaction(tx: TransactionWithCreator) {
    return {
      id: tx.id,
      type: tx.type,
      category: tx.category,
      amount: Number(tx.amount),
      note: tx.note,
      transactionDate: tx.transactionDate,
      isAutoFromSale: tx.isAutoFromSale,
      createdBy: tx.creator
        ? { id: tx.creator.id, fullName: tx.creator.fullName }
        : { id: tx.createdBy, fullName: null },
      createdAt: tx.createdAt,
    };
  }
}

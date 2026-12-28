import { Injectable } from '@nestjs/common';
import { Prisma } from '@prisma/client';
import { AuthUser } from '../../common/interfaces/auth-user.interface';
import { PrismaService } from '../../prisma/prisma.service';
import { AnalyticsForecastQueryDto } from './dto/analytics-forecast-query.dto';
import {
  AnalyticsOverviewQueryDto,
  AnalyticsPeriod,
} from './dto/analytics-overview-query.dto';

const JAKARTA_OFFSET_MS = 7 * 60 * 60 * 1000;
const MS_PER_DAY = 24 * 60 * 60 * 1000;
const MIN_FORECAST_DAYS = 28;
const RESTOCK_TARGET_BUFFER_DAYS = 14;

interface DailySalesRow {
  day: string;
  sales_amount: string | number;
  expense_amount: string | number;
}

interface TopProductRow {
  product_id: string;
  name: string;
  sold_qty: bigint | number | string;
  revenue: string | number;
  cached_total_stock: number;
}

interface DailyStockTrendRow {
  day: string;
  restocked_qty: bigint | number | string;
  sold_qty: bigint | number | string;
  expired_qty: bigint | number | string;
}

interface HistoryBoundsRow {
  earliest_movement_at: Date | string | null;
}

interface ProductForecastRow {
  product_id: string;
  name: string;
  category: string | null;
  current_stock: number;
  low_stock_threshold: number;
  qty_sold: bigint | number | string;
}

@Injectable()
export class AnalyticsService {
  constructor(private readonly prisma: PrismaService) {}

  async getOverview(currentUser: AuthUser, query: AnalyticsOverviewQueryDto) {
    const period = query.period ?? AnalyticsPeriod.MONTHLY;
    const days = period === AnalyticsPeriod.WEEKLY ? 7 : 30;
    const businessId = currentUser.businessId;

    const { dateLabels, startUtc, endUtc } = this.buildJakartaDayWindow(days);

    const [salesRows, topProductRows, stockTrendRows] = await Promise.all([
      this.prisma.$queryRaw<DailySalesRow[]>(Prisma.sql`
        SELECT
          TO_CHAR(transaction_date AT TIME ZONE 'Asia/Jakarta', 'YYYY-MM-DD') AS day,
          COALESCE(SUM(CASE WHEN type = 'INCOME'::"TransactionType" THEN amount ELSE 0 END), 0) AS sales_amount,
          COALESCE(SUM(CASE WHEN type = 'EXPENSE'::"TransactionType" THEN amount ELSE 0 END), 0) AS expense_amount
        FROM transactions
        WHERE business_id = ${businessId}::uuid
          AND transaction_date >= ${startUtc}
          AND transaction_date <= ${endUtc}
        GROUP BY day
        ORDER BY day ASC
      `),
      this.prisma.$queryRaw<TopProductRow[]>(Prisma.sql`
        SELECT
          p.id AS product_id,
          p.name,
          SUM(ABS(sm.qty_change))::bigint AS sold_qty,
          SUM(ABS(sm.qty_change) * p.sell_price) AS revenue,
          p.cached_total_stock
        FROM stock_movements sm
        INNER JOIN products p ON p.id = sm.product_id
        WHERE sm.business_id = ${businessId}::uuid
          AND sm.movement_type = 'SALE'::"MovementType"
          AND sm.created_at >= ${startUtc}
          AND sm.created_at <= ${endUtc}
          AND p.is_deleted = false
        GROUP BY p.id, p.name, p.cached_total_stock
        ORDER BY sold_qty DESC, revenue DESC
        LIMIT 5
      `),
      this.prisma.$queryRaw<DailyStockTrendRow[]>(Prisma.sql`
        SELECT
          TO_CHAR(created_at AT TIME ZONE 'Asia/Jakarta', 'YYYY-MM-DD') AS day,
          COALESCE(SUM(CASE WHEN movement_type = 'RESTOCK'::"MovementType" THEN qty_change ELSE 0 END), 0)::bigint AS restocked_qty,
          COALESCE(SUM(CASE WHEN movement_type = 'SALE'::"MovementType" THEN ABS(qty_change) ELSE 0 END), 0)::bigint AS sold_qty,
          COALESCE(SUM(CASE WHEN movement_type = 'EXPIRED'::"MovementType" THEN ABS(qty_change) ELSE 0 END), 0)::bigint AS expired_qty
        FROM stock_movements
        WHERE business_id = ${businessId}::uuid
          AND created_at >= ${startUtc}
          AND created_at <= ${endUtc}
        GROUP BY day
        ORDER BY day ASC
      `),
    ]);

    const salesByDay = new Map(salesRows.map((row) => [row.day, row]));
    const stockByDay = new Map(stockTrendRows.map((row) => [row.day, row]));

    let totalSales = 0;
    let totalExpense = 0;
    let totalUnitsSold = 0;
    let totalUnitsRestocked = 0;

    const salesSeries = dateLabels.map((date) => {
      const row = salesByDay.get(date);
      const salesAmount = Number(row?.sales_amount ?? 0);
      const expenseAmount = Number(row?.expense_amount ?? 0);
      totalSales += salesAmount;
      totalExpense += expenseAmount;
      return {
        date,
        salesAmount,
        expenseAmount,
        netProfit: Number((salesAmount - expenseAmount).toFixed(2)),
      };
    });

    const stockTrend = dateLabels.map((date) => {
      const row = stockByDay.get(date);
      const restockedQty = Number(row?.restocked_qty ?? 0);
      const soldQty = Number(row?.sold_qty ?? 0);
      const expiredQty = Number(row?.expired_qty ?? 0);
      totalUnitsRestocked += restockedQty;
      totalUnitsSold += soldQty;
      return {
        date,
        restockedQty,
        soldQty,
        expiredQty,
      };
    });

    const topProducts = topProductRows.map((row) => ({
      productId: row.product_id,
      name: row.name,
      soldQty: Number(row.sold_qty),
      revenue: Number(row.revenue),
      cachedTotalStock: Number(row.cached_total_stock),
    }));

    return {
      period,
      days,
      range: {
        startDate: dateLabels[0],
        endDate: dateLabels[dateLabels.length - 1],
      },
      summary: {
        totalSales: Number(totalSales.toFixed(2)),
        totalExpense: Number(totalExpense.toFixed(2)),
        grossProfit: Number((totalSales - totalExpense).toFixed(2)),
        totalUnitsSold,
        totalUnitsRestocked,
      },
      salesSeries,
      topProducts,
      stockTrend,
    };
  }

  async getForecast(currentUser: AuthUser, query: AnalyticsForecastQueryDto) {
    const windowWeeks = query.windowWeeks ?? 4;
    const windowDays = windowWeeks * 7;
    const businessId = currentUser.businessId;

    const boundsRows = await this.prisma.$queryRaw<HistoryBoundsRow[]>(Prisma.sql`
      SELECT MIN(created_at) AS earliest_movement_at
      FROM stock_movements
      WHERE business_id = ${businessId}::uuid
        AND movement_type = 'SALE'::"MovementType"
    `);

    const earliestRaw = boundsRows[0]?.earliest_movement_at;
    const earliestDate = earliestRaw ? new Date(earliestRaw) : null;
    const historyDaysAvailable = earliestDate
      ? Math.max(1, Math.floor((Date.now() - earliestDate.getTime()) / MS_PER_DAY) + 1)
      : 0;

    if (!earliestDate || historyDaysAvailable < MIN_FORECAST_DAYS) {
      return {
        windowWeeks,
        windowDays,
        hasSufficientData: false,
        historyDaysAvailable,
        minDaysRequired: MIN_FORECAST_DAYS,
        emptyStateMessage:
          'Catat penjualan minimal 4 minggu agar perkiraan stok muncul',
        items: [],
      };
    }

    const activeDays = Math.min(windowDays, historyDaysAvailable);
    const windowStartUtc = new Date(Date.now() - activeDays * MS_PER_DAY);

    const productRows = await this.prisma.$queryRaw<ProductForecastRow[]>(Prisma.sql`
      SELECT
        p.id AS product_id,
        p.name,
        p.category,
        p.cached_total_stock AS current_stock,
        p.low_stock_threshold,
        COALESCE(SUM(ABS(sm.qty_change)), 0)::bigint AS qty_sold
      FROM products p
      LEFT JOIN stock_movements sm
        ON sm.product_id = p.id
        AND sm.business_id = p.business_id
        AND sm.movement_type = 'SALE'::"MovementType"
        AND sm.created_at >= ${windowStartUtc}
      WHERE p.business_id = ${businessId}::uuid
        AND p.is_deleted = false
      GROUP BY p.id, p.name, p.category, p.cached_total_stock, p.low_stock_threshold
    `);

    const items = productRows
      .map((row) => {
        const currentStock = Number(row.current_stock);
        const totalQtySold = Number(row.qty_sold);
        const avgDailySales = Number((totalQtySold / activeDays).toFixed(2));
        const estimatedDaysLeft =
          avgDailySales > 0 ? Math.floor(currentStock / avgDailySales) : null;
        const recommendedRestockQty =
          avgDailySales > 0
            ? Math.max(
                0,
                Math.ceil(avgDailySales * RESTOCK_TARGET_BUFFER_DAYS) -
                  currentStock,
              )
            : 0;

        let recommendationText: string;
        if (currentStock <= 0) {
          recommendationText = 'Stok habis — segera restok';
        } else if (estimatedDaysLeft !== null) {
          recommendationText = `Stok diperkirakan habis dalam ${estimatedDaysLeft} hari`;
        } else {
          recommendationText = `Belum ada penjualan dalam ${windowWeeks} minggu terakhir`;
        }

        return {
          productId: row.product_id,
          name: row.name,
          category: row.category,
          currentStock,
          lowStockThreshold: Number(row.low_stock_threshold),
          totalQtySold,
          avgDailySales,
          estimatedDaysLeft,
          recommendedRestockQty,
          recommendationText,
          hasSufficientData: true,
        };
      })
      .sort((a, b) => {
        if (a.estimatedDaysLeft === null && b.estimatedDaysLeft === null) {
          return a.name.localeCompare(b.name);
        }
        if (a.estimatedDaysLeft === null) return 1;
        if (b.estimatedDaysLeft === null) return -1;
        return a.estimatedDaysLeft - b.estimatedDaysLeft;
      });

    return {
      windowWeeks,
      windowDays,
      activeDays,
      hasSufficientData: true,
      historyDaysAvailable,
      minDaysRequired: MIN_FORECAST_DAYS,
      emptyStateMessage: null,
      items,
    };
  }

  private buildJakartaDayWindow(days: number): {
    dateLabels: string[];
    startUtc: Date;
    endUtc: Date;
  } {
    const jakartaNow = new Date(Date.now() + JAKARTA_OFFSET_MS);
    const todayJakartaStartMs = Date.UTC(
      jakartaNow.getUTCFullYear(),
      jakartaNow.getUTCMonth(),
      jakartaNow.getUTCDate(),
      0,
      0,
      0,
      0,
    );

    const startJakartaMs = todayJakartaStartMs - (days - 1) * MS_PER_DAY;
    const endJakartaMs = todayJakartaStartMs + MS_PER_DAY - 1;

    const dateLabels: string[] = [];
    for (let i = 0; i < days; i += 1) {
      const label = new Date(startJakartaMs + i * MS_PER_DAY)
        .toISOString()
        .slice(0, 10);
      dateLabels.push(label);
    }

    return {
      dateLabels,
      startUtc: new Date(startJakartaMs - JAKARTA_OFFSET_MS),
      endUtc: new Date(endJakartaMs - JAKARTA_OFFSET_MS),
    };
  }
}

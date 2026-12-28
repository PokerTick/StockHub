import { Injectable } from '@nestjs/common';
import {
  BusinessTier,
  GuideItemType,
  GuideStatus,
  Prisma,
  TransactionType,
  UserRole,
} from '@prisma/client';
import { UMKM_GUIDE_STEPS } from '../../common/constants/guide-steps.data';
import { AuthUser } from '../../common/interfaces/auth-user.interface';
import { PrismaService } from '../../prisma/prisma.service';

const JAKARTA_OFFSET_MS = 7 * 60 * 60 * 1000;
const EXPIRING_SOON_DAYS = 7;

export interface DashboardGreeting {
  message: string;
  fullName: string;
  businessName: string;
  role: UserRole;
  tier: BusinessTier;
}

export interface DashboardGuideStepSummary {
  id: string;
  order: number;
  title: string;
  summary: string;
}

export interface DashboardTopProduct {
  productId: string;
  name: string;
  soldQty: number;
  revenue: number;
  cachedTotalStock: number;
}

export interface DashboardFinanceSummary {
  period: 'monthly';
  totalIncome: number;
  totalExpense: number;
  grossProfit: number;
  previousGrossProfit: number;
  growthPct: number | null;
}

export interface DashboardResponse {
  greeting: DashboardGreeting;
  guideProgress: {
    completedSteps: number;
    totalSteps: number;
    overallProgressPct: number;
  };
  nextGuideStep: DashboardGuideStepSummary | null;
  lowStockCount: number;
  expiringCount: number;
  totalProductsCount: number;
  topProducts: DashboardTopProduct[];
  financeSummary?: DashboardFinanceSummary;
  updatedAt: string;
}

interface CountRow {
  count: bigint | number | string;
}

interface TopProductRow {
  product_id: string;
  name: string;
  sold_qty: bigint | number | string;
  revenue: string | number;
  cached_total_stock: number;
}

interface FinanceAggregateRow {
  current_income: string | number | null;
  current_expense: string | number | null;
  previous_income: string | number | null;
  previous_expense: string | number | null;
}

@Injectable()
export class DashboardService {
  constructor(private readonly prisma: PrismaService) {}

  async getDashboard(currentUser: AuthUser): Promise<DashboardResponse> {
    const businessId = currentUser.businessId;
    const isOwner = currentUser.role === UserRole.OWNER;
    const now = new Date();
    const { startOfCurrentMonthUtc, startOfPreviousMonthUtc } =
      this.getJakartaMonthBoundaries(now);
    const expiryCutoffDate = this.getJakartaDatePlusDays(now, EXPIRING_SOON_DAYS);

    const [
      completedGuideRows,
      stockCounts,
      expiringRows,
      topProductRows,
      financeSummary,
    ] = await Promise.all([
      this.prisma.guideProgress.findMany({
        where: {
          businessId,
          itemType: GuideItemType.STEP,
          status: GuideStatus.SELESAI,
        },
        select: { itemKey: true },
      }),
      this.getStockCounts(businessId),
      this.getExpiringCount(businessId, expiryCutoffDate),
      this.getTopProducts(businessId, startOfCurrentMonthUtc),
      isOwner
        ? this.getFinanceSummary(
            businessId,
            startOfCurrentMonthUtc,
            startOfPreviousMonthUtc,
          )
        : Promise.resolve(undefined),
    ]);

    const { completedSteps, totalSteps, overallProgressPct, nextGuideStep } =
      this.computeGuideProgress(completedGuideRows.map((r) => r.itemKey));

    const response: DashboardResponse = {
      greeting: {
        message: this.getJakartaGreeting(now),
        fullName: currentUser.fullName,
        businessName: currentUser.business.name,
        role: currentUser.role,
        tier: currentUser.business.tier,
      },
      guideProgress: {
        completedSteps,
        totalSteps,
        overallProgressPct,
      },
      nextGuideStep,
      lowStockCount: stockCounts.lowStockCount,
      expiringCount: expiringRows,
      totalProductsCount: stockCounts.totalProductsCount,
      topProducts: topProductRows,
      ...(financeSummary !== undefined ? { financeSummary } : {}),
      updatedAt: now.toISOString(),
    };

    return response;
  }

  private async getStockCounts(
    businessId: string,
  ): Promise<{ lowStockCount: number; totalProductsCount: number }> {
    const [lowStockRows, totalProductsCount] = await Promise.all([
      this.prisma.$queryRaw<CountRow[]>(Prisma.sql`
        SELECT COUNT(*)::bigint AS count
        FROM products
        WHERE business_id = ${businessId}::uuid
          AND is_deleted = false
          AND cached_total_stock <= low_stock_threshold
      `),
      this.prisma.product.count({
        where: {
          businessId,
          isDeleted: false,
        },
      }),
    ]);

    return {
      lowStockCount: Number(lowStockRows[0]?.count ?? 0),
      totalProductsCount,
    };
  }

  private async getExpiringCount(
    businessId: string,
    expiryCutoffDate: Date,
  ): Promise<number> {
    const rows = await this.prisma.$queryRaw<CountRow[]>(Prisma.sql`
      SELECT COUNT(*)::bigint AS count
      FROM product_batches pb
      INNER JOIN products p ON p.id = pb.product_id
      WHERE pb.business_id = ${businessId}::uuid
        AND p.is_deleted = false
        AND pb.qty_remaining > 0
        AND pb.expiry_date IS NOT NULL
        AND pb.expiry_date <= ${expiryCutoffDate}::date
    `);

    return Number(rows[0]?.count ?? 0);
  }

  private async getTopProducts(
    businessId: string,
    sinceUtc: Date,
  ): Promise<DashboardTopProduct[]> {
    const rows = await this.prisma.$queryRaw<TopProductRow[]>(Prisma.sql`
      SELECT
        p.id AS product_id,
        p.name,
        SUM(ABS(sm.qty_change))::bigint AS sold_qty,
        SUM(ABS(sm.qty_change) * p.sell_price) AS revenue,
        p.cached_total_stock
      FROM stock_movements sm
      INNER JOIN products p ON p.id = sm.product_id
      WHERE sm.business_id = ${businessId}::uuid
        AND sm.movement_type = 'SALE'
        AND sm.created_at >= ${sinceUtc}
        AND p.is_deleted = false
      GROUP BY p.id, p.name, p.cached_total_stock
      ORDER BY sold_qty DESC, revenue DESC
      LIMIT 3
    `);

    return rows.map((row) => ({
      productId: row.product_id,
      name: row.name,
      soldQty: Number(row.sold_qty),
      revenue: Number(row.revenue),
      cachedTotalStock: Number(row.cached_total_stock),
    }));
  }

  private async getFinanceSummary(
    businessId: string,
    startOfCurrentMonthUtc: Date,
    startOfPreviousMonthUtc: Date,
  ): Promise<DashboardFinanceSummary> {
    const rows = await this.prisma.$queryRaw<FinanceAggregateRow[]>(Prisma.sql`
      SELECT
        COALESCE(SUM(CASE WHEN type = ${TransactionType.INCOME}::"TransactionType" AND transaction_date >= ${startOfCurrentMonthUtc} THEN amount ELSE 0 END), 0) AS current_income,
        COALESCE(SUM(CASE WHEN type = ${TransactionType.EXPENSE}::"TransactionType" AND transaction_date >= ${startOfCurrentMonthUtc} THEN amount ELSE 0 END), 0) AS current_expense,
        COALESCE(SUM(CASE WHEN type = ${TransactionType.INCOME}::"TransactionType" AND transaction_date >= ${startOfPreviousMonthUtc} AND transaction_date < ${startOfCurrentMonthUtc} THEN amount ELSE 0 END), 0) AS previous_income,
        COALESCE(SUM(CASE WHEN type = ${TransactionType.EXPENSE}::"TransactionType" AND transaction_date >= ${startOfPreviousMonthUtc} AND transaction_date < ${startOfCurrentMonthUtc} THEN amount ELSE 0 END), 0) AS previous_expense
      FROM transactions
      WHERE business_id = ${businessId}::uuid
        AND transaction_date >= ${startOfPreviousMonthUtc}
    `);

    const row = rows[0];
    const totalIncome = Number(row?.current_income ?? 0);
    const totalExpense = Number(row?.current_expense ?? 0);
    const grossProfit = totalIncome - totalExpense;
    const previousGrossProfit =
      Number(row?.previous_income ?? 0) - Number(row?.previous_expense ?? 0);

    const growthPct =
      previousGrossProfit === 0
        ? null
        : Math.round(
            ((grossProfit - previousGrossProfit) / Math.abs(previousGrossProfit)) *
              100,
          );

    return {
      period: 'monthly',
      totalIncome,
      totalExpense,
      grossProfit,
      previousGrossProfit,
      growthPct,
    };
  }

  private computeGuideProgress(completedKeys: string[]) {
    const doneSet = new Set(completedKeys);
    let totalTasks = 0;
    let doneTasks = 0;
    let completedSteps = 0;
    let nextGuideStep: DashboardGuideStepSummary | null = null;

    for (const step of UMKM_GUIDE_STEPS) {
      totalTasks += step.tasks.length;
      const stepMarkedComplete = doneSet.has(step.id);
      const stepDoneTasks = stepMarkedComplete
        ? step.tasks.length
        : step.tasks.filter((task) => doneSet.has(task.id)).length;

      doneTasks += stepDoneTasks;

      const isStepComplete = stepDoneTasks === step.tasks.length;
      if (isStepComplete) {
        completedSteps += 1;
      } else if (!nextGuideStep) {
        nextGuideStep = {
          id: step.id,
          order: step.order,
          title: step.title,
          summary: step.summary,
        };
      }
    }

    const overallProgressPct =
      totalTasks === 0 ? 0 : Math.round((doneTasks / totalTasks) * 100);

    return {
      completedSteps,
      totalSteps: UMKM_GUIDE_STEPS.length,
      overallProgressPct,
      nextGuideStep,
    };
  }

  private getJakartaGreeting(now: Date): string {
    const jakartaHour = new Date(now.getTime() + JAKARTA_OFFSET_MS).getUTCHours();
    if (jakartaHour >= 4 && jakartaHour < 11) return 'Selamat Pagi';
    if (jakartaHour >= 11 && jakartaHour < 15) return 'Selamat Siang';
    if (jakartaHour >= 15 && jakartaHour < 18) return 'Selamat Sore';
    return 'Selamat Malam';
  }

  private getJakartaMonthBoundaries(now: Date): {
    startOfCurrentMonthUtc: Date;
    startOfPreviousMonthUtc: Date;
  } {
    const jakartaNow = new Date(now.getTime() + JAKARTA_OFFSET_MS);
    const year = jakartaNow.getUTCFullYear();
    const month = jakartaNow.getUTCMonth();

    const startCurrentJakarta = Date.UTC(year, month, 1, 0, 0, 0);
    const startPrevJakarta = Date.UTC(year, month - 1, 1, 0, 0, 0);

    return {
      startOfCurrentMonthUtc: new Date(startCurrentJakarta - JAKARTA_OFFSET_MS),
      startOfPreviousMonthUtc: new Date(startPrevJakarta - JAKARTA_OFFSET_MS),
    };
  }

  private getJakartaDatePlusDays(now: Date, days: number): Date {
    const jakartaNow = new Date(now.getTime() + JAKARTA_OFFSET_MS);
    return new Date(
      Date.UTC(
        jakartaNow.getUTCFullYear(),
        jakartaNow.getUTCMonth(),
        jakartaNow.getUTCDate() + days,
      ),
    );
  }
}

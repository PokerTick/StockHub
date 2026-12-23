import { Injectable } from '@nestjs/common';
import { Prisma } from '@prisma/client';
import { AuthUser } from '../../common/interfaces/auth-user.interface';
import { PrismaService } from '../../prisma/prisma.service';

const JAKARTA_OFFSET_MS = 7 * 60 * 60 * 1000;
const MS_PER_DAY = 24 * 60 * 60 * 1000;
const EXPIRING_SOON_DAYS = 7;
const DANGER_DAYS = 3;
const TOP_ITEMS_LIMIT = 3;

interface LowStockRow {
  id: string;
  name: string;
  cached_total_stock: number;
  low_stock_threshold: number;
}

interface ExpiringBatchRow {
  batch_id: string;
  product_id: string;
  product_name: string;
  batch_code: string;
  qty_remaining: number;
  expiry_date: Date | string;
}

interface CountRow {
  count: bigint | number | string;
}

@Injectable()
export class AlertsService {
  constructor(private readonly prisma: PrismaService) {}

  async getSummary(currentUser: AuthUser) {
    const businessId = currentUser.businessId;
    const todayJakartaUtc = this.getTodayJakartaUtcDate();
    const expiryCutoffDate = new Date(
      todayJakartaUtc.getTime() + EXPIRING_SOON_DAYS * MS_PER_DAY,
    );

    const [lowStockCountRows, lowStockRows, expiringCountRows, expiringRows] =
      await Promise.all([
        this.prisma.$queryRaw<CountRow[]>(Prisma.sql`
          SELECT COUNT(*)::bigint AS count
          FROM products
          WHERE business_id = ${businessId}::uuid
            AND is_deleted = false
            AND cached_total_stock <= low_stock_threshold
        `),
        this.prisma.$queryRaw<LowStockRow[]>(Prisma.sql`
          SELECT id, name, cached_total_stock, low_stock_threshold
          FROM products
          WHERE business_id = ${businessId}::uuid
            AND is_deleted = false
            AND cached_total_stock <= low_stock_threshold
          ORDER BY cached_total_stock ASC, name ASC
          LIMIT ${TOP_ITEMS_LIMIT}
        `),
        this.prisma.$queryRaw<CountRow[]>(Prisma.sql`
          SELECT COUNT(*)::bigint AS count
          FROM product_batches pb
          INNER JOIN products p ON p.id = pb.product_id
          WHERE pb.business_id = ${businessId}::uuid
            AND p.is_deleted = false
            AND pb.qty_remaining > 0
            AND pb.expiry_date IS NOT NULL
            AND pb.expiry_date <= ${expiryCutoffDate}::date
        `),
        this.prisma.$queryRaw<ExpiringBatchRow[]>(Prisma.sql`
          SELECT
            pb.id AS batch_id,
            p.id AS product_id,
            p.name AS product_name,
            pb.batch_code,
            pb.qty_remaining,
            pb.expiry_date
          FROM product_batches pb
          INNER JOIN products p ON p.id = pb.product_id
          WHERE pb.business_id = ${businessId}::uuid
            AND p.is_deleted = false
            AND pb.qty_remaining > 0
            AND pb.expiry_date IS NOT NULL
            AND pb.expiry_date <= ${expiryCutoffDate}::date
          ORDER BY pb.expiry_date ASC, pb.received_at ASC
          LIMIT ${TOP_ITEMS_LIMIT}
        `),
      ]);

    const lowStockCount = Number(lowStockCountRows[0]?.count ?? 0);
    const expiringSoonCount = Number(expiringCountRows[0]?.count ?? 0);

    const lowStockItems = lowStockRows.map((row) => {
      const stock = Number(row.cached_total_stock);
      return {
        productId: row.id,
        name: row.name,
        cachedTotalStock: stock,
        lowStockThreshold: Number(row.low_stock_threshold),
        stockStatus: stock <= 0 ? 'OUT' : 'LOW',
      };
    });

    const expiringSoonItems = expiringRows.map((row) => {
      const formattedDate =
        row.expiry_date instanceof Date
          ? row.expiry_date.toISOString().slice(0, 10)
          : String(row.expiry_date).slice(0, 10);
      const expiryUtc = new Date(`${formattedDate}T00:00:00.000Z`);
      const daysLeft = Math.floor(
        (expiryUtc.getTime() - todayJakartaUtc.getTime()) / MS_PER_DAY,
      );

      return {
        batchId: row.batch_id,
        productId: row.product_id,
        productName: row.product_name,
        batchCode: row.batch_code,
        qtyRemaining: Number(row.qty_remaining),
        expiryDate: formattedDate,
        daysLeft,
        expiryLevel: daysLeft <= DANGER_DAYS ? 'DANGER' : 'WARNING',
      };
    });

    return {
      lowStockCount,
      expiringSoonCount,
      hasAlerts: lowStockCount > 0 || expiringSoonCount > 0,
      lowStockItems,
      expiringSoonItems,
      checkedAt: new Date().toISOString(),
    };
  }

  private getTodayJakartaUtcDate(): Date {
    const jakartaNow = new Date(Date.now() + JAKARTA_OFFSET_MS);
    return new Date(
      Date.UTC(
        jakartaNow.getUTCFullYear(),
        jakartaNow.getUTCMonth(),
        jakartaNow.getUTCDate(),
      ),
    );
  }
}

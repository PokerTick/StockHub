import { INestApplication } from '@nestjs/common';
import { Test } from '@nestjs/testing';
import { BusinessTier, BusinessType, UserRole } from '@prisma/client';
import request from 'supertest';
import { configureApp } from '../src/app.bootstrap';
import { AppModule } from '../src/app.module';
import { PrismaService } from '../src/prisma/prisma.service';
import { SupabaseService } from '../src/supabase/supabase.service';

describe('StockHub Analytics & Forecasting API (e2e)', () => {
  let app: INestApplication;

  const business = {
    id: '10000000-0000-4000-8000-000000000001',
    name: 'Toko Berkah Utama',
    businessType: BusinessType.GROCERY,
    hasExistingBusiness: true,
    tier: BusinessTier.FREE,
    dailyTxLimit: 150,
    createdAt: new Date('2026-01-01T00:00:00Z'),
  };

  const ownerUser = {
    id: '20000000-0000-4000-8000-000000000001',
    businessId: business.id,
    fullName: 'Budi Santoso',
    email: 'budi@toko.id',
    phone: '+6281234567890',
    avatarUrl: null,
    role: UserRole.OWNER,
    pdpConsentAt: new Date('2026-01-01T00:00:00Z'),
    business,
  };

  const staffUser = {
    id: '20000000-0000-4000-8000-000000000002',
    businessId: business.id,
    fullName: 'Kasir Andi',
    email: 'andi@toko.id',
    phone: '+6281298765432',
    avatarUrl: null,
    role: UserRole.STAFF,
    pdpConsentAt: new Date('2026-01-02T00:00:00Z'),
    business,
  };

  let earliestMovementAt: Date | null;
  let forecastRows: Array<{
    product_id: string;
    name: string;
    category: string | null;
    current_stock: number;
    low_stock_threshold: number;
    qty_sold: bigint;
  }>;

  const todayJakarta = new Date(Date.now() + 7 * 60 * 60 * 1000)
    .toISOString()
    .slice(0, 10);

  const mockPrisma = {
    $connect: jest.fn().mockResolvedValue(undefined),
    $disconnect: jest.fn().mockResolvedValue(undefined),
    $queryRaw: jest.fn(async (sqlObj: { strings?: readonly string[] }) => {
      const sql = (sqlObj?.strings ?? []).join(' ');

      if (sql.includes('FROM transactions')) {
        return [
          {
            day: todayJakarta,
            sales_amount: '450000.00',
            expense_amount: '150000.00',
          },
        ];
      }

      if (sql.includes('LIMIT 5')) {
        return [
          {
            product_id: '30000000-0000-4000-8000-000000000001',
            name: 'Aqua Botol 600ml',
            sold_qty: 60n,
            revenue: '210000.00',
            cached_total_stock: 15,
          },
        ];
      }

      if (sql.includes('restocked_qty')) {
        return [
          {
            day: todayJakarta,
            restocked_qty: 20n,
            sold_qty: 12n,
            expired_qty: 1n,
          },
        ];
      }

      if (sql.includes('earliest_movement_at')) {
        return [{ earliest_movement_at: earliestMovementAt }];
      }

      if (sql.includes('LEFT JOIN stock_movements')) {
        return forecastRows;
      }

      return [];
    }),
    user: {
      findUnique: jest.fn(async ({ where }: { where: { id: string } }) => {
        if (where.id === ownerUser.id) return ownerUser;
        if (where.id === staffUser.id) return staffUser;
        return null;
      }),
    },
  };

  const mockSupabase = {
    verifyAccessToken: jest.fn(async (token: string) => {
      if (token === 'owner-token') return { id: ownerUser.id };
      if (token === 'staff-token') return { id: staffUser.id };
      return null;
    }),
  };

  beforeEach(async () => {
    earliestMovementAt = new Date(Date.now() - 40 * 24 * 60 * 60 * 1000);
    forecastRows = [
      {
        product_id: '30000000-0000-4000-8000-000000000001',
        name: 'Aqua Botol 600ml',
        category: 'Minuman',
        current_stock: 14,
        low_stock_threshold: 5,
        qty_sold: 56n, // 56 / 28 days = 2.0/day -> 7 days left
      },
      {
        product_id: '30000000-0000-4000-8000-000000000002',
        name: 'Indomie Goreng',
        category: 'Makanan',
        current_stock: 60,
        low_stock_threshold: 10,
        qty_sold: 28n, // 28 / 28 days = 1.0/day -> 60 days left
      },
    ];
    jest.clearAllMocks();

    const moduleRef = await Test.createTestingModule({
      imports: [AppModule],
    })
      .overrideProvider(PrismaService)
      .useValue(mockPrisma)
      .overrideProvider(SupabaseService)
      .useValue(mockSupabase)
      .compile();

    app = moduleRef.createNestApplication();
    configureApp(app);
    await app.init();
  });

  afterEach(async () => {
    await app.close();
  });

  it('blocks STAFF from analytics endpoints (403 Forbidden)', async () => {
    await request(app.getHttpServer())
      .get('/api/v1/analytics/overview?period=weekly')
      .set('Authorization', 'Bearer staff-token')
      .expect(403);

    await request(app.getHttpServer())
      .get('/api/v1/analytics/forecast?windowWeeks=4')
      .set('Authorization', 'Bearer staff-token')
      .expect(403);
  });

  it('returns zero-filled 7-day salesSeries, topProducts, and stockTrend for OWNER', async () => {
    const res = await request(app.getHttpServer())
      .get('/api/v1/analytics/overview?period=weekly')
      .set('Authorization', 'Bearer owner-token')
      .expect(200);

    expect(res.body.success).toBe(true);
    expect(res.body.data.period).toBe('weekly');
    expect(res.body.data.salesSeries).toHaveLength(7);
    expect(res.body.data.stockTrend).toHaveLength(7);
    expect(res.body.data.summary).toMatchObject({
      totalSales: 450000,
      totalExpense: 150000,
      grossProfit: 300000,
      totalUnitsSold: 12,
      totalUnitsRestocked: 20,
    });
    expect(res.body.data.topProducts).toHaveLength(1);
  });

  it('computes 4-week moving-average forecast sorted by urgency when >= 28 days exist', async () => {
    const res = await request(app.getHttpServer())
      .get('/api/v1/analytics/forecast?windowWeeks=4')
      .set('Authorization', 'Bearer owner-token')
      .expect(200);

    expect(res.body.data).toMatchObject({
      windowWeeks: 4,
      windowDays: 28,
      hasSufficientData: true,
      emptyStateMessage: null,
    });
    expect(res.body.data.items).toHaveLength(2);
    expect(res.body.data.items[0]).toMatchObject({
      name: 'Aqua Botol 600ml',
      avgDailySales: 2,
      estimatedDaysLeft: 7,
      recommendedRestockQty: 14,
      recommendationText: 'Stok diperkirakan habis dalam 7 hari',
      hasSufficientData: true,
    });
    expect(res.body.data.items[1]).toMatchObject({
      name: 'Indomie Goreng',
      avgDailySales: 1,
      estimatedDaysLeft: 60,
    });
  });

  it('returns hasSufficientData: false with Indonesian emptyStateMessage when < 28 days of logs exist', async () => {
    earliestMovementAt = new Date(Date.now() - 10 * 24 * 60 * 60 * 1000);

    const res = await request(app.getHttpServer())
      .get('/api/v1/analytics/forecast?windowWeeks=4')
      .set('Authorization', 'Bearer owner-token')
      .expect(200);

    expect(res.body.data).toMatchObject({
      hasSufficientData: false,
      minDaysRequired: 28,
      emptyStateMessage:
        'Catat penjualan minimal 4 minggu agar perkiraan stok muncul',
      items: [],
    });
  });
});

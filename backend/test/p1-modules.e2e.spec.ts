import { INestApplication } from '@nestjs/common';
import { Test } from '@nestjs/testing';
import {
  BusinessTier,
  BusinessType,
  TransactionType,
  UserRole,
} from '@prisma/client';
import request from 'supertest';
import { configureApp } from '../src/app.bootstrap';
import { AppModule } from '../src/app.module';
import { PrismaService } from '../src/prisma/prisma.service';
import { SupabaseService } from '../src/supabase/supabase.service';

describe('StockHub Alerts, Export & Billing APIs (e2e)', () => {
  let app: INestApplication;

  const business = {
    id: '10000000-0000-4000-8000-000000000001',
    name: 'Toko Berkah Utama',
    businessType: BusinessType.GROCERY,
    hasExistingBusiness: true,
    tier: BusinessTier.FREE as BusinessTier,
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

  const soonDateStr = new Date(Date.now() + 2 * 24 * 60 * 60 * 1000)
    .toISOString()
    .slice(0, 10);

  const mockPrisma = {
    $connect: jest.fn().mockResolvedValue(undefined),
    $disconnect: jest.fn().mockResolvedValue(undefined),
    $queryRaw: jest.fn(async (sqlObj: { strings?: readonly string[] }) => {
      const sql = (sqlObj?.strings ?? []).join(' ');
      if (sql.includes('COUNT(*)') && sql.includes('FROM products')) {
        return [{ count: 2n }];
      }
      if (sql.includes('SELECT id, name, cached_total_stock')) {
        return [
          {
            id: '30000000-0000-4000-8000-000000000001',
            name: 'Gula Pasir 1kg',
            cached_total_stock: 0,
            low_stock_threshold: 5,
          },
          {
            id: '30000000-0000-4000-8000-000000000002',
            name: 'Beras 5kg',
            cached_total_stock: 3,
            low_stock_threshold: 5,
          },
        ];
      }
      if (sql.includes('COUNT(*)') && sql.includes('FROM product_batches')) {
        return [{ count: 1n }];
      }
      if (sql.includes('pb.id AS batch_id')) {
        return [
          {
            batch_id: '40000000-0000-4000-8000-000000000001',
            product_id: '30000000-0000-4000-8000-000000000003',
            product_name: 'Susu UHT 1L',
            batch_code: 'SU-01',
            qty_remaining: 4,
            expiry_date: soonDateStr,
          },
        ];
      }
      return [];
    }),
    user: {
      findUnique: jest.fn(async ({ where }: { where: { id: string } }) => {
        if (where.id === ownerUser.id) return { ...ownerUser, business };
        if (where.id === staffUser.id) return { ...staffUser, business };
        return null;
      }),
    },
    product: {
      findMany: jest.fn().mockResolvedValue([
        {
          id: '30000000-0000-4000-8000-000000000001',
          name: 'Kopi, "Arabika" 250g',
          category: 'Minuman',
          supplierName: '=SUM(A1:A2)',
          buyPrice: 20000,
          sellPrice: 32000,
          cachedTotalStock: 10,
          lowStockThreshold: 5,
          batches: [{ expiryDate: new Date('2027-01-15T00:00:00Z') }],
        },
      ]),
    },
    transaction: {
      findMany: jest.fn().mockResolvedValue([
        {
          id: '50000000-0000-4000-8000-000000000001',
          type: TransactionType.INCOME,
          category: 'Penjualan',
          amount: 150000,
          note: 'Pesanan Ibu Sari',
          transactionDate: new Date('2026-12-20T05:00:00Z'),
          isAutoFromSale: true,
          creator: { fullName: 'Budi Santoso' },
        },
      ]),
      count: jest.fn().mockResolvedValue(12),
    },
    business: {
      update: jest.fn(async ({ data }: { data: { tier: BusinessTier } }) => {
        business.tier = data.tier;
        return business;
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
    business.tier = BusinessTier.FREE;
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

  it('GET /api/v1/alerts/summary returns low-stock and expiring-soon items for both OWNER and STAFF', async () => {
    const res = await request(app.getHttpServer())
      .get('/api/v1/alerts/summary')
      .set('Authorization', 'Bearer staff-token')
      .expect(200);

    expect(res.body.success).toBe(true);
    expect(res.body.data).toMatchObject({
      lowStockCount: 2,
      expiringSoonCount: 1,
      hasAlerts: true,
    });
    expect(res.body.data.lowStockItems[0]).toMatchObject({
      name: 'Gula Pasir 1kg',
      stockStatus: 'OUT',
    });
    expect(res.body.data.expiringSoonItems[0]).toMatchObject({
      productName: 'Susu UHT 1L',
      batchCode: 'SU-01',
      expiryLevel: 'DANGER',
    });
  });

  it('GET /api/v1/export/csv streams UTF-8 BOM RFC-4180 CSV for OWNER and blocks STAFF (403)', async () => {
    await request(app.getHttpServer())
      .get('/api/v1/export/csv?type=stock')
      .set('Authorization', 'Bearer staff-token')
      .expect(403);

    const stockCsv = await request(app.getHttpServer())
      .get('/api/v1/export/csv?type=stock')
      .set('Authorization', 'Bearer owner-token')
      .expect(200);

    expect(stockCsv.headers['content-type']).toContain('text/csv');
    expect(stockCsv.headers['content-disposition']).toContain('stockhub-stock-');
    expect(stockCsv.text.startsWith('\uFEFF')).toBe(true);
    // RFC-4180 quoting & CSV formula injection neutralization
    expect(stockCsv.text).toContain('"Kopi, ""Arabika"" 250g"');
    expect(stockCsv.text).toContain("'=SUM(A1:A2)");

    const txCsv = await request(app.getHttpServer())
      .get('/api/v1/export/csv?type=transactions&from=2026-12-01&to=2026-12-31')
      .set('Authorization', 'Bearer owner-token')
      .expect(200);

    expect(txCsv.headers['content-disposition']).toContain('stockhub-transactions-');
    expect(txCsv.text.startsWith('\uFEFF')).toBe(true);
    expect(txCsv.text).toContain('Pemasukan,Penjualan,150000,Pesanan Ibu Sari,Ya,Budi Santoso');
  });

  it('GET /api/v1/billing/status & POST /api/v1/billing/upgrade-sandbox upgrade FREE -> PREMIUM (OWNER only)', async () => {
    const statusBefore = await request(app.getHttpServer())
      .get('/api/v1/billing/status')
      .set('Authorization', 'Bearer owner-token')
      .expect(200);

    expect(statusBefore.body.data).toMatchObject({
      tier: BusinessTier.FREE,
      isPremium: false,
      dailyTxLimit: 150,
      todayTxCount: 12,
      remainingTxToday: 138,
      retentionMonths: 5,
    });

    // STAFF cannot upgrade subscription
    await request(app.getHttpServer())
      .post('/api/v1/billing/upgrade-sandbox')
      .set('Authorization', 'Bearer staff-token')
      .send({ plan: 'PREMIUM_MONTHLY' })
      .expect(403);

    // OWNER upgrades via sandbox
    const upgradeRes = await request(app.getHttpServer())
      .post('/api/v1/billing/upgrade-sandbox')
      .set('Authorization', 'Bearer owner-token')
      .send({ plan: 'PREMIUM_MONTHLY' })
      .expect(200);

    expect(upgradeRes.body.data).toMatchObject({
      plan: 'PREMIUM_MONTHLY',
      sandboxVerified: true,
      business: {
        tier: BusinessTier.PREMIUM,
      },
    });

    const statusAfter = await request(app.getHttpServer())
      .get('/api/v1/billing/status')
      .set('Authorization', 'Bearer owner-token')
      .expect(200);

    expect(statusAfter.body.data).toMatchObject({
      tier: BusinessTier.PREMIUM,
      isPremium: true,
      dailyTxLimit: null,
      remainingTxToday: null,
      retentionMonths: null,
    });
  });
});

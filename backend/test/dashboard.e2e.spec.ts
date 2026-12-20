import { INestApplication } from '@nestjs/common';
import { Test } from '@nestjs/testing';
import { BusinessTier, BusinessType, UserRole } from '@prisma/client';
import request from 'supertest';
import { configureApp } from '../src/app.bootstrap';
import { AppModule } from '../src/app.module';
import { UMKM_GUIDE_STEPS } from '../src/common/constants/guide-steps.data';
import { PrismaService } from '../src/prisma/prisma.service';
import { SupabaseService } from '../src/supabase/supabase.service';

describe('StockHub Dashboard API (e2e)', () => {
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

  let completedGuideKeys: string[];
  let financeRow: {
    current_income: number;
    current_expense: number;
    previous_income: number;
    previous_expense: number;
  };
  let financeQueryCalled: boolean;

  const mockPrisma = {
    $connect: jest.fn().mockResolvedValue(undefined),
    $disconnect: jest.fn().mockResolvedValue(undefined),
    $queryRaw: jest.fn(async (sqlObj: { strings?: readonly string[] }) => {
      const sql = (sqlObj?.strings ?? []).join(' ');

      if (sql.includes('FROM products')) {
        return [{ count: 3n }];
      }
      if (sql.includes('FROM product_batches')) {
        return [{ count: 2n }];
      }
      if (sql.includes('FROM stock_movements')) {
        return [
          {
            product_id: '30000000-0000-4000-8000-000000000001',
            name: 'Aqua Botol 600ml',
            sold_qty: 48n,
            revenue: '144000.00',
            cached_total_stock: 20,
          },
          {
            product_id: '30000000-0000-4000-8000-000000000002',
            name: 'Indomie Goreng',
            sold_qty: 32n,
            revenue: '112000.00',
            cached_total_stock: 5,
          },
        ];
      }
      if (sql.includes('FROM transactions')) {
        financeQueryCalled = true;
        return [financeRow];
      }
      return [{ '?column?': 1 }];
    }),
    user: {
      findUnique: jest.fn(async ({ where }: { where: { id: string } }) => {
        if (where.id === ownerUser.id) return ownerUser;
        if (where.id === staffUser.id) return staffUser;
        return null;
      }),
    },
    guideProgress: {
      findMany: jest.fn(async () =>
        completedGuideKeys.map((itemKey) => ({ itemKey })),
      ),
    },
    product: {
      count: jest.fn().mockResolvedValue(14),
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
    completedGuideKeys = ['s1-t1', 's1-t2', 's1-t3', 's2-t1'];
    financeRow = {
      current_income: 5_000_000,
      current_expense: 2_000_000,
      previous_income: 4_000_000,
      previous_expense: 2_000_000,
    };
    financeQueryCalled = false;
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

  it('rejects unauthenticated requests with 401', async () => {
    await request(app.getHttpServer()).get('/api/v1/dashboard').expect(401);
  });

  it('returns full aggregated dashboard including financeSummary for OWNER', async () => {
    const res = await request(app.getHttpServer())
      .get('/api/v1/dashboard')
      .set('Authorization', 'Bearer owner-token')
      .expect(200);

    expect(res.body.success).toBe(true);
    expect(res.body.message).toBe('Ringkasan beranda berhasil dimuat');
    expect(res.body.data).toMatchObject({
      greeting: {
        fullName: 'Budi Santoso',
        businessName: 'Toko Berkah Utama',
        role: UserRole.OWNER,
        tier: BusinessTier.FREE,
      },
      guideProgress: {
        completedSteps: 1,
        totalSteps: 7,
        overallProgressPct: 19,
      },
      nextGuideStep: {
        id: 's2',
        order: 2,
        title: 'Rencana Usaha',
      },
      lowStockCount: 3,
      expiringCount: 2,
      totalProductsCount: 14,
      topProducts: [
        {
          productId: '30000000-0000-4000-8000-000000000001',
          name: 'Aqua Botol 600ml',
          soldQty: 48,
          revenue: 144000,
          cachedTotalStock: 20,
        },
        {
          productId: '30000000-0000-4000-8000-000000000002',
          name: 'Indomie Goreng',
          soldQty: 32,
          revenue: 112000,
          cachedTotalStock: 5,
        },
      ],
      financeSummary: {
        period: 'monthly',
        totalIncome: 5_000_000,
        totalExpense: 2_000_000,
        grossProfit: 3_000_000,
        previousGrossProfit: 2_000_000,
        growthPct: 50,
      },
    });
    expect(financeQueryCalled).toBe(true);
  });

  it('omits financeSummary and skips finance query for STAFF role (RBAC)', async () => {
    const res = await request(app.getHttpServer())
      .get('/api/v1/dashboard')
      .set('Authorization', 'Bearer staff-token')
      .expect(200);

    expect(res.body.data.greeting.role).toBe(UserRole.STAFF);
    expect(res.body.data.lowStockCount).toBe(3);
    expect(res.body.data.expiringCount).toBe(2);
    expect(res.body.data.topProducts).toHaveLength(2);
    expect(res.body.data.financeSummary).toBeUndefined();
    expect(financeQueryCalled).toBe(false);
  });

  it('returns null nextGuideStep at 100% and null growthPct when previous profit is zero', async () => {
    completedGuideKeys = UMKM_GUIDE_STEPS.map((s) => s.id);
    financeRow = {
      current_income: 1_500_000,
      current_expense: 500_000,
      previous_income: 0,
      previous_expense: 0,
    };

    const res = await request(app.getHttpServer())
      .get('/api/v1/dashboard')
      .set('Authorization', 'Bearer owner-token')
      .expect(200);

    expect(res.body.data.guideProgress).toEqual({
      completedSteps: 7,
      totalSteps: 7,
      overallProgressPct: 100,
    });
    expect(res.body.data.nextGuideStep).toBeNull();
    expect(res.body.data.financeSummary.growthPct).toBeNull();
  });
});

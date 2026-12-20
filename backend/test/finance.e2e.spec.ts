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

interface MockTransaction {
  id: string;
  businessId: string;
  createdBy: string;
  type: TransactionType;
  category: string;
  amount: number;
  note: string | null;
  transactionDate: Date;
  isAutoFromSale: boolean;
  createdAt: Date;
}

describe('StockHub Finance API (e2e)', () => {
  let app: INestApplication;
  let transactions: MockTransaction[];
  let idCounter: number;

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

  const nextUuid = () => {
    idCounter += 1;
    return `40000000-0000-4000-8000-${String(idCounter).padStart(12, '0')}`;
  };

  const filterTx = (where: any) =>
    transactions.filter((tx) => {
      if (where.businessId && tx.businessId !== where.businessId) return false;
      if (where.type && tx.type !== where.type) return false;
      if (
        where.category?.equals &&
        tx.category.toLowerCase() !== where.category.equals.toLowerCase()
      ) {
        return false;
      }
      if (where.transactionDate?.gte && tx.transactionDate < where.transactionDate.gte) {
        return false;
      }
      if (where.transactionDate?.lte && tx.transactionDate > where.transactionDate.lte) {
        return false;
      }
      if (where.createdAt?.gte && tx.createdAt < where.createdAt.gte) {
        return false;
      }
      return true;
    });

  const mockPrisma = {
    $connect: jest.fn().mockResolvedValue(undefined),
    $disconnect: jest.fn().mockResolvedValue(undefined),
    $queryRaw: jest.fn(async (sqlObj: { values?: unknown[] }) => {
      const [businessId, startUtc, endUtc] = (sqlObj?.values ?? []) as [
        string,
        Date,
        Date,
      ];
      const matched = transactions.filter(
        (tx) =>
          tx.businessId === businessId &&
          tx.transactionDate >= startUtc &&
          tx.transactionDate <= endUtc,
      );
      const totalIncome = matched
        .filter((t) => t.type === TransactionType.INCOME)
        .reduce((s, t) => s + t.amount, 0);
      const totalExpense = matched
        .filter((t) => t.type === TransactionType.EXPENSE)
        .reduce((s, t) => s + t.amount, 0);
      return [{ total_income: totalIncome, total_expense: totalExpense }];
    }),
    user: {
      findUnique: jest.fn(async ({ where }: { where: { id: string } }) => {
        if (where.id === ownerUser.id) return ownerUser;
        if (where.id === staffUser.id) return staffUser;
        return null;
      }),
    },
    transaction: {
      create: jest.fn(async ({ data }: { data: any }) => {
        const tx: MockTransaction = {
          id: nextUuid(),
          businessId: data.businessId,
          createdBy: data.createdBy,
          type: data.type,
          category: data.category,
          amount: Number(data.amount),
          note: data.note ?? null,
          transactionDate: data.transactionDate ?? new Date(),
          isAutoFromSale: Boolean(data.isAutoFromSale),
          createdAt: new Date(),
        };
        transactions.push(tx);
        return {
          ...tx,
          creator:
            tx.createdBy === ownerUser.id
              ? { id: ownerUser.id, fullName: ownerUser.fullName }
              : { id: staffUser.id, fullName: staffUser.fullName },
        };
      }),
      findMany: jest.fn(async ({ where, skip = 0, take = 20 }: any) => {
        return filterTx(where)
          .slice()
          .sort((a, b) => b.transactionDate.getTime() - a.transactionDate.getTime())
          .slice(skip, skip + take)
          .map((tx) => ({
            ...tx,
            creator:
              tx.createdBy === ownerUser.id
                ? { id: ownerUser.id, fullName: ownerUser.fullName }
                : { id: staffUser.id, fullName: staffUser.fullName },
          }));
      }),
      findFirst: jest.fn(async ({ where }: { where: any }) => {
        return (
          transactions.find(
            (tx) =>
              (!where.id || tx.id === where.id) &&
              (!where.businessId || tx.businessId === where.businessId),
          ) ?? null
        );
      }),
      count: jest.fn(async ({ where }: { where: any }) => filterTx(where).length),
      delete: jest.fn(async ({ where }: { where: { id: string } }) => {
        const idx = transactions.findIndex((tx) => tx.id === where.id);
        if (idx >= 0) transactions.splice(idx, 1);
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
    transactions = [];
    idCounter = 0;
    business.tier = BusinessTier.FREE;
    business.dailyTxLimit = 150;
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

  it('creates manual INCOME/EXPENSE transactions and aggregates grossProfit for OWNER', async () => {
    await request(app.getHttpServer())
      .post('/api/v1/transactions')
      .set('Authorization', 'Bearer owner-token')
      .send({
        type: 'INCOME',
        category: 'Penjualan Katering',
        amount: 500000,
        note: 'Pesanan kantor',
      })
      .expect(201);

    await request(app.getHttpServer())
      .post('/api/v1/transactions')
      .set('Authorization', 'Bearer owner-token')
      .send({
        type: 'EXPENSE',
        category: 'Belanja Bahan',
        amount: 175000,
        note: 'Minyak dan beras',
      })
      .expect(201);

    const res = await request(app.getHttpServer())
      .get('/api/v1/transactions?period=monthly')
      .set('Authorization', 'Bearer owner-token')
      .expect(200);

    expect(res.body.success).toBe(true);
    expect(res.body.data).toMatchObject({
      period: 'monthly',
      totalIncome: 500000,
      totalExpense: 175000,
      grossProfit: 325000,
      pagination: { page: 1, limit: 20, total: 2, totalPages: 1 },
    });
    expect(res.body.data.items).toHaveLength(2);
  });

  it('enforces RBAC for STAFF: blocks GET/DELETE ledger and non-shift EXPENSE, allows INCOME and shift EXPENSE', async () => {
    await request(app.getHttpServer())
      .get('/api/v1/transactions')
      .set('Authorization', 'Bearer staff-token')
      .expect(403);

    // Staff can record INCOME
    const incomeRes = await request(app.getHttpServer())
      .post('/api/v1/transactions')
      .set('Authorization', 'Bearer staff-token')
      .send({
        type: 'INCOME',
        category: 'Penjualan Harian',
        amount: 85000,
      })
      .expect(201);

    // Staff can record shift-level EXPENSE
    await request(app.getHttpServer())
      .post('/api/v1/transactions')
      .set('Authorization', 'Bearer staff-token')
      .send({
        type: 'EXPENSE',
        category: 'Pengeluaran Shift',
        amount: 20000,
        note: 'Plastik kemasan',
      })
      .expect(201);

    // Staff CANNOT record general owner-level EXPENSE
    const blockedExpense = await request(app.getHttpServer())
      .post('/api/v1/transactions')
      .set('Authorization', 'Bearer staff-token')
      .send({
        type: 'EXPENSE',
        category: 'Sewa Ruko Tahunan',
        amount: 12000000,
      })
      .expect(403);
    expect(blockedExpense.body.error.code).toBe('STAFF_EXPENSE_RESTRICTED');

    // Staff CANNOT delete transactions
    await request(app.getHttpServer())
      .delete(`/api/v1/transactions/${incomeRes.body.data.id}`)
      .set('Authorization', 'Bearer staff-token')
      .expect(403);
  });

  it('clamps history window to 5 months on FREE tier and allows full history on PREMIUM', async () => {
    const freeRes = await request(app.getHttpServer())
      .get('/api/v1/transactions?startDate=2024-01-01')
      .set('Authorization', 'Bearer owner-token')
      .expect(200);

    expect(freeRes.body.data.range.retentionClamped).toBe(true);

    business.tier = BusinessTier.PREMIUM;

    const premiumRes = await request(app.getHttpServer())
      .get('/api/v1/transactions?startDate=2024-01-01')
      .set('Authorization', 'Bearer owner-token')
      .expect(200);

    expect(premiumRes.body.data.range.retentionClamped).toBe(false);
  });

  it('protects auto-generated FIFO sale transactions from deletion (409) and enforces 402 Freemium cap', async () => {
    const manual = await request(app.getHttpServer())
      .post('/api/v1/transactions')
      .set('Authorization', 'Bearer owner-token')
      .send({ type: 'INCOME', category: 'Lainnya', amount: 10000 })
      .expect(201);

    // Owner deletes manual transaction cleanly
    await request(app.getHttpServer())
      .delete(`/api/v1/transactions/${manual.body.data.id}`)
      .set('Authorization', 'Bearer owner-token')
      .expect(200);

    // Seed an auto-from-sale transaction -> 409 on delete
    const autoSaleId = nextUuid();
    transactions.push({
      id: autoSaleId,
      businessId: business.id,
      createdBy: ownerUser.id,
      type: TransactionType.INCOME,
      category: 'Penjualan',
      amount: 50000,
      note: 'Auto FIFO',
      transactionDate: new Date(),
      isAutoFromSale: true,
      createdAt: new Date(),
    });

    const lockedRes = await request(app.getHttpServer())
      .delete(`/api/v1/transactions/${autoSaleId}`)
      .set('Authorization', 'Bearer owner-token')
      .expect(409);
    expect(lockedRes.body.error.code).toBe('AUTO_SALE_TRANSACTION_LOCKED');

    // Freemium cap hit (1 tx already exists today, limit = 1 -> 402)
    business.dailyTxLimit = 1;
    const paywall = await request(app.getHttpServer())
      .post('/api/v1/transactions')
      .set('Authorization', 'Bearer owner-token')
      .send({ type: 'INCOME', category: 'Penjualan', amount: 25000 })
      .expect(402);

    expect(paywall.body.error.code).toBe('TIER_LIMIT_EXCEEDED');
  });
});

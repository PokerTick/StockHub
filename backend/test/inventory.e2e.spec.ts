import { INestApplication } from '@nestjs/common';
import { Test } from '@nestjs/testing';
import {
  BusinessTier,
  BusinessType,
  MovementType,
  TransactionType,
  UserRole,
} from '@prisma/client';
import request from 'supertest';
import { configureApp } from '../src/app.bootstrap';
import { AppModule } from '../src/app.module';
import { PrismaService } from '../src/prisma/prisma.service';
import { SupabaseService } from '../src/supabase/supabase.service';

interface MockProduct {
  id: string;
  businessId: string;
  name: string;
  description: string | null;
  category: string | null;
  supplierName: string | null;
  buyPrice: number;
  sellPrice: number;
  lowStockThreshold: number;
  cachedTotalStock: number;
  imageUrl: string | null;
  isDeleted: boolean;
  createdAt: Date;
  updatedAt: Date;
}

interface MockBatch {
  id: string;
  productId: string;
  businessId: string;
  batchCode: string;
  qtyInitial: number;
  qtyRemaining: number;
  expiryDate: Date | null;
  receivedAt: Date;
}

interface MockMovement {
  id: string;
  businessId: string;
  productId: string;
  batchId: string;
  transactionId: string | null;
  movementType: MovementType;
  qtyChange: number;
  createdAt: Date;
}

interface MockTransaction {
  id: string;
  businessId: string;
  createdBy: string;
  type: TransactionType;
  category: string;
  amount: number;
  note: string | null;
  isAutoFromSale: boolean;
  createdAt: Date;
}

describe('StockHub Inventory & FIFO Sales API (e2e)', () => {
  let app: INestApplication;

  let products: Map<string, MockProduct>;
  let batches: Map<string, MockBatch>;
  let movements: MockMovement[];
  let transactions: MockTransaction[];
  let idCounter: number;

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

  const nextUuid = () => {
    idCounter += 1;
    return `30000000-0000-4000-8000-${String(idCounter).padStart(12, '0')}`;
  };

  const mockPrisma: Record<string, any> = {
    $connect: jest.fn().mockResolvedValue(undefined),
    $disconnect: jest.fn().mockResolvedValue(undefined),
    $transaction: jest.fn(async (cb: (tx: unknown) => Promise<unknown>): Promise<unknown> =>
      cb(mockPrisma),
    ),
    $queryRaw: jest.fn(
      async (sqlObj: { strings?: readonly string[]; values?: unknown[] }) => {
        const sql = (sqlObj?.strings ?? []).join(' ');
        const values = sqlObj?.values ?? [];

        if (sql.includes('FROM products')) {
          const [productId, businessId] = values as [string, string];
          const prod = products.get(productId);
          if (!prod || prod.businessId !== businessId || prod.isDeleted) {
            return [];
          }
          return [
            {
              id: prod.id,
              name: prod.name,
              sell_price: prod.sellPrice,
              low_stock_threshold: prod.lowStockThreshold,
              cached_total_stock: prod.cachedTotalStock,
            },
          ];
        }

        if (sql.includes('FROM product_batches')) {
          const [productId, businessId] = values as [string, string];
          return [...batches.values()]
            .filter(
              (b) =>
                b.productId === productId &&
                b.businessId === businessId &&
                b.qtyRemaining > 0,
            )
            .sort((a, b) => {
              if (a.expiryDate && b.expiryDate) {
                const diff = a.expiryDate.getTime() - b.expiryDate.getTime();
                if (diff !== 0) return diff;
              } else if (a.expiryDate && !b.expiryDate) {
                return -1;
              } else if (!a.expiryDate && b.expiryDate) {
                return 1;
              }
              return a.receivedAt.getTime() - b.receivedAt.getTime();
            })
            .map((b) => ({
              id: b.id,
              batch_code: b.batchCode,
              qty_remaining: b.qtyRemaining,
              expiry_date: b.expiryDate,
            }));
        }

        return [{ '?column?': 1 }];
      },
    ),
    user: {
      findUnique: jest.fn(async ({ where }: { where: { id: string } }) => {
        if (where.id === ownerUser.id) return ownerUser;
        if (where.id === staffUser.id) return staffUser;
        return null;
      }),
    },
    product: {
      create: jest.fn(async ({ data }: { data: Partial<MockProduct> }) => {
        const now = new Date();
        const prod: MockProduct = {
          id: nextUuid(),
          businessId: data.businessId!,
          name: data.name!,
          description: data.description ?? null,
          category: data.category ?? null,
          supplierName: data.supplierName ?? null,
          buyPrice: Number(data.buyPrice ?? 0),
          sellPrice: Number(data.sellPrice ?? 0),
          lowStockThreshold: data.lowStockThreshold ?? 5,
          cachedTotalStock: data.cachedTotalStock ?? 0,
          imageUrl: data.imageUrl ?? null,
          isDeleted: false,
          createdAt: now,
          updatedAt: now,
        };
        products.set(prod.id, prod);
        return prod;
      }),
      findMany: jest.fn(async ({ where }: { where: any }) => {
        return [...products.values()]
          .filter((p) => {
            if (where.businessId && p.businessId !== where.businessId) return false;
            if (where.isDeleted !== undefined && p.isDeleted !== where.isDeleted) return false;
            if (
              where.category?.equals &&
              (p.category ?? '').toLowerCase() !== where.category.equals.toLowerCase()
            ) {
              return false;
            }
            if (
              where.supplierName?.contains &&
              !(p.supplierName ?? '')
                .toLowerCase()
                .includes(where.supplierName.contains.toLowerCase())
            ) {
              return false;
            }
            if (where.OR) {
              const needle = where.OR[0]?.name?.contains?.toLowerCase() ?? '';
              const hay = [p.name, p.description, p.category, p.supplierName]
                .filter(Boolean)
                .join(' ')
                .toLowerCase();
              if (!hay.includes(needle)) return false;
            }
            return true;
          })
          .map((p) => {
            const activeWithExpiry = [...batches.values()]
              .filter(
                (b) => b.productId === p.id && b.qtyRemaining > 0 && b.expiryDate !== null,
              )
              .sort((a, b) => a.expiryDate!.getTime() - b.expiryDate!.getTime());
            return {
              ...p,
              batches: activeWithExpiry.slice(0, 1).map((b) => ({ expiryDate: b.expiryDate })),
            };
          });
      }),
      findFirst: jest.fn(async ({ where }: { where: any }) => {
        const found = [...products.values()].find(
          (p) =>
            (!where.id || p.id === where.id) &&
            (!where.businessId || p.businessId === where.businessId) &&
            (where.isDeleted === undefined || p.isDeleted === where.isDeleted),
        );
        if (!found) return null;
        const activeWithExpiry = [...batches.values()]
          .filter(
            (b) => b.productId === found.id && b.qtyRemaining > 0 && b.expiryDate !== null,
          )
          .sort((a, b) => a.expiryDate!.getTime() - b.expiryDate!.getTime());
        return {
          ...found,
          batches: activeWithExpiry.slice(0, 1).map((b) => ({ expiryDate: b.expiryDate })),
        };
      }),
      update: jest.fn(async ({ where, data }: { where: { id: string }; data: any }) => {
        const existing = products.get(where.id);
        if (!existing) throw new Error('Product not found');
        const nextStock =
          data.cachedTotalStock?.increment !== undefined
            ? existing.cachedTotalStock + data.cachedTotalStock.increment
            : data.cachedTotalStock ?? existing.cachedTotalStock;
        const updated: MockProduct = {
          ...existing,
          ...data,
          cachedTotalStock: nextStock,
          updatedAt: new Date(),
        };
        products.set(where.id, updated);
        return { ...updated, batches: [] };
      }),
    },
    productBatch: {
      create: jest.fn(async ({ data }: { data: Partial<MockBatch> }) => {
        const batch: MockBatch = {
          id: nextUuid(),
          productId: data.productId!,
          businessId: data.businessId!,
          batchCode: data.batchCode!,
          qtyInitial: data.qtyInitial!,
          qtyRemaining: data.qtyRemaining!,
          expiryDate: data.expiryDate ?? null,
          receivedAt: new Date(Date.now() + idCounter * 1000),
        };
        batches.set(batch.id, batch);
        return batch;
      }),
      findMany: jest.fn(async ({ where, include }: { where: any; include?: any }) => {
        return [...batches.values()]
          .filter((b) => {
            if (where.productId && b.productId !== where.productId) return false;
            if (where.businessId && b.businessId !== where.businessId) return false;
            if (where.qtyRemaining?.gt !== undefined && !(b.qtyRemaining > where.qtyRemaining.gt)) {
              return false;
            }
            if (where.product?.isDeleted === false) {
              const p = products.get(b.productId);
              if (!p || p.isDeleted) return false;
            }
            return true;
          })
          .sort((a, b) => {
            if (a.expiryDate && b.expiryDate) {
              const diff = a.expiryDate.getTime() - b.expiryDate.getTime();
              if (diff !== 0) return diff;
            } else if (a.expiryDate && !b.expiryDate) {
              return -1;
            } else if (!a.expiryDate && b.expiryDate) {
              return 1;
            }
            return a.receivedAt.getTime() - b.receivedAt.getTime();
          })
          .map((b) => {
            if (!include?.product) return b;
            const p = products.get(b.productId)!;
            return { ...b, product: { name: p.name, category: p.category } };
          });
      }),
      findFirst: jest.fn(async ({ where, include }: { where: any; include?: any }) => {
        const found = [...batches.values()].find((b) => {
          if (where.id && b.id !== where.id) return false;
          if (where.businessId && b.businessId !== where.businessId) return false;
          if (where.product?.isDeleted === false) {
            const p = products.get(b.productId);
            if (!p || p.isDeleted) return false;
          }
          return true;
        });
        if (!found) return null;
        return include?.product
          ? { ...found, product: products.get(found.productId)! }
          : found;
      }),
      update: jest.fn(async ({ where, data }: { where: { id: string }; data: Partial<MockBatch> }) => {
        const existing = batches.get(where.id);
        if (!existing) throw new Error('Batch not found');
        const updated = { ...existing, ...data };
        batches.set(where.id, updated);
        return updated;
      }),
    },
    stockMovement: {
      create: jest.fn(async ({ data }: { data: Partial<MockMovement> }) => {
        const m: MockMovement = {
          id: nextUuid(),
          businessId: data.businessId!,
          productId: data.productId!,
          batchId: data.batchId!,
          transactionId: data.transactionId ?? null,
          movementType: data.movementType!,
          qtyChange: data.qtyChange!,
          createdAt: new Date(),
        };
        movements.push(m);
        return m;
      }),
      findMany: jest.fn(async ({ where, take }: { where: any; take?: number }) => {
        return movements
          .filter((m) => {
            if (where.businessId && m.businessId !== where.businessId) return false;
            if (where.productId && m.productId !== where.productId) return false;
            if (where.movementType && m.movementType !== where.movementType) return false;
            return true;
          })
          .slice()
          .reverse()
          .slice(0, take ?? 50)
          .map((m) => {
            const p = products.get(m.productId)!;
            const b = batches.get(m.batchId)!;
            return {
              ...m,
              product: { name: p.name },
              batch: { batchCode: b.batchCode, expiryDate: b.expiryDate },
            };
          });
      }),
    },
    transaction: {
      create: jest.fn(async ({ data }: { data: Partial<MockTransaction> }) => {
        const tx: MockTransaction = {
          id: nextUuid(),
          businessId: data.businessId!,
          createdBy: data.createdBy!,
          type: data.type!,
          category: data.category!,
          amount: Number(data.amount!),
          note: data.note ?? null,
          isAutoFromSale: Boolean(data.isAutoFromSale),
          createdAt: new Date(),
        };
        transactions.push(tx);
        return tx;
      }),
      count: jest.fn(async ({ where }: { where: { businessId: string } }) => {
        return transactions.filter((t) => t.businessId === where.businessId).length;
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
    products = new Map();
    batches = new Map();
    movements = [];
    transactions = [];
    idCounter = 0;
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

  it('executes PRD FIFO accuracy test: Batch A (5, Dec 15) + Batch B (10, Dec 30), sell 7 -> A=0, B=8, INCOME=7*sellPrice', async () => {
    const createRes = await request(app.getHttpServer())
      .post('/api/v1/products')
      .set('Authorization', 'Bearer owner-token')
      .send({
        name: 'Susu UHT 1L',
        category: 'Minuman',
        supplierName: 'Distributor Segar',
        buyPrice: 15000,
        sellPrice: 25000,
        lowStockThreshold: 5,
      })
      .expect(201);

    const productId = createRes.body.data.id;
    expect(createRes.body.data).toMatchObject({
      unitMargin: 10000,
      stockStatus: 'OUT',
      cachedTotalStock: 0,
    });

    // Restock Batch B first (later expiry) and Batch A second (earlier expiry) to verify FEFO ordering
    const batchBRes = await request(app.getHttpServer())
      .post(`/api/v1/products/${productId}/restock`)
      .set('Authorization', 'Bearer staff-token')
      .send({ quantity: 10, expiryDate: '2026-12-30', batchCode: 'B-2026-12B' })
      .expect(201);

    const batchARes = await request(app.getHttpServer())
      .post(`/api/v1/products/${productId}/restock`)
      .set('Authorization', 'Bearer staff-token')
      .send({ quantity: 5, expiryDate: '2026-12-15', batchCode: 'B-2026-12A' })
      .expect(201);

    expect(batchARes.body.data.remainingProductStock).toBe(15);

    // Sell 7 pcs
    const saleRes = await request(app.getHttpServer())
      .post('/api/v1/sales')
      .set('Authorization', 'Bearer staff-token')
      .send({
        productId,
        quantity: 7,
        note: 'Pesanan katering Ibu Sari',
      })
      .expect(201);

    expect(saleRes.body.success).toBe(true);
    expect(saleRes.body.data).toMatchObject({
      revenueRecorded: 175000,
      remainingProductStock: 8,
      lowStockTriggered: false,
      batchesDeducted: [
        {
          batchId: batchARes.body.data.batch.id,
          batchCode: 'B-2026-12A',
          expiryDate: '2026-12-15',
          qtyDeducted: 5,
        },
        {
          batchId: batchBRes.body.data.batch.id,
          batchCode: 'B-2026-12B',
          expiryDate: '2026-12-30',
          qtyDeducted: 2,
        },
      ],
    });

    // Verify batches remaining
    expect(batches.get(batchARes.body.data.batch.id)?.qtyRemaining).toBe(0);
    expect(batches.get(batchBRes.body.data.batch.id)?.qtyRemaining).toBe(8);
    expect(products.get(productId)?.cachedTotalStock).toBe(8);

    // Verify auto-created INCOME transaction
    expect(transactions).toHaveLength(1);
    expect(transactions[0]).toMatchObject({
      type: TransactionType.INCOME,
      amount: 175000,
      isAutoFromSale: true,
    });

    // Verify active batches list only returns Batch B (8 remaining)
    const batchesRes = await request(app.getHttpServer())
      .get(`/api/v1/products/${productId}/batches`)
      .set('Authorization', 'Bearer staff-token')
      .expect(200);

    expect(batchesRes.body.data.items).toHaveLength(1);
    expect(batchesRes.body.data.items[0]).toMatchObject({
      batchCode: 'B-2026-12B',
      qtyRemaining: 8,
    });
  });

  it('returns 409 Conflict when sale quantity exceeds available stock', async () => {
    const prod = await request(app.getHttpServer())
      .post('/api/v1/products')
      .set('Authorization', 'Bearer owner-token')
      .send({
        name: 'Kopi Sachet',
        buyPrice: 1000,
        sellPrice: 2000,
        initialStock: 3,
      })
      .expect(201);

    const conflict = await request(app.getHttpServer())
      .post('/api/v1/sales')
      .set('Authorization', 'Bearer staff-token')
      .send({
        productId: prod.body.data.id,
        quantity: 5,
      })
      .expect(409);

    expect(conflict.body.error.code).toBe('INSUFFICIENT_STOCK');
    expect(transactions).toHaveLength(0);
  });

  it('enforces RBAC: STAFF is blocked (403) from creating, updating, and deleting products', async () => {
    const prod = await request(app.getHttpServer())
      .post('/api/v1/products')
      .set('Authorization', 'Bearer owner-token')
      .send({
        name: 'Gula Pasir 1kg',
        buyPrice: 15000,
        sellPrice: 18500,
      })
      .expect(201);

    const productId = prod.body.data.id;

    await request(app.getHttpServer())
      .post('/api/v1/products')
      .set('Authorization', 'Bearer staff-token')
      .send({ name: 'Unauthorized Item', buyPrice: 1000, sellPrice: 2000 })
      .expect(403);

    await request(app.getHttpServer())
      .patch(`/api/v1/products/${productId}`)
      .set('Authorization', 'Bearer staff-token')
      .send({ sellPrice: 99999 })
      .expect(403);

    await request(app.getHttpServer())
      .delete(`/api/v1/products/${productId}`)
      .set('Authorization', 'Bearer staff-token')
      .expect(403);

    // Owner soft-deletes cleanly
    await request(app.getHttpServer())
      .delete(`/api/v1/products/${productId}`)
      .set('Authorization', 'Bearer owner-token')
      .expect(200);

    expect(products.get(productId)?.isDeleted).toBe(true);
  });

  it('supports filtering by status alias (menipis -> LOW) and enforces 402 Freemium cap on POST /sales', async () => {
    const prod = await request(app.getHttpServer())
      .post('/api/v1/products')
      .set('Authorization', 'Bearer owner-token')
      .send({
        name: 'Beras 5kg',
        category: 'Sembako',
        supplierName: 'Grosir Makmur',
        buyPrice: 60000,
        sellPrice: 68000,
        lowStockThreshold: 5,
        initialStock: 3,
      })
      .expect(201);

    const listLow = await request(app.getHttpServer())
      .get('/api/v1/products?status=menipis&search=beras')
      .set('Authorization', 'Bearer owner-token')
      .expect(200);

    expect(listLow.body.data.items).toHaveLength(1);
    expect(listLow.body.data.items[0].stockStatus).toBe('LOW');

    // Simulate Freemium daily limit reached (1 tx limit)
    business.dailyTxLimit = 1;

    await request(app.getHttpServer())
      .post('/api/v1/sales')
      .set('Authorization', 'Bearer owner-token')
      .send({ productId: prod.body.data.id, quantity: 1 })
      .expect(201);

    const paywall = await request(app.getHttpServer())
      .post('/api/v1/sales')
      .set('Authorization', 'Bearer owner-token')
      .send({ productId: prod.body.data.id, quantity: 1 })
      .expect(402);

    expect(paywall.body.error.code).toBe('TIER_LIMIT_EXCEEDED');
  });

  it('supports Feature H /inventory/restock, cross-product /inventory/batches expiry filtering, batch EXPIRED write-off, and /inventory/movements', async () => {
    const prod = await request(app.getHttpServer())
      .post('/api/v1/products')
      .set('Authorization', 'Bearer owner-token')
      .send({
        name: 'Roti Tawar',
        category: 'Makanan',
        buyPrice: 10000,
        sellPrice: 15000,
        lowStockThreshold: 3,
      })
      .expect(201);

    const productId = prod.body.data.id;

    // Restock via Feature H endpoint POST /api/v1/inventory/restock (expiring soon -> DANGER)
    const soonDate = new Date(Date.now() + 2 * 24 * 60 * 60 * 1000)
      .toISOString()
      .slice(0, 10);
    const safeDate = new Date(Date.now() + 60 * 24 * 60 * 60 * 1000)
      .toISOString()
      .slice(0, 10);

    const restockSoon = await request(app.getHttpServer())
      .post('/api/v1/inventory/restock')
      .set('Authorization', 'Bearer staff-token')
      .send({
        productId,
        quantity: 6,
        expiryDate: soonDate,
        batchCode: 'RT-SOON',
      })
      .expect(201);

    await request(app.getHttpServer())
      .post('/api/v1/inventory/restock')
      .set('Authorization', 'Bearer staff-token')
      .send({
        productId,
        quantity: 10,
        expiryDate: safeDate,
        batchCode: 'RT-SAFE',
      })
      .expect(201);

    // Filter cross-product batches by Indonesian alias 'merah' -> DANGER
    const dangerBatches = await request(app.getHttpServer())
      .get('/api/v1/inventory/batches?expiryLevel=merah')
      .set('Authorization', 'Bearer staff-token')
      .expect(200);

    expect(dangerBatches.body.data.total).toBe(1);
    expect(dangerBatches.body.data.items[0]).toMatchObject({
      batchCode: 'RT-SOON',
      productName: 'Roti Tawar',
      expiryLevel: 'DANGER',
    });

    const soonBatchId = restockSoon.body.data.batch.id;

    // STAFF cannot adjust/write-off batches (403)
    await request(app.getHttpServer())
      .patch(`/api/v1/inventory/batches/${soonBatchId}/adjust`)
      .set('Authorization', 'Bearer staff-token')
      .send({ newQtyRemaining: 0, reason: 'EXPIRED' })
      .expect(403);

    // OWNER writes off expired batch (6 -> 0)
    const adjustRes = await request(app.getHttpServer())
      .patch(`/api/v1/inventory/batches/${soonBatchId}/adjust`)
      .set('Authorization', 'Bearer owner-token')
      .send({ newQtyRemaining: 0, reason: 'EXPIRED' })
      .expect(200);

    expect(adjustRes.body.data).toMatchObject({
      qtyChange: -6,
      remainingProductStock: 10,
      stockStatus: 'SAFE',
    });

    // Audit trail reflects EXPIRED movement
    const movementsRes = await request(app.getHttpServer())
      .get(`/api/v1/inventory/movements?productId=${productId}&type=EXPIRED`)
      .set('Authorization', 'Bearer owner-token')
      .expect(200);

    expect(movementsRes.body.data.total).toBe(1);
    expect(movementsRes.body.data.items[0]).toMatchObject({
      batchCode: 'RT-SOON',
      movementType: MovementType.EXPIRED,
      qtyChange: -6,
    });
  });
});

import 'dotenv/config';
import {
  BusinessTier,
  BusinessType,
  GuideItemType,
  GuideStatus,
  MovementType,
  PrismaClient,
  TransactionType,
  UserRole,
} from '@prisma/client';
import { createClient, SupabaseClient } from '@supabase/supabase-js';

const prisma = new PrismaClient();

const DEMO_BUSINESS_NAME = 'Toko Berkah Utama';

const OWNER_SEED = {
  fullName: 'Budi Santoso',
  email: process.env.SEED_OWNER_EMAIL || 'owner@stockhub.id',
  phone: process.env.SEED_OWNER_PHONE || '+6281234567890',
  password: process.env.SEED_OWNER_PASSWORD || 'Owner1234!',
  role: UserRole.OWNER,
};

const STAFF_SEED = {
  fullName: 'Andi Kasir',
  email: process.env.SEED_STAFF_EMAIL || 'staff@stockhub.id',
  phone: process.env.SEED_STAFF_PHONE || '+6281298765432',
  password: process.env.SEED_STAFF_PASSWORD || 'Staff1234!',
  role: UserRole.STAFF,
};

function createSupabaseAdmin(): SupabaseClient {
  const url = process.env.SUPABASE_URL;
  const serviceRoleKey = process.env.SUPABASE_SERVICE_ROLE_KEY;
  if (!url || !serviceRoleKey) {
    throw new Error(
      'Missing SUPABASE_URL or SUPABASE_SERVICE_ROLE_KEY in backend/.env',
    );
  }
  return createClient(url, serviceRoleKey, {
    auth: {
      autoRefreshToken: false,
      persistSession: false,
    },
  });
}

async function ensureSupabaseAuthUser(
  supabase: SupabaseClient,
  account: {
    fullName: string;
    email: string;
    phone: string;
    password: string;
    role: UserRole;
  },
): Promise<string> {
  const { data: listData, error: listError } =
    await supabase.auth.admin.listUsers({ page: 1, perPage: 200 });

  if (listError) {
    throw new Error(`Failed to list Supabase auth users: ${listError.message}`);
  }

  const existing = listData.users.find(
    (u) => u.email?.toLowerCase() === account.email.toLowerCase(),
  );

  if (existing) {
    // Ensure password & email_confirm stay synced with seed credentials.
    await supabase.auth.admin.updateUserById(existing.id, {
      password: account.password,
      email_confirm: true,
      user_metadata: {
        fullName: account.fullName,
        phone: account.phone,
        role: account.role,
      },
    });
    return existing.id;
  }

  const { data: created, error: createError } =
    await supabase.auth.admin.createUser({
      email: account.email,
      password: account.password,
      email_confirm: true,
      user_metadata: {
        fullName: account.fullName,
        phone: account.phone,
        role: account.role,
      },
    });

  if (createError || !created.user) {
    throw new Error(
      `Failed to create Supabase auth user (${account.email}): ${createError?.message ?? 'unknown error'}`,
    );
  }

  return created.user.id;
}

function daysFromToday(offsetDays: number): Date {
  const d = new Date();
  d.setUTCHours(0, 0, 0, 0);
  d.setUTCDate(d.getUTCDate() + offsetDays);
  return d;
}

function daysAgoAt(daysAgo: number, utcHour: number): Date {
  const d = new Date();
  d.setUTCDate(d.getUTCDate() - daysAgo);
  d.setUTCHours(utcHour, 0, 0, 0);
  return d;
}

async function seedDemoBusinessData(
  businessId: string,
  ownerId: string,
  staffId: string,
): Promise<boolean> {
  const existingProductCount = await prisma.product.count({
    where: { businessId },
  });

  if (existingProductCount > 0) {
    return false;
  }

  // 1. Seed 6 Indonesian UMKM products with realistic batches (DANGER, WARNING, SAFE, null)
  const productSpecs = [
    {
      name: 'Aqua Botol 600ml',
      description: 'Air mineral kemasan botol 600ml',
      category: 'Minuman',
      supplierName: 'Agen Air Sejahtera',
      buyPrice: 2800,
      sellPrice: 3500,
      lowStockThreshold: 10,
      batches: [
        { code: 'AQ-2026-01', qty: 12, expiry: daysFromToday(2) }, // DANGER (<= 3 days)
        { code: 'AQ-2026-02', qty: 36, expiry: daysFromToday(90) }, // SAFE
      ],
      avgSalesEvery2Days: 8,
    },
    {
      name: 'Indomie Goreng Spesial',
      description: 'Mie instan goreng favorit pelanggan',
      category: 'Makanan',
      supplierName: 'Grosir Makmur',
      buyPrice: 2400,
      sellPrice: 3500,
      lowStockThreshold: 10,
      batches: [
        { code: 'IM-2026-01', qty: 18, expiry: daysFromToday(10) }, // WARNING (<= 14 days)
      ],
      avgSalesEvery2Days: 6,
    },
    {
      name: 'Beras Ramos Premium 5kg',
      description: 'Beras pulen kualitas premium 5kg',
      category: 'Sembako',
      supplierName: 'Grosir Makmur',
      buyPrice: 61500,
      sellPrice: 68000,
      lowStockThreshold: 5,
      batches: [{ code: 'BR-2026-01', qty: 3, expiry: null }], // LOW stock, non-perishable
      avgSalesEvery2Days: 1,
    },
    {
      name: 'Kecap Bango Pouch 220ml',
      description: 'Kecap manis kedelai hitam 220ml',
      category: 'Sembako',
      supplierName: 'Grosir Makmur',
      buyPrice: 9800,
      sellPrice: 11500,
      lowStockThreshold: 5,
      batches: [{ code: 'KB-2026-01', qty: 18, expiry: daysFromToday(120) }],
      avgSalesEvery2Days: 2,
    },
    {
      name: 'Minyak Goreng Filma 2L',
      description: 'Minyak goreng sawit pouch 2 liter',
      category: 'Sembako',
      supplierName: 'Distributor Sinar',
      buyPrice: 30500,
      sellPrice: 34000,
      lowStockThreshold: 6,
      batches: [{ code: 'MF-2026-01', qty: 24, expiry: daysFromToday(180) }],
      avgSalesEvery2Days: 3,
    },
    {
      name: 'Gula Pasir Gulaku 1kg',
      description: 'Gula pasir putih kemasan 1kg',
      category: 'Sembako',
      supplierName: 'Grosir Makmur',
      buyPrice: 16000,
      sellPrice: 18500,
      lowStockThreshold: 5,
      batches: [], // OUT of stock (0)
      avgSalesEvery2Days: 2,
    },
  ];

  for (const spec of productSpecs) {
    const currentStock = spec.batches.reduce((sum, b) => sum + b.qty, 0);

    const product = await prisma.product.create({
      data: {
        businessId,
        name: spec.name,
        description: spec.description,
        category: spec.category,
        supplierName: spec.supplierName,
        buyPrice: spec.buyPrice,
        sellPrice: spec.sellPrice,
        lowStockThreshold: spec.lowStockThreshold,
        cachedTotalStock: currentStock,
      },
    });

    // Historical sold-out batch (42 days ago) to power 6-week moving-average forecast (PRD Phase 5)
    const historicalTotalSold = spec.avgSalesEvery2Days * 21;
    const historicalBatch = await prisma.productBatch.create({
      data: {
        productId: product.id,
        businessId,
        batchCode: `HIST-${spec.name.slice(0, 2).toUpperCase()}-01`,
        qtyInitial: historicalTotalSold,
        qtyRemaining: 0,
        expiryDate: null,
        receivedAt: daysAgoAt(42, 2),
      },
    });

    await prisma.stockMovement.create({
      data: {
        businessId,
        productId: product.id,
        batchId: historicalBatch.id,
        movementType: MovementType.RESTOCK,
        qtyChange: historicalTotalSold,
        createdAt: daysAgoAt(42, 2),
      },
    });

    // Create 21 historical sales across 42 days (every 2 days)
    for (let dayOffset = 41; dayOffset >= 1; dayOffset -= 2) {
      const saleTime = daysAgoAt(dayOffset, 7);
      const revenue = spec.avgSalesEvery2Days * spec.sellPrice;

      const saleTx = await prisma.transaction.create({
        data: {
          businessId,
          createdBy: dayOffset % 4 === 1 ? staffId : ownerId,
          type: TransactionType.INCOME,
          category: 'Penjualan',
          amount: revenue,
          note: `Penjualan ${spec.name} (${spec.avgSalesEvery2Days})`,
          transactionDate: saleTime,
          isAutoFromSale: true,
          createdAt: saleTime,
        },
      });

      await prisma.stockMovement.create({
        data: {
          businessId,
          productId: product.id,
          batchId: historicalBatch.id,
          transactionId: saleTx.id,
          movementType: MovementType.SALE,
          qtyChange: -spec.avgSalesEvery2Days,
          createdAt: saleTime,
        },
      });
    }

    // Create current active batches + RESTOCK movements
    for (const batchSpec of spec.batches) {
      const batch = await prisma.productBatch.create({
        data: {
          productId: product.id,
          businessId,
          batchCode: batchSpec.code,
          qtyInitial: batchSpec.qty,
          qtyRemaining: batchSpec.qty,
          expiryDate: batchSpec.expiry,
          receivedAt: daysAgoAt(5, 3),
        },
      });

      await prisma.stockMovement.create({
        data: {
          businessId,
          productId: product.id,
          batchId: batch.id,
          movementType: MovementType.RESTOCK,
          qtyChange: batchSpec.qty,
          createdAt: daysAgoAt(5, 3),
        },
      });
    }
  }

  // 2. Seed sample manual operating expenses across the last 6 weeks
  const sampleExpenses = [
    { daysAgo: 35, category: 'Belanja Stok Bulanan', amount: 850000, note: 'Kulakan grosir bulan lalu', by: ownerId },
    { daysAgo: 21, category: 'Listrik & Air', amount: 275000, note: 'Tagihan listrik warung', by: ownerId },
    { daysAgo: 10, category: 'Belanja Stok', amount: 620000, note: 'Restok sembako mingguan', by: ownerId },
    { daysAgo: 2, category: 'Pengeluaran Shift', amount: 35000, note: 'Plastik kemasan & lakban', by: staffId },
  ];

  for (const exp of sampleExpenses) {
    const dt = daysAgoAt(exp.daysAgo, 4);
    await prisma.transaction.create({
      data: {
        businessId,
        createdBy: exp.by,
        type: TransactionType.EXPENSE,
        category: exp.category,
        amount: exp.amount,
        note: exp.note,
        transactionDate: dt,
        isAutoFromSale: false,
        createdAt: dt,
      },
    });
  }

  // 3. Seed sample UMKM guide & knowledge progress
  const guideItems: Array<{ itemType: GuideItemType; itemKey: string; status: GuideStatus }> = [
    { itemType: GuideItemType.STEP, itemKey: 's1-t1', status: GuideStatus.SELESAI },
    { itemType: GuideItemType.STEP, itemKey: 's1-t2', status: GuideStatus.SELESAI },
    { itemType: GuideItemType.STEP, itemKey: 's1-t3', status: GuideStatus.SELESAI },
    { itemType: GuideItemType.STEP, itemKey: 's2-t1', status: GuideStatus.SELESAI },
    { itemType: GuideItemType.ARTICLE, itemKey: 'g1', status: GuideStatus.SELESAI },
  ];

  for (const item of guideItems) {
    await prisma.guideProgress.upsert({
      where: {
        businessId_itemType_itemKey: {
          businessId,
          itemType: item.itemType,
          itemKey: item.itemKey,
        },
      },
      create: {
        businessId,
        itemType: item.itemType,
        itemKey: item.itemKey,
        status: item.status,
      },
      update: { status: item.status },
    });
  }

  return true;
}

async function main() {
  console.log('Seeding StockHub accounts & demo data...');

  const supabase = createSupabaseAdmin();

  // 1. Ensure both Supabase Auth accounts exist
  const ownerAuthId = await ensureSupabaseAuthUser(supabase, OWNER_SEED);
  const staffAuthId = await ensureSupabaseAuthUser(supabase, STAFF_SEED);

  // 2. Find or create demo business
  const existingOwner = await prisma.user.findUnique({
    where: { id: ownerAuthId },
    select: { businessId: true },
  });

  const business = existingOwner
    ? await prisma.business.findUniqueOrThrow({
        where: { id: existingOwner.businessId },
      })
    : await prisma.business.create({
        data: {
          name: DEMO_BUSINESS_NAME,
          businessType: BusinessType.GROCERY,
          hasExistingBusiness: true,
          tier: BusinessTier.FREE,
          dailyTxLimit: 150,
        },
      });

  // 3. Upsert OWNER (Admin) & STAFF (User) rows in PostgreSQL
  await prisma.user.upsert({
    where: { id: ownerAuthId },
    create: {
      id: ownerAuthId,
      businessId: business.id,
      fullName: OWNER_SEED.fullName,
      email: OWNER_SEED.email,
      phone: OWNER_SEED.phone,
      role: UserRole.OWNER,
      pdpConsentAt: new Date(),
    },
    update: {
      businessId: business.id,
      fullName: OWNER_SEED.fullName,
      email: OWNER_SEED.email,
      phone: OWNER_SEED.phone,
      role: UserRole.OWNER,
    },
  });

  await prisma.user.upsert({
    where: { id: staffAuthId },
    create: {
      id: staffAuthId,
      businessId: business.id,
      fullName: STAFF_SEED.fullName,
      email: STAFF_SEED.email,
      phone: STAFF_SEED.phone,
      role: UserRole.STAFF,
      pdpConsentAt: new Date(),
    },
    update: {
      businessId: business.id,
      fullName: STAFF_SEED.fullName,
      email: STAFF_SEED.email,
      phone: STAFF_SEED.phone,
      role: UserRole.STAFF,
    },
  });

  // 4. Seed 6 weeks of realistic UMKM demo data (idempotent: skips if products already exist)
  const seededDemoData = await seedDemoBusinessData(
    business.id,
    ownerAuthId,
    staffAuthId,
  );

  console.log('\nSeed complete!');
  console.log(`Business : ${business.name} (${business.id})`);
  console.log(
    `Demo Data: ${seededDemoData ? 'Created 6 products, batches, 6 weeks of sales/expenses & guide progress' : 'Already present (skipped)'}`,
  );
  console.log('\nLogin credentials (use email OR phone in POST /api/v1/auth/login):');
  console.log(
    `  [OWNER / Admin] email: ${OWNER_SEED.email} | phone: ${OWNER_SEED.phone} | password: ${OWNER_SEED.password}`,
  );
  console.log(
    `  [STAFF / User ] email: ${STAFF_SEED.email} | phone: ${STAFF_SEED.phone} | password: ${STAFF_SEED.password}`,
  );
}

main()
  .catch((error) => {
    console.error('Seed failed:', error);
    process.exit(1);
  })
  .finally(async () => {
    await prisma.$disconnect();
  });

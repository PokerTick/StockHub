import { INestApplication } from '@nestjs/common';
import { Test } from '@nestjs/testing';
import {
  BusinessTier,
  BusinessType,
  GuideItemType,
  GuideStatus,
  UserRole,
} from '@prisma/client';
import request from 'supertest';
import { configureApp } from '../src/app.bootstrap';
import { AppModule } from '../src/app.module';
import { PrismaService } from '../src/prisma/prisma.service';
import { SupabaseService } from '../src/supabase/supabase.service';

interface MockProgress {
  id: string;
  businessId: string;
  itemType: GuideItemType;
  itemKey: string;
  status: GuideStatus;
  updatedAt: Date;
}

describe('StockHub Guides & Knowledge API (e2e)', () => {
  let app: INestApplication;
  let progressStore: Map<string, MockProgress>;
  let idCounter: number;

  const business = {
    id: '10000000-0000-4000-8000-000000000001',
    name: 'Warung Berkah',
    businessType: BusinessType.FOOD,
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

  const compositeKey = (businessId: string, itemType: GuideItemType, itemKey: string) =>
    `${businessId}:${itemType}:${itemKey}`;

  const mockPrisma = {
    $connect: jest.fn().mockResolvedValue(undefined),
    $disconnect: jest.fn().mockResolvedValue(undefined),
    user: {
      findUnique: jest.fn(async ({ where }: { where: { id: string } }) =>
        where.id === ownerUser.id ? ownerUser : null,
      ),
    },
    guideProgress: {
      findMany: jest.fn(async ({ where }: { where: any }) =>
        [...progressStore.values()].filter(
          (p) =>
            p.businessId === where.businessId &&
            (!where.itemType || p.itemType === where.itemType),
        ),
      ),
      upsert: jest.fn(async ({ where, create, update }: any) => {
        const k = where.businessId_itemType_itemKey;
        const mapKey = compositeKey(k.businessId, k.itemType, k.itemKey);
        const existing = progressStore.get(mapKey);
        const now = new Date();
        const saved: MockProgress = existing
          ? { ...existing, status: update.status, updatedAt: now }
          : {
              id: `50000000-0000-4000-8000-${String(++idCounter).padStart(12, '0')}`,
              businessId: create.businessId,
              itemType: create.itemType,
              itemKey: create.itemKey,
              status: create.status,
              updatedAt: now,
            };
        progressStore.set(mapKey, saved);
        return saved;
      }),
      count: jest.fn(async ({ where }: { where: any }) =>
        [...progressStore.values()].filter(
          (p) =>
            p.businessId === where.businessId &&
            (!where.itemType || p.itemType === where.itemType) &&
            (!where.status || p.status === where.status),
        ).length,
      ),
    },
  };

  const mockSupabase = {
    verifyAccessToken: jest.fn(async (token: string) =>
      token === 'owner-token' ? { id: ownerUser.id } : null,
    ),
  };

  beforeEach(async () => {
    progressStore = new Map();
    idCounter = 0;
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

  it('returns 7 UMKM guide steps, updates checklist progress, and recalculates overallProgressPct', async () => {
    const initial = await request(app.getHttpServer())
      .get('/api/v1/guides/steps?businessType=kuliner')
      .set('Authorization', 'Bearer owner-token')
      .expect(200);

    expect(initial.body.data).toMatchObject({
      businessType: BusinessType.FOOD,
      completedSteps: 0,
      totalSteps: 7,
      overallProgressPct: 0,
      nextStep: { id: 's1', title: 'Ide Usaha' },
    });
    expect(initial.body.data.steps).toHaveLength(7);

    // Complete 1 task of step s1 -> s1 becomes SEDANG
    const taskUpdate = await request(app.getHttpServer())
      .patch('/api/v1/guides/progress')
      .set('Authorization', 'Bearer owner-token')
      .send({ itemType: 'STEP', itemKey: 's1-t1', status: 'SELESAI' })
      .expect(200);

    expect(taskUpdate.body.data).toMatchObject({
      itemKey: 's1-t1',
      status: GuideStatus.SELESAI,
      completedSteps: 0,
      overallProgressPct: 5,
    });

    // Complete whole step s1 -> completedSteps = 1, nextStep = s2
    const stepUpdate = await request(app.getHttpServer())
      .patch('/api/v1/guides/progress')
      .set('Authorization', 'Bearer owner-token')
      .send({ itemType: 'STEP', itemKey: 's1', status: 'SELESAI' })
      .expect(200);

    expect(stepUpdate.body.data).toMatchObject({
      completedSteps: 1,
      overallProgressPct: 14,
      nextStep: { id: 's2', title: 'Rencana Usaha' },
    });

    // Unknown step key -> 404
    await request(app.getHttpServer())
      .patch('/api/v1/guides/progress')
      .set('Authorization', 'Bearer owner-token')
      .send({ itemType: 'STEP', itemKey: 'unknown-step', status: 'SELESAI' })
      .expect(404);
  });

  it('serves 6 curated knowledge modules, filters by moduleId/category, and tracks ARTICLE completion', async () => {
    const allRes = await request(app.getHttpServer())
      .get('/api/v1/knowledge/modules')
      .set('Authorization', 'Bearer owner-token')
      .expect(200);

    expect(allRes.body.data.totalCount).toBe(6);
    expect(allRes.body.data.completedCount).toBe(0);

    // Mark article g1 completed
    const markRead = await request(app.getHttpServer())
      .patch('/api/v1/guides/progress')
      .set('Authorization', 'Bearer owner-token')
      .send({ itemType: 'ARTICLE', itemKey: 'g1', status: 'SELESAI' })
      .expect(200);

    expect(markRead.body.data).toMatchObject({
      completedArticles: 1,
      totalArticles: 6,
      overallProgressPct: 17,
    });

    // Fetch single module g1
    const singleRes = await request(app.getHttpServer())
      .get('/api/v1/knowledge/modules?moduleId=g1')
      .set('Authorization', 'Bearer owner-token')
      .expect(200);

    expect(singleRes.body.data.modules).toHaveLength(1);
    expect(singleRes.body.data.modules[0]).toMatchObject({
      id: 'g1',
      category: 'LEGAL',
      readTimeMinutes: 4,
      isCompleted: true,
      progress: 100,
    });
    expect(singleRes.body.data.modules[0].sections).toHaveLength(3);

    // Unknown moduleId -> 404
    await request(app.getHttpServer())
      .get('/api/v1/knowledge/modules?moduleId=g999')
      .set('Authorization', 'Bearer owner-token')
      .expect(404);
  });
});

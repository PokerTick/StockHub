import { INestApplication } from '@nestjs/common';
import { Test } from '@nestjs/testing';
import { BusinessTier, BusinessType, UserRole } from '@prisma/client';
import request from 'supertest';
import { configureApp } from '../src/app.bootstrap';
import { AppModule } from '../src/app.module';
import { PrismaService } from '../src/prisma/prisma.service';
import { SupabaseService } from '../src/supabase/supabase.service';

interface MockBusiness {
  id: string;
  name: string;
  businessType: BusinessType;
  hasExistingBusiness: boolean | null;
  tier: BusinessTier;
  dailyTxLimit: number;
  createdAt: Date;
  updatedAt: Date;
}

interface MockUser {
  id: string;
  businessId: string;
  fullName: string;
  email: string | null;
  phone: string | null;
  avatarUrl: string | null;
  role: UserRole;
  pdpConsentAt: Date | null;
  fcmToken: string | null;
  createdAt: Date;
  updatedAt: Date;
}

describe('StockHub Auth API (e2e)', () => {
  let app: INestApplication;

  let businesses: Map<string, MockBusiness>;
  let users: Map<string, MockUser>;
  let authUsers: Map<string, { id: string; email: string; password: string }>;
  let tokens: Map<string, string>;
  let refreshTokens: Map<string, string>;
  let idCounter: number;

  const nextUuid = () => {
    idCounter += 1;
    return `00000000-0000-4000-8000-${String(idCounter).padStart(12, '0')}`;
  };

  let failNextPrismaTx = false;

  const mockPrisma: Record<string, any> = {
    $connect: jest.fn().mockResolvedValue(undefined),
    $disconnect: jest.fn().mockResolvedValue(undefined),
    $queryRaw: jest.fn().mockResolvedValue([{ '?column?': 1 }]),
    $transaction: jest.fn(async (cb: (tx: unknown) => Promise<unknown>): Promise<unknown> => {
      if (failNextPrismaTx) {
        failNextPrismaTx = false;
        throw new Error('Simulated DB transaction failure');
      }
      return cb(mockPrisma);
    }),
    business: {
      create: jest.fn(async ({ data }: { data: Partial<MockBusiness> }) => {
        const now = new Date();
        const biz: MockBusiness = {
          id: nextUuid(),
          name: data.name ?? 'Usaha',
          businessType: data.businessType ?? BusinessType.OTHER,
          hasExistingBusiness: data.hasExistingBusiness ?? null,
          tier: data.tier ?? BusinessTier.FREE,
          dailyTxLimit: data.dailyTxLimit ?? 150,
          createdAt: now,
          updatedAt: now,
        };
        businesses.set(biz.id, biz);
        return biz;
      }),
      update: jest.fn(
        async ({ where, data }: { where: { id: string }; data: Partial<MockBusiness> }) => {
          const existing = businesses.get(where.id);
          if (!existing) throw new Error('Business not found');
          const updated = { ...existing, ...data, updatedAt: new Date() };
          businesses.set(where.id, updated);
          return updated;
        },
      ),
      findUniqueOrThrow: jest.fn(async ({ where }: { where: { id: string } }) => {
        const biz = businesses.get(where.id);
        if (!biz) throw new Error('Business not found');
        return biz;
      }),
      delete: jest.fn(async ({ where }: { where: { id: string } }) => {
        const biz = businesses.get(where.id);
        businesses.delete(where.id);
        for (const [uid, u] of users.entries()) {
          if (u.businessId === where.id) users.delete(uid);
        }
        return biz;
      }),
    },
    user: {
      create: jest.fn(async ({ data }: { data: Partial<MockUser> }) => {
        const now = new Date();
        const user: MockUser = {
          id: data.id ?? nextUuid(),
          businessId: data.businessId!,
          fullName: data.fullName!,
          email: data.email ?? null,
          phone: data.phone ?? null,
          avatarUrl: data.avatarUrl ?? null,
          role: data.role ?? UserRole.OWNER,
          pdpConsentAt: data.pdpConsentAt ?? null,
          fcmToken: data.fcmToken ?? null,
          createdAt: now,
          updatedAt: now,
        };
        users.set(user.id, user);
        return user;
      }),
      findUnique: jest.fn(
        async ({
          where,
          include,
        }: {
          where: { id?: string; phone?: string; email?: string };
          include?: { business?: boolean };
        }) => {
          let found: MockUser | undefined;
          if (where.id) {
            found = users.get(where.id);
          } else if (where.phone) {
            found = [...users.values()].find((u) => u.phone === where.phone);
          } else if (where.email) {
            found = [...users.values()].find((u) => u.email === where.email);
          }
          if (!found) return null;
          return include?.business
            ? { ...found, business: businesses.get(found.businessId)! }
            : found;
        },
      ),
      findFirst: jest.fn(
        async ({
          where,
        }: {
          where: {
            OR?: Array<{ email?: string; phone?: string }>;
            id?: string;
            businessId?: string;
            role?: UserRole;
          };
        }) => {
          return (
            [...users.values()].find((u) => {
              if (where.OR) {
                return where.OR.some(
                  (cond) =>
                    (cond.email && u.email === cond.email) ||
                    (cond.phone && u.phone === cond.phone),
                );
              }
              return (
                (!where.id || u.id === where.id) &&
                (!where.businessId || u.businessId === where.businessId) &&
                (!where.role || u.role === where.role)
              );
            }) ?? null
          );
        },
      ),
      findMany: jest.fn(
        async ({
          where,
        }: {
          where: { businessId?: string; role?: UserRole };
        }) => {
          return [...users.values()].filter(
            (u) =>
              (!where.businessId || u.businessId === where.businessId) &&
              (!where.role || u.role === where.role),
          );
        },
      ),
      update: jest.fn(
        async ({ where, data }: { where: { id: string }; data: Partial<MockUser> }) => {
          const existing = users.get(where.id);
          if (!existing) throw new Error('User not found');
          const updated = { ...existing, ...data, updatedAt: new Date() };
          users.set(where.id, updated);
          return updated;
        },
      ),
      delete: jest.fn(async ({ where }: { where: { id: string } }) => {
        const u = users.get(where.id);
        users.delete(where.id);
        return u;
      }),
    },
  };

  const mockSupabase = {
    createAuthUser: jest.fn(async ({ email, password }: { email: string; password: string }) => {
      const dup = [...authUsers.values()].find((a) => a.email === email);
      if (dup) {
        throw new Error('A user with this email address has already been registered');
      }
      const id = nextUuid();
      authUsers.set(id, { id, email, password });
      return { id, email };
    }),
    deleteAuthUser: jest.fn(async (userId: string) => {
      authUsers.delete(userId);
    }),
    signInWithPassword: jest.fn(async (email: string, password: string) => {
      const account = [...authUsers.values()].find(
        (a) => a.email === email && a.password === password,
      );
      if (!account) return null;
      const accessToken = `access-${account.id}-${Date.now()}`;
      const refreshToken = `refresh-${account.id}-${Date.now()}`;
      tokens.set(accessToken, account.id);
      refreshTokens.set(refreshToken, account.id);
      return {
        user: { id: account.id, email: account.email },
        session: {
          access_token: accessToken,
          refresh_token: refreshToken,
          expires_at: Math.floor(Date.now() / 1000) + 3600,
        },
      };
    }),
    refreshSession: jest.fn(async (refreshToken: string) => {
      const userId = refreshTokens.get(refreshToken);
      if (!userId) return null;
      const newAccess = `access-refreshed-${userId}`;
      const newRefresh = `refresh-rotated-${userId}`;
      tokens.set(newAccess, userId);
      refreshTokens.set(newRefresh, userId);
      return {
        access_token: newAccess,
        refresh_token: newRefresh,
        expires_at: Math.floor(Date.now() / 1000) + 3600,
      };
    }),
    verifyAccessToken: jest.fn(async (accessToken: string) => {
      const userId = tokens.get(accessToken);
      if (!userId) return null;
      const account = authUsers.get(userId);
      return account ? { id: account.id, email: account.email } : null;
    }),
    signOutUser: jest.fn(async (accessToken: string) => {
      tokens.delete(accessToken);
    }),
  };

  beforeEach(async () => {
    businesses = new Map();
    users = new Map();
    authUsers = new Map();
    tokens = new Map();
    refreshTokens = new Map();
    idCounter = 0;
    failNextPrismaTx = false;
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

  it('GET /api/v1/health returns connected status publicly', async () => {
    const res = await request(app.getHttpServer())
      .get('/api/v1/health')
      .expect(200);

    expect(res.body).toMatchObject({
      success: true,
      data: {
        status: 'ok',
        db: 'connected',
      },
    });
  });

  it('registers with Indonesian phone + UU PDP consent, logs in, refreshes, and completes onboarding', async () => {
    const registerRes = await request(app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({
        fullName: 'Budi Santoso',
        phone: '0812-3456-7890',
        password: 'Password123!',
        pdpConsent: true,
      })
      .expect(201);

    expect(registerRes.body.success).toBe(true);
    expect(registerRes.body.data.accessToken).toBeDefined();
    expect(registerRes.body.data.refreshToken).toBeDefined();
    expect(registerRes.body.data.user).toMatchObject({
      fullName: 'Budi Santoso',
      phone: '+6281234567890',
      email: null,
      role: UserRole.OWNER,
    });
    expect(registerRes.body.data.user.pdpConsentAt).toBeTruthy();
    expect(registerRes.body.data.business).toMatchObject({
      name: 'Usaha Budi Santoso',
      tier: BusinessTier.FREE,
      dailyTxLimit: 150,
    });
    expect(registerRes.body.data.onboardingCompleted).toBe(false);

    // Login using normalized/unnormalized phone via identifier
    const loginRes = await request(app.getHttpServer())
      .post('/api/v1/auth/login')
      .send({
        identifier: '81234567890',
        password: 'Password123!',
      })
      .expect(200);

    const ownerToken = loginRes.body.data.accessToken;
    const ownerRefresh = loginRes.body.data.refreshToken;
    expect(ownerToken).toBeDefined();

    // Complete onboarding using Indonesian alias ("kuliner" -> FOOD)
    const onboardingRes = await request(app.getHttpServer())
      .patch('/api/v1/profile/onboarding')
      .set('Authorization', `Bearer ${ownerToken}`)
      .send({
        hasExistingBusiness: true,
        businessType: 'kuliner',
        businessName: 'Warung Berkah Budi',
      })
      .expect(200);

    expect(onboardingRes.body.data.business).toMatchObject({
      name: 'Warung Berkah Budi',
      businessType: BusinessType.FOOD,
      hasExistingBusiness: true,
    });
    expect(onboardingRes.body.data.onboardingCompleted).toBe(true);

    // Refresh session
    const refreshRes = await request(app.getHttpServer())
      .post('/api/v1/auth/refresh')
      .send({ refreshToken: ownerRefresh })
      .expect(200);

    expect(refreshRes.body.data.accessToken).toContain('access-refreshed-');

    // Logout revokes token
    await request(app.getHttpServer())
      .post('/api/v1/auth/logout')
      .set('Authorization', `Bearer ${ownerToken}`)
      .expect(200);

    await request(app.getHttpServer())
      .get('/api/v1/profile')
      .set('Authorization', `Bearer ${ownerToken}`)
      .expect(401);
  });

  it('rejects registration without UU PDP consent or with unexpected privileged fields', async () => {
    const noConsent = await request(app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({
        fullName: 'Siti Rahma',
        phone: '081312345678',
        password: 'Password123!',
        pdpConsent: false,
      })
      .expect(400);

    expect(noConsent.body.success).toBe(false);
    expect(noConsent.body.error.code).toBe('VALIDATION_ERROR');

    // Mass-assignment / IDOR defense: forbids extra fields like role or businessId
    await request(app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({
        fullName: 'Siti Rahma',
        phone: '081312345678',
        password: 'Password123!',
        pdpConsent: true,
        role: 'OWNER',
        businessId: '00000000-0000-4000-8000-000000000999',
      })
      .expect(400);
  });

  it('rolls back Supabase auth user if database transaction fails during registration', async () => {
    failNextPrismaTx = true;

    await request(app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({
        fullName: 'Rollback Test',
        email: 'rollback@umkm.id',
        password: 'Password123!',
        pdpConsent: true,
      })
      .expect(500);

    expect(mockSupabase.createAuthUser).toHaveBeenCalledTimes(1);
    expect(mockSupabase.deleteAuthUser).toHaveBeenCalledTimes(1);
    expect(authUsers.size).toBe(0);
  });

  it('enforces RBAC: Owner creates Staff; Staff is blocked (403) from Owner endpoints', async () => {
    const reg = await request(app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({
        fullName: 'Owner Toko',
        email: 'owner@toko.id',
        password: 'OwnerPassword1!',
        businessName: 'Toko Makmur',
        pdpConsent: true,
      })
      .expect(201);

    const ownerToken = reg.body.data.accessToken;
    const businessId = reg.body.data.business.id;

    // Owner creates Staff account
    const createStaffRes = await request(app.getHttpServer())
      .post('/api/v1/business/staff')
      .set('Authorization', `Bearer ${ownerToken}`)
      .send({
        fullName: 'Kasir Andi',
        email: 'andi@toko.id',
        tempPassword: 'StaffPassword1!',
      })
      .expect(201);

    const staffId = createStaffRes.body.data.user.id;
    expect(createStaffRes.body.data.user).toMatchObject({
      fullName: 'Kasir Andi',
      role: UserRole.STAFF,
      businessId,
    });

    // Staff logs in
    const staffLogin = await request(app.getHttpServer())
      .post('/api/v1/auth/login')
      .send({
        identifier: 'andi@toko.id',
        password: 'StaffPassword1!',
      })
      .expect(200);

    const staffToken = staffLogin.body.data.accessToken;

    // Staff can read own profile
    const staffProfile = await request(app.getHttpServer())
      .get('/api/v1/profile')
      .set('Authorization', `Bearer ${staffToken}`)
      .expect(200);
    expect(staffProfile.body.data.user.role).toBe(UserRole.STAFF);

    // Staff CANNOT access Owner-only routes (403 Forbidden)
    const forbiddenOnboarding = await request(app.getHttpServer())
      .patch('/api/v1/profile/onboarding')
      .set('Authorization', `Bearer ${staffToken}`)
      .send({ hasExistingBusiness: true, businessType: 'GROCERY' })
      .expect(403);
    expect(forbiddenOnboarding.body.error.code).toBe('FORBIDDEN');

    await request(app.getHttpServer())
      .get('/api/v1/business/staff')
      .set('Authorization', `Bearer ${staffToken}`)
      .expect(403);

    await request(app.getHttpServer())
      .post('/api/v1/business/staff')
      .set('Authorization', `Bearer ${staffToken}`)
      .send({
        fullName: 'Unauthorized Staff',
        email: 'rogue@toko.id',
        tempPassword: 'Password123!',
      })
      .expect(403);

    // Staff cannot rename business
    await request(app.getHttpServer())
      .patch('/api/v1/profile')
      .set('Authorization', `Bearer ${staffToken}`)
      .send({ businessName: 'Hijacked Name' })
      .expect(403);

    // Owner lists and deletes Staff
    const listRes = await request(app.getHttpServer())
      .get('/api/v1/business/staff')
      .set('Authorization', `Bearer ${ownerToken}`)
      .expect(200);
    expect(listRes.body.data.items).toHaveLength(1);

    await request(app.getHttpServer())
      .delete(`/api/v1/business/staff/${staffId}`)
      .set('Authorization', `Bearer ${ownerToken}`)
      .expect(200);

    expect(mockSupabase.deleteAuthUser).toHaveBeenCalledWith(staffId);
  });

  it('prevents cross-tenant staff deletion (IDOR protection)', async () => {
    const ownerA = await request(app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({
        fullName: 'Owner Alpha',
        email: 'alpha@toko.id',
        password: 'Password123!',
        pdpConsent: true,
      })
      .expect(201);

    const ownerB = await request(app.getHttpServer())
      .post('/api/v1/auth/register')
      .send({
        fullName: 'Owner Beta',
        email: 'beta@toko.id',
        password: 'Password123!',
        pdpConsent: true,
      })
      .expect(201);

    const staffA = await request(app.getHttpServer())
      .post('/api/v1/business/staff')
      .set('Authorization', `Bearer ${ownerA.body.data.accessToken}`)
      .send({
        fullName: 'Staff Alpha',
        email: 'staff.alpha@toko.id',
        tempPassword: 'Password123!',
      })
      .expect(201);

    // Owner B attempts to delete Owner A's staff -> 404 Not Found
    await request(app.getHttpServer())
      .delete(`/api/v1/business/staff/${staffA.body.data.user.id}`)
      .set('Authorization', `Bearer ${ownerB.body.data.accessToken}`)
      .expect(404);
  });
});

import { INestApplication } from '@nestjs/common';
import { Test } from '@nestjs/testing';
import request from 'supertest';
import { configureApp } from '../src/app.bootstrap';
import { AppModule } from '../src/app.module';
import { PrismaService } from '../src/prisma/prisma.service';
import { SupabaseService } from '../src/supabase/supabase.service';

describe('Swagger OpenAPI Docs (e2e)', () => {
  let app: INestApplication;

  beforeAll(async () => {
    const moduleRef = await Test.createTestingModule({
      imports: [AppModule],
    })
      .overrideProvider(PrismaService)
      .useValue({
        $connect: jest.fn().mockResolvedValue(undefined),
        $disconnect: jest.fn().mockResolvedValue(undefined),
      })
      .overrideProvider(SupabaseService)
      .useValue({})
      .compile();

    app = moduleRef.createNestApplication();
    configureApp(app);
    await app.init();
  });

  afterAll(async () => {
    await app.close();
  });

  it('serves OpenAPI JSON at /api/docs-json with Bearer auth and all module paths', async () => {
    const res = await request(app.getHttpServer())
      .get('/api/docs-json')
      .expect(200);

    expect(res.body.info.title).toBe('StockHub API');
    expect(res.body.components.securitySchemes.bearer).toMatchObject({
      type: 'http',
      scheme: 'bearer',
    });

    const paths = Object.keys(res.body.paths);
    expect(paths).toEqual(
      expect.arrayContaining([
        '/api/v1/health',
        '/api/v1/auth/register',
        '/api/v1/auth/login',
        '/api/v1/profile',
        '/api/v1/profile/onboarding',
        '/api/v1/business/staff',
        '/api/v1/dashboard',
        '/api/v1/products',
        '/api/v1/products/{id}/restock',
        '/api/v1/inventory/restock',
        '/api/v1/inventory/batches',
        '/api/v1/sales',
        '/api/v1/transactions',
        '/api/v1/guides/steps',
        '/api/v1/guides/progress',
        '/api/v1/knowledge/modules',
        '/api/v1/analytics/overview',
        '/api/v1/analytics/forecast',
        '/api/v1/alerts/summary',
        '/api/v1/export/csv',
        '/api/v1/billing/status',
        '/api/v1/billing/upgrade-sandbox',
      ]),
    );
  });
});

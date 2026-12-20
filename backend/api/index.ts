import 'reflect-metadata';
import { NestFactory } from '@nestjs/core';
import { ExpressAdapter } from '@nestjs/platform-express';
import express, { Request, Response } from 'express';
import { configureApp } from '../src/app.bootstrap';
import { AppModule } from '../src/app.module';

let cachedServerPromise: Promise<express.Express> | null = null;

async function getServer(): Promise<express.Express> {
  if (!cachedServerPromise) {
    cachedServerPromise = (async () => {
      const expressApp = express();
      expressApp.set('trust proxy', 1);

      const app = await NestFactory.create(
        AppModule,
        new ExpressAdapter(expressApp),
      );
      configureApp(app);
      await app.init();

      return expressApp;
    })().catch((error) => {
      cachedServerPromise = null;
      throw error;
    });
  }

  return cachedServerPromise;
}

export default async function handler(req: Request, res: Response) {
  const server = await getServer();
  return server(req, res);
}

import {
  CanActivate,
  ExecutionContext,
  HttpStatus,
  Injectable,
} from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { BusinessTier } from '@prisma/client';
import { PrismaService } from '../../prisma/prisma.service';
import { AppException } from '../exceptions/app.exception';
import { AuthenticatedRequest } from './jwt-auth.guard';

const JAKARTA_OFFSET_MS = 7 * 60 * 60 * 1000;

@Injectable()
export class FreemiumTierGuard implements CanActivate {
  constructor(
    private readonly prisma: PrismaService,
    private readonly configService: ConfigService,
  ) {}

  async canActivate(context: ExecutionContext): Promise<boolean> {
    const request = context.switchToHttp().getRequest<AuthenticatedRequest>();
    const user = request.user;

    if (!user || user.business.tier !== BusinessTier.FREE) {
      return true;
    }

    const envLimitRaw = this.configService.get<string>('DAILY_TX_LIMIT_OVERRIDE');
    const envLimit = envLimitRaw ? Number.parseInt(envLimitRaw, 10) : NaN;
    const dailyLimit =
      Number.isFinite(envLimit) && envLimit > 0
        ? envLimit
        : user.business.dailyTxLimit;

    const startOfTodayJakartaUtc = this.getStartOfTodayJakartaUtc();

    const todayCount = await this.prisma.transaction.count({
      where: {
        businessId: user.businessId,
        createdAt: { gte: startOfTodayJakartaUtc },
      },
    });

    if (todayCount >= dailyLimit) {
      throw new AppException(
        HttpStatus.PAYMENT_REQUIRED,
        'TIER_LIMIT_EXCEEDED',
        `Batas ${dailyLimit} transaksi harian akun Gratis tercapai. Upgrade ke Premium untuk lanjut.`,
      );
    }

    return true;
  }

  private getStartOfTodayJakartaUtc(): Date {
    const nowJakarta = new Date(Date.now() + JAKARTA_OFFSET_MS);
    const startOfDayJakarta = Date.UTC(
      nowJakarta.getUTCFullYear(),
      nowJakarta.getUTCMonth(),
      nowJakarta.getUTCDate(),
    );
    return new Date(startOfDayJakarta - JAKARTA_OFFSET_MS);
  }
}

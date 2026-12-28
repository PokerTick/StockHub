import { Injectable } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { BusinessTier } from '@prisma/client';
import { AuthUser } from '../../common/interfaces/auth-user.interface';
import { PrismaService } from '../../prisma/prisma.service';
import { BillingPlan, UpgradeSandboxDto } from './dto/upgrade-sandbox.dto';

const JAKARTA_OFFSET_MS = 7 * 60 * 60 * 1000;
const FREE_RETENTION_MONTHS = 5;

@Injectable()
export class BillingService {
  constructor(
    private readonly prisma: PrismaService,
    private readonly configService: ConfigService,
  ) {}

  async getStatus(currentUser: AuthUser) {
    const isFree = currentUser.business.tier === BusinessTier.FREE;
    const envLimitRaw = this.configService.get<string>('DAILY_TX_LIMIT_OVERRIDE');
    const envLimit = envLimitRaw ? Number.parseInt(envLimitRaw, 10) : NaN;
    const effectiveDailyLimit =
      Number.isFinite(envLimit) && envLimit > 0
        ? envLimit
        : currentUser.business.dailyTxLimit;

    const startOfTodayJakartaUtc = this.getStartOfTodayJakartaUtc();
    const todayTxCount = await this.prisma.transaction.count({
      where: {
        businessId: currentUser.businessId,
        createdAt: { gte: startOfTodayJakartaUtc },
      },
    });

    return {
      tier: currentUser.business.tier,
      isPremium: !isFree,
      dailyTxLimit: isFree ? effectiveDailyLimit : null,
      todayTxCount,
      remainingTxToday: isFree
        ? Math.max(0, effectiveDailyLimit - todayTxCount)
        : null,
      retentionMonths: isFree ? FREE_RETENTION_MONTHS : null,
    };
  }

  async upgradeSandbox(currentUser: AuthUser, dto: UpgradeSandboxDto) {
    const plan = dto.plan ?? BillingPlan.PREMIUM_MONTHLY;

    const updatedBusiness = await this.prisma.business.update({
      where: { id: currentUser.businessId },
      data: { tier: BusinessTier.PREMIUM },
    });

    return {
      plan,
      sandboxVerified: true,
      upgradedAt: new Date().toISOString(),
      business: {
        id: updatedBusiness.id,
        name: updatedBusiness.name,
        businessType: updatedBusiness.businessType,
        hasExistingBusiness: updatedBusiness.hasExistingBusiness,
        tier: updatedBusiness.tier,
        dailyTxLimit: updatedBusiness.dailyTxLimit,
        createdAt: updatedBusiness.createdAt,
      },
    };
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

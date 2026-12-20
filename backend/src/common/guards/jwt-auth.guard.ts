import {
  CanActivate,
  ExecutionContext,
  HttpStatus,
  Injectable,
} from '@nestjs/common';
import { Reflector } from '@nestjs/core';
import { Request } from 'express';
import { PrismaService } from '../../prisma/prisma.service';
import { SupabaseService } from '../../supabase/supabase.service';
import { IS_PUBLIC_KEY } from '../decorators/public.decorator';
import { AppException } from '../exceptions/app.exception';
import { AuthUser } from '../interfaces/auth-user.interface';

export interface AuthenticatedRequest extends Request {
  user: AuthUser;
  accessToken: string;
}

@Injectable()
export class JwtAuthGuard implements CanActivate {
  constructor(
    private readonly reflector: Reflector,
    private readonly supabaseService: SupabaseService,
    private readonly prisma: PrismaService,
  ) {}

  async canActivate(context: ExecutionContext): Promise<boolean> {
    const isPublic = this.reflector.getAllAndOverride<boolean>(IS_PUBLIC_KEY, [
      context.getHandler(),
      context.getClass(),
    ]);

    if (isPublic) {
      return true;
    }

    const request = context.switchToHttp().getRequest<AuthenticatedRequest>();
    const token = this.extractBearerToken(request);

    if (!token) {
      throw new AppException(
        HttpStatus.UNAUTHORIZED,
        'UNAUTHORIZED',
        'Sesi tidak valid atau token tidak ditemukan. Silakan masuk kembali.',
      );
    }

    const supabaseUser = await this.supabaseService.verifyAccessToken(token);
    if (!supabaseUser) {
      throw new AppException(
        HttpStatus.UNAUTHORIZED,
        'INVALID_TOKEN',
        'Token kedaluwarsa atau tidak valid. Silakan masuk kembali.',
      );
    }

    const dbUser = await this.prisma.user.findUnique({
      where: { id: supabaseUser.id },
      include: { business: true },
    });

    if (!dbUser) {
      throw new AppException(
        HttpStatus.UNAUTHORIZED,
        'ACCOUNT_NOT_FOUND',
        'Akun pengguna tidak ditemukan.',
      );
    }

    request.user = {
      id: dbUser.id,
      businessId: dbUser.businessId,
      fullName: dbUser.fullName,
      email: dbUser.email,
      phone: dbUser.phone,
      avatarUrl: dbUser.avatarUrl,
      role: dbUser.role,
      pdpConsentAt: dbUser.pdpConsentAt,
      business: {
        id: dbUser.business.id,
        name: dbUser.business.name,
        businessType: dbUser.business.businessType,
        hasExistingBusiness: dbUser.business.hasExistingBusiness,
        tier: dbUser.business.tier,
        dailyTxLimit: dbUser.business.dailyTxLimit,
        createdAt: dbUser.business.createdAt,
      },
    };
    request.accessToken = token;

    return true;
  }

  private extractBearerToken(request: Request): string | null {
    const authHeader = request.headers.authorization;
    if (!authHeader) {
      return null;
    }

    const [scheme, token] = authHeader.split(' ');
    if (scheme?.toLowerCase() !== 'bearer' || !token) {
      return null;
    }

    return token.trim();
  }
}

import { HttpStatus, Injectable, Logger } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { Business, BusinessTier, BusinessType, User, UserRole } from '@prisma/client';
import { AppException } from '../../common/exceptions/app.exception';
import { AuthUser } from '../../common/interfaces/auth-user.interface';
import {
  isEmailIdentifier,
  normalizeIndonesianPhone,
  phoneToAuthEmail,
} from '../../common/utils/phone.util';
import { PrismaService } from '../../prisma/prisma.service';
import { SupabaseService } from '../../supabase/supabase.service';
import { CreateStaffDto } from './dto/create-staff.dto';
import { LoginDto } from './dto/login.dto';
import { OnboardingDto } from './dto/onboarding.dto';
import { RefreshTokenDto } from './dto/refresh-token.dto';
import { RegisterDto } from './dto/register.dto';
import { UpdateProfileDto } from './dto/update-profile.dto';

export interface SerializedUser {
  id: string;
  businessId: string;
  fullName: string;
  email: string | null;
  phone: string | null;
  avatarUrl: string | null;
  role: UserRole;
  pdpConsentAt: Date | null;
}

export interface SerializedBusiness {
  id: string;
  name: string;
  businessType: BusinessType;
  hasExistingBusiness: boolean | null;
  tier: BusinessTier;
  dailyTxLimit: number;
  createdAt: Date;
}

@Injectable()
export class AuthService {
  private readonly logger = new Logger(AuthService.name);

  constructor(
    private readonly prisma: PrismaService,
    private readonly supabaseService: SupabaseService,
    private readonly configService: ConfigService,
  ) {}

  async register(dto: RegisterDto) {
    const normalizedEmail = dto.email?.trim().toLowerCase() || null;
    const normalizedPhone = dto.phone
      ? normalizeIndonesianPhone(dto.phone)
      : null;

    if (dto.phone && !normalizedPhone) {
      throw new AppException(
        HttpStatus.BAD_REQUEST,
        'INVALID_PHONE',
        'Format nomor HP Indonesia tidak valid. Gunakan format 08xx atau +628xx.',
      );
    }

    if (!normalizedEmail && !normalizedPhone) {
      throw new AppException(
        HttpStatus.BAD_REQUEST,
        'IDENTIFIER_REQUIRED',
        'Nomor HP atau email wajib diisi.',
      );
    }

    await this.assertUniqueContact(normalizedEmail, normalizedPhone);

    const authEmail = normalizedEmail ?? phoneToAuthEmail(normalizedPhone!);
    const businessName = dto.businessName?.trim() || `Usaha ${dto.fullName}`;
    const defaultDailyTxLimit = this.getDefaultDailyTxLimit();

    let supabaseUserId: string;
    try {
      const authUser = await this.supabaseService.createAuthUser({
        email: authEmail,
        password: dto.password,
        userMetadata: {
          fullName: dto.fullName,
          phone: normalizedPhone,
          role: UserRole.OWNER,
        },
      });
      supabaseUserId = authUser.id;
    } catch (error) {
      if (this.isDuplicateAuthError(error)) {
        throw new AppException(
          HttpStatus.CONFLICT,
          'ACCOUNT_ALREADY_EXISTS',
          'Nomor HP atau email sudah terdaftar.',
        );
      }
      this.logger.error('Failed to create Supabase auth user during register', error);
      throw new AppException(
        HttpStatus.INTERNAL_SERVER_ERROR,
        'AUTH_PROVIDER_ERROR',
        'Gagal membuat akun. Silakan coba lagi nanti.',
      );
    }

    let createdUser: User;
    let createdBusiness: Business;
    try {
      const result = await this.prisma.$transaction(async (tx) => {
        const business = await tx.business.create({
          data: {
            name: businessName,
            businessType: BusinessType.OTHER,
            hasExistingBusiness: null,
            tier: BusinessTier.FREE,
            dailyTxLimit: defaultDailyTxLimit,
          },
        });

        const user = await tx.user.create({
          data: {
            id: supabaseUserId,
            businessId: business.id,
            fullName: dto.fullName,
            email: normalizedEmail,
            phone: normalizedPhone,
            role: UserRole.OWNER,
            pdpConsentAt: new Date(),
          },
        });

        return { user, business };
      });

      createdUser = result.user;
      createdBusiness = result.business;
    } catch (error) {
      // Roll back the created Supabase Auth identity to avoid orphaned records.
      await this.safeDeleteAuthUser(supabaseUserId);
      if (this.isPrismaUniqueViolation(error)) {
        throw new AppException(
          HttpStatus.CONFLICT,
          'ACCOUNT_ALREADY_EXISTS',
          'Nomor HP atau email sudah terdaftar.',
        );
      }
      throw error;
    }

    const signInResult = await this.supabaseService.signInWithPassword(
      authEmail,
      dto.password,
    );

    if (!signInResult) {
      throw new AppException(
        HttpStatus.INTERNAL_SERVER_ERROR,
        'SESSION_CREATION_FAILED',
        'Akun berhasil dibuat, namun gagal membuat sesi masuk. Silakan masuk secara manual.',
      );
    }

    return {
      accessToken: signInResult.session.access_token,
      refreshToken: signInResult.session.refresh_token,
      expiresAt: signInResult.session.expires_at ?? null,
      user: this.serializeUser(createdUser),
      business: this.serializeBusiness(createdBusiness),
      onboardingCompleted: createdBusiness.hasExistingBusiness !== null,
    };
  }

  async login(dto: LoginDto) {
    const rawIdentifier = (dto.identifier ?? dto.phone ?? dto.email ?? '').trim();

    if (!rawIdentifier) {
      throw new AppException(
        HttpStatus.BAD_REQUEST,
        'IDENTIFIER_REQUIRED',
        'Nomor HP atau email wajib diisi.',
      );
    }

    let authEmail: string | null = null;

    if (isEmailIdentifier(rawIdentifier)) {
      authEmail = rawIdentifier.toLowerCase();
    } else {
      const normalizedPhone = normalizeIndonesianPhone(rawIdentifier);
      if (!normalizedPhone) {
        throw this.invalidCredentialsError();
      }

      const existingUser = await this.prisma.user.findUnique({
        where: { phone: normalizedPhone },
        select: { email: true },
      });

      if (!existingUser) {
        throw this.invalidCredentialsError();
      }

      authEmail = existingUser.email ?? phoneToAuthEmail(normalizedPhone);
    }

    const signInResult = await this.supabaseService.signInWithPassword(
      authEmail,
      dto.password,
    );

    if (!signInResult) {
      throw this.invalidCredentialsError();
    }

    const dbUser = await this.prisma.user.findUnique({
      where: { id: signInResult.user.id },
      include: { business: true },
    });

    if (!dbUser) {
      throw this.invalidCredentialsError();
    }

    return {
      accessToken: signInResult.session.access_token,
      refreshToken: signInResult.session.refresh_token,
      expiresAt: signInResult.session.expires_at ?? null,
      user: this.serializeUser(dbUser),
      business: this.serializeBusiness(dbUser.business),
      onboardingCompleted: dbUser.business.hasExistingBusiness !== null,
    };
  }

  async refreshToken(dto: RefreshTokenDto) {
    const session = await this.supabaseService.refreshSession(dto.refreshToken);
    if (!session) {
      throw new AppException(
        HttpStatus.UNAUTHORIZED,
        'INVALID_REFRESH_TOKEN',
        'Sesi telah berakhir. Silakan masuk kembali.',
      );
    }

    return {
      accessToken: session.access_token,
      refreshToken: session.refresh_token,
      expiresAt: session.expires_at ?? null,
    };
  }

  async logout(accessToken: string) {
    await this.supabaseService.signOutUser(accessToken);
    return { loggedOut: true };
  }

  getProfile(currentUser: AuthUser) {
    return {
      user: this.serializeUser(currentUser),
      business: this.serializeBusiness(currentUser.business),
      onboardingCompleted: currentUser.business.hasExistingBusiness !== null,
    };
  }

  async completeOnboarding(currentUser: AuthUser, dto: OnboardingDto) {
    const updatedBusiness = await this.prisma.business.update({
      where: { id: currentUser.businessId },
      data: {
        hasExistingBusiness: dto.hasExistingBusiness,
        businessType: dto.businessType,
        ...(dto.businessName ? { name: dto.businessName } : {}),
      },
    });

    return {
      business: this.serializeBusiness(updatedBusiness),
      onboardingCompleted: true,
    };
  }

  async updateProfile(currentUser: AuthUser, dto: UpdateProfileDto) {
    if (dto.businessName && currentUser.role !== UserRole.OWNER) {
      throw new AppException(
        HttpStatus.FORBIDDEN,
        'FORBIDDEN',
        'Hanya Pemilik Usaha yang dapat mengubah nama usaha.',
      );
    }

    const result = await this.prisma.$transaction(async (tx) => {
      const updatedUser = await tx.user.update({
        where: { id: currentUser.id },
        data: {
          ...(dto.fullName !== undefined ? { fullName: dto.fullName } : {}),
          ...(dto.avatarUrl !== undefined ? { avatarUrl: dto.avatarUrl } : {}),
          ...(dto.fcmToken !== undefined ? { fcmToken: dto.fcmToken } : {}),
        },
      });

      const updatedBusiness =
        dto.businessName !== undefined
          ? await tx.business.update({
              where: { id: currentUser.businessId },
              data: { name: dto.businessName },
            })
          : await tx.business.findUniqueOrThrow({
              where: { id: currentUser.businessId },
            });

      return { user: updatedUser, business: updatedBusiness };
    });

    return {
      user: this.serializeUser(result.user),
      business: this.serializeBusiness(result.business),
      onboardingCompleted: result.business.hasExistingBusiness !== null,
    };
  }

  async deleteAccount(currentUser: AuthUser) {
    if (currentUser.role === UserRole.OWNER) {
      const businessUsers = await this.prisma.user.findMany({
        where: { businessId: currentUser.businessId },
        select: { id: true },
      });

      await this.prisma.business.delete({
        where: { id: currentUser.businessId },
      });

      await Promise.all(
        businessUsers.map((u) => this.safeDeleteAuthUser(u.id)),
      );
    } else {
      await this.prisma.user.delete({
        where: { id: currentUser.id },
      });
      await this.safeDeleteAuthUser(currentUser.id);
    }

    return { deleted: true };
  }

  async createStaff(owner: AuthUser, dto: CreateStaffDto) {
    const normalizedEmail = dto.email?.trim().toLowerCase() || null;
    const normalizedPhone = dto.phone
      ? normalizeIndonesianPhone(dto.phone)
      : null;

    if (dto.phone && !normalizedPhone) {
      throw new AppException(
        HttpStatus.BAD_REQUEST,
        'INVALID_PHONE',
        'Format nomor HP Indonesia tidak valid. Gunakan format 08xx atau +628xx.',
      );
    }

    if (!normalizedEmail && !normalizedPhone) {
      throw new AppException(
        HttpStatus.BAD_REQUEST,
        'IDENTIFIER_REQUIRED',
        'Email atau nomor HP staf wajib diisi.',
      );
    }

    await this.assertUniqueContact(normalizedEmail, normalizedPhone);

    const authEmail = normalizedEmail ?? phoneToAuthEmail(normalizedPhone!);

    let staffAuthId: string;
    try {
      const authUser = await this.supabaseService.createAuthUser({
        email: authEmail,
        password: dto.tempPassword,
        userMetadata: {
          fullName: dto.fullName,
          phone: normalizedPhone,
          role: UserRole.STAFF,
          businessId: owner.businessId,
        },
      });
      staffAuthId = authUser.id;
    } catch (error) {
      if (this.isDuplicateAuthError(error)) {
        throw new AppException(
          HttpStatus.CONFLICT,
          'ACCOUNT_ALREADY_EXISTS',
          'Email atau nomor HP staf sudah terdaftar.',
        );
      }
      this.logger.error('Failed to create staff Supabase auth user', error);
      throw new AppException(
        HttpStatus.INTERNAL_SERVER_ERROR,
        'AUTH_PROVIDER_ERROR',
        'Gagal membuat akun staf. Silakan coba lagi nanti.',
      );
    }

    let createdStaff: User;
    try {
      createdStaff = await this.prisma.user.create({
        data: {
          id: staffAuthId,
          businessId: owner.businessId,
          fullName: dto.fullName,
          email: normalizedEmail,
          phone: normalizedPhone,
          role: UserRole.STAFF,
          pdpConsentAt: new Date(),
        },
      });
    } catch (error) {
      await this.safeDeleteAuthUser(staffAuthId);
      if (this.isPrismaUniqueViolation(error)) {
        throw new AppException(
          HttpStatus.CONFLICT,
          'ACCOUNT_ALREADY_EXISTS',
          'Email atau nomor HP staf sudah terdaftar.',
        );
      }
      throw error;
    }

    return {
      user: this.serializeUser(createdStaff),
      loginIdentifier: normalizedEmail ?? normalizedPhone,
    };
  }

  async listStaff(owner: AuthUser) {
    const staffList = await this.prisma.user.findMany({
      where: {
        businessId: owner.businessId,
        role: UserRole.STAFF,
      },
      orderBy: { createdAt: 'desc' },
    });

    return {
      items: staffList.map((member) => this.serializeUser(member)),
    };
  }

  async deleteStaff(owner: AuthUser, staffId: string) {
    const target = await this.prisma.user.findFirst({
      where: {
        id: staffId,
        businessId: owner.businessId,
        role: UserRole.STAFF,
      },
    });

    if (!target) {
      throw new AppException(
        HttpStatus.NOT_FOUND,
        'STAFF_NOT_FOUND',
        'Akun staf tidak ditemukan.',
      );
    }

    await this.prisma.user.delete({
      where: { id: target.id },
    });
    await this.safeDeleteAuthUser(target.id);

    return { deletedId: target.id };
  }

  private async assertUniqueContact(
    email: string | null,
    phone: string | null,
  ): Promise<void> {
    const conditions: Array<{ email?: string; phone?: string }> = [];
    if (email) conditions.push({ email });
    if (phone) conditions.push({ phone });

    if (conditions.length === 0) return;

    const existing = await this.prisma.user.findFirst({
      where: { OR: conditions },
      select: { id: true },
    });

    if (existing) {
      throw new AppException(
        HttpStatus.CONFLICT,
        'ACCOUNT_ALREADY_EXISTS',
        'Nomor HP atau email sudah terdaftar.',
      );
    }
  }

  private invalidCredentialsError(): AppException {
    return new AppException(
      HttpStatus.UNAUTHORIZED,
      'INVALID_CREDENTIALS',
      'Nomor HP/email atau kata sandi salah.',
    );
  }

  private getDefaultDailyTxLimit(): number {
    const raw = this.configService.get<string>('DEFAULT_DAILY_TX_LIMIT');
    const parsed = raw ? Number.parseInt(raw, 10) : NaN;
    return Number.isFinite(parsed) && parsed > 0 ? parsed : 150;
  }

  private isDuplicateAuthError(error: unknown): boolean {
    if (!error || typeof error !== 'object') return false;
    const message = String((error as { message?: string }).message ?? '').toLowerCase();
    return (
      message.includes('already been registered') ||
      message.includes('already exists') ||
      message.includes('duplicate')
    );
  }

  private isPrismaUniqueViolation(error: unknown): boolean {
    return (
      typeof error === 'object' &&
      error !== null &&
      (error as { code?: string }).code === 'P2002'
    );
  }

  private async safeDeleteAuthUser(userId: string): Promise<void> {
    try {
      await this.supabaseService.deleteAuthUser(userId);
    } catch (error) {
      this.logger.warn(`Failed to clean up Supabase auth user ${userId}: ${String(error)}`);
    }
  }

  private serializeUser(
    user: Pick<
      User,
      'id' | 'businessId' | 'fullName' | 'email' | 'phone' | 'avatarUrl' | 'role' | 'pdpConsentAt'
    >,
  ): SerializedUser {
    return {
      id: user.id,
      businessId: user.businessId,
      fullName: user.fullName,
      email: user.email,
      phone: user.phone,
      avatarUrl: user.avatarUrl,
      role: user.role,
      pdpConsentAt: user.pdpConsentAt,
    };
  }

  private serializeBusiness(
    business: Pick<
      Business,
      'id' | 'name' | 'businessType' | 'hasExistingBusiness' | 'tier' | 'dailyTxLimit' | 'createdAt'
    >,
  ): SerializedBusiness {
    return {
      id: business.id,
      name: business.name,
      businessType: business.businessType,
      hasExistingBusiness: business.hasExistingBusiness,
      tier: business.tier,
      dailyTxLimit: business.dailyTxLimit,
      createdAt: business.createdAt,
    };
  }
}
